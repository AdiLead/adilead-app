package com.leadorbit.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.leadorbit.meta.BudgetGuard.Action;
import com.leadorbit.meta.BudgetGuard.Snapshot;
import com.leadorbit.store.BudgetGuardStore;
import com.leadorbit.store.BudgetGuardStore.Event;
import com.leadorbit.store.BudgetGuardStore.Settings;
import com.leadorbit.store.LeadStore;
import com.leadorbit.store.NotificationStore;
import com.leadorbit.store.UserStore;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Money guard: pause real waste, warn on costly leads, never act while Meta is still learning. */
class BudgetGuardTest {

  private static final Instant NOW = Instant.parse("2026-12-31T12:00:00Z");
  private static final Instant OLD = NOW.minus(Duration.ofDays(3));
  private static final Settings ON = Settings.defaults(); // ₹600 a lead → pause at ₹1,800
  private static final Optional<Event> NONE = Optional.empty();

  private static Action decide(Settings s, Snapshot c) {
    return BudgetGuard.decide(s, c, NONE, NONE, NOW);
  }

  @Test
  void pausesALiveCampaignThatSpentThreeLeadsWorthWithNoLead() {
    assertEquals(Action.PAUSE, decide(ON, new Snapshot("live", 1800.0, 0, OLD)));
    assertEquals(Action.NONE, decide(ON, new Snapshot("live", 1799.0, 0, OLD)));
    assertEquals(Action.WARN_NO_LEADS, decide(new Settings(true, false, 600), new Snapshot("live", 2000.0, 0, OLD)));
  }

  @Test
  void leavesNewPausedOrUnreportedCampaignsAlone() {
    assertEquals(Action.NONE, decide(ON, new Snapshot("live", 5000.0, 0, NOW.minus(Duration.ofHours(30)))));
    assertEquals(Action.NONE, decide(ON, new Snapshot("paused", 5000.0, 0, OLD)));
    assertEquals(Action.NONE, decide(ON, new Snapshot("live", null, 0, OLD)));
    assertEquals(Action.NONE, decide(new Settings(false, true, 600), new Snapshot("live", 5000.0, 0, OLD)));
    // Chats count as results, so a WhatsApp campaign with chats is never paused.
    assertEquals(Action.NONE, decide(ON, new Snapshot("live", 5000.0, 4, OLD)));
  }

  @Test
  void warnsOnlyWhenLeadsAreClearlyCostly() {
    assertEquals(Action.WARN_COSTLY, decide(ON, new Snapshot("live", 3000.0, 2, OLD))); // ₹1,500 each
    assertEquals(Action.NONE, decide(ON, new Snapshot("live", 3000.0, 3, OLD))); // ₹1,000 each
    assertEquals(Action.NONE, decide(ON, new Snapshot("live", 2900.0, 1, OLD))); // not enough spend yet
  }

  @Test
  void actsAgainOnlyAfterTheSameAmountOfNewSpend() {
    Optional<Event> paused = Optional.of(new Event("c1", BudgetGuard.NO_LEADS, "paused", 1800, 0, OLD));
    assertEquals(Action.NONE, BudgetGuard.decide(ON, new Snapshot("live", 3000.0, 0, OLD), paused, NONE, NOW));
    assertEquals(Action.PAUSE, BudgetGuard.decide(ON, new Snapshot("live", 3600.0, 0, OLD), paused, NONE, NOW));
    Optional<Event> warned = Optional.of(new Event("c1", BudgetGuard.COSTLY, "warned", 3000, 2, OLD));
    assertEquals(Action.NONE, BudgetGuard.decide(ON, new Snapshot("live", 5000.0, 2, OLD), NONE, warned, NOW));
  }

  @Test
  void readsTheSavedMetaRowAndFormatsRupees() {
    Snapshot s =
        BudgetGuard.snapshot(Map.of("phase", "live", "spend", 1850, "leads", 0, "results", 2, "startTime", "2026-12-20T10:00:00Z"));
    assertEquals(new Snapshot("live", 1850.0, 2, Instant.parse("2026-12-20T10:00:00Z")), s);
    assertEquals("₹1,850", BudgetGuard.rupees(1850.4));
    assertEquals("₹1,25,000", BudgetGuard.rupees(125000));
  }

  @Test
  void pausesOnceNotifiesAndRemembers() throws Exception {
    var jdbc =
        new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:guard_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", ""));
    jdbc.execute(
        "CREATE TABLE lo_budget_guard_events (org_id VARCHAR(64) NOT NULL, campaign_id VARCHAR(64) NOT NULL,"
            + " rule VARCHAR(32) NOT NULL, action VARCHAR(32) NOT NULL, spend_at DECIMAL(12,2) NOT NULL,"
            + " results_at INT DEFAULT 0 NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
            + " PRIMARY KEY (org_id, campaign_id, rule))");
    var store = new BudgetGuardStore(jdbc); // no settings table → defaults
    var cache = mock(MetaResultsCache.class);
    var launch = mock(MetaLaunchService.class);
    var leads = mock(LeadStore.class);
    var notes = mock(NotificationStore.class);
    var users = mock(UserStore.class);
    when(leads.listLaunchPlans("o1")).thenReturn(List.of());
    Map<String, Object> items = new HashMap<>();
    items.put("c1", Map.of("phase", "live", "spend", 2000, "leads", 0, "startTime", "2026-01-01T00:00:00Z"));
    items.put("c2", Map.of("phase", "live", "spend", 2000, "leads", 5, "startTime", "2026-01-01T00:00:00Z"));
    when(cache.overview("o1", false)).thenReturn(Map.of("live", true, "items", items));
    var guard = new BudgetGuard(cache, launch, store, leads, notes, users);

    guard.checkOrg("o1");
    guard.checkOrg("o1");

    verify(launch, times(1)).setCampaignStatus("o1", "c1", "PAUSED", false);
    verify(launch, never()).setCampaignStatus(eq("o1"), eq("c2"), anyString(), anyBoolean());
    verify(notes, times(1)).notifyOrg(eq("o1"), eq("campaign"), contains("to save your money"), contains("₹2,000"));
    assertEquals("paused", store.last("o1", "c1", BudgetGuard.NO_LEADS).orElseThrow().action());
    assertEquals(1, store.recent("o1", 5).size());
  }

  @Test
  void doesNothingWithoutLiveMetaNumbersOrItsMemoryTable() throws Exception {
    var jdbc =
        new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:guard_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", ""));
    var cache = mock(MetaResultsCache.class);
    var launch = mock(MetaLaunchService.class);
    var leads = mock(LeadStore.class);
    when(leads.listLaunchPlans("o1")).thenReturn(List.of());
    Map<String, Object> items = Map.of("c1", Map.of("phase", "live", "spend", 9000, "leads", 0));
    var guard = new BudgetGuard(cache, launch, new BudgetGuardStore(jdbc), leads, mock(NotificationStore.class), mock(UserStore.class));

    when(cache.overview("o1", false)).thenReturn(Map.of("live", false, "items", items));
    guard.checkOrg("o1");
    when(cache.overview("o1", false)).thenReturn(Map.of("live", true, "items", items)); // table missing
    guard.checkOrg("o1");

    verify(launch, never()).setCampaignStatus(anyString(), anyString(), anyString(), anyBoolean());
  }
}
