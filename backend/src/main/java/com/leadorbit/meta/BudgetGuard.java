package com.leadorbit.meta;

import com.leadorbit.store.BudgetGuardStore;
import com.leadorbit.store.LeadStore;
import com.leadorbit.store.NotificationStore;
import com.leadorbit.store.UserStore;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Money guard. Two rules, deliberately few so dealers aren't flooded:
 *
 * <ul>
 *   <li><b>No leads</b>: a live campaign has spent 3× a normal lead's cost and got no lead (or chat).
 *       Paused automatically (or a warning, if the org turned auto-pause off).
 *   <li><b>Costly leads</b>: leads cost 2.5× normal after spending 5× normal. Warning only; leads are
 *       still coming, so pausing would do more harm than good.
 * </ul>
 *
 * Nothing happens in a campaign's first 48 hours (Meta is still learning who to show it to). Each
 * problem is acted on once, and again only after the same amount of new spend. It reads the Meta
 * results LeadOrbit already saves, so it adds no extra load on Meta.
 */
@Service
public class BudgetGuard {

  private static final Logger log = LoggerFactory.getLogger(BudgetGuard.class);

  public static final String NO_LEADS = "no_leads";
  public static final String COSTLY = "costly_leads";
  public static final String PAUSED = "paused";
  public static final String WARNED = "warned";

  static final double NO_LEADS_MULTIPLE = 3;
  static final double COSTLY_SPEND_MULTIPLE = 5;
  static final double COSTLY_CPL_MULTIPLE = 2.5;
  static final Duration LEARNING = Duration.ofHours(48);

  /** What the guard decided for one campaign. */
  public enum Action {
    NONE,
    PAUSE,
    WARN_NO_LEADS,
    WARN_COSTLY
  }

  /** One campaign as the guard sees it. {@code results} = leads in LeadOrbit or Meta's count. */
  public record Snapshot(String phase, Double spend, int results, Instant startTime) {}

  private final MetaResultsCache results;
  private final MetaLaunchService launch;
  private final BudgetGuardStore store;
  private final LeadStore leads;
  private final NotificationStore notifications;
  private final UserStore users;

  public BudgetGuard(
      MetaResultsCache results,
      MetaLaunchService launch,
      BudgetGuardStore store,
      LeadStore leads,
      NotificationStore notifications,
      UserStore users) {
    this.results = results;
    this.launch = launch;
    this.store = store;
    this.leads = leads;
    this.notifications = notifications;
    this.users = users;
  }

  /** The rule. Pure, so it is easy to test and reason about. */
  static Action decide(
      BudgetGuardStore.Settings s,
      Snapshot c,
      Optional<BudgetGuardStore.Event> lastNoLeads,
      Optional<BudgetGuardStore.Event> lastCostly,
      Instant now) {
    if (!s.enabled() || !"live".equals(c.phase()) || c.spend() == null || c.spend() <= 0) {
      return Action.NONE;
    }
    if (c.startTime() != null && c.startTime().plus(LEARNING).isAfter(now)) return Action.NONE;
    double t = s.targetCostPerLead();
    double spend = c.spend();
    if (c.results() == 0) {
      double since = spend - lastNoLeads.map(BudgetGuardStore.Event::spendAt).orElse(0.0);
      if (since >= NO_LEADS_MULTIPLE * t) return s.autoPause() ? Action.PAUSE : Action.WARN_NO_LEADS;
      return Action.NONE;
    }
    double costPerLead = spend / c.results();
    if (spend >= COSTLY_SPEND_MULTIPLE * t && costPerLead >= COSTLY_CPL_MULTIPLE * t) {
      double since = spend - lastCostly.map(BudgetGuardStore.Event::spendAt).orElse(0.0);
      if (since >= COSTLY_SPEND_MULTIPLE * t) return Action.WARN_COSTLY;
    }
    return Action.NONE;
  }

  @Scheduled(
      initialDelayString = "${leadorbit.budget-guard.initial-delay-ms:600000}",
      fixedDelayString = "${leadorbit.budget-guard.every-ms:1800000}")
  public void checkAll() {
    List<String> orgs;
    try {
      orgs = leads.orgsWithCampaigns();
    } catch (Exception e) {
      return;
    }
    for (String orgId : orgs) {
      try {
        checkOrg(orgId);
      } catch (Exception e) {
        log.warn("Money guard check failed for org {}: {}", orgId, e.getMessage());
      }
    }
  }

  void checkOrg(String orgId) throws Exception {
    BudgetGuardStore.Settings s = store.settings(orgId);
    if (!s.enabled()) return;
    Map<String, Object> overview = results.overview(orgId, false);
    // Only act on numbers Meta actually reported, never on a fallback.
    if (!Boolean.TRUE.equals(overview.get("live")) || !(overview.get("items") instanceof Map<?, ?> items)) {
      return;
    }
    Map<String, String> names = new HashMap<>();
    for (LeadStore.LaunchPlan p : leads.listLaunchPlans(orgId)) {
      if (p.metaCampaignId() != null) names.put(p.metaCampaignId(), p.name());
    }
    Instant now = Instant.now();
    for (var e : items.entrySet()) {
      String id = String.valueOf(e.getKey());
      if (id.startsWith("demo_") || !(e.getValue() instanceof Map<?, ?> row)) continue;
      Snapshot c = snapshot(row);
      if (!"live".equals(c.phase())) continue;
      Optional<BudgetGuardStore.Event> lastNoLeads;
      Optional<BudgetGuardStore.Event> lastCostly;
      try {
        lastNoLeads = store.last(orgId, id, NO_LEADS);
        lastCostly = store.last(orgId, id, COSTLY);
      } catch (Exception missingTable) {
        return; // Can't remember what was done, so do nothing rather than repeat it.
      }
      Action a = decide(s, c, lastNoLeads, lastCostly, now);
      if (a != Action.NONE) act(orgId, id, names.getOrDefault(id, "Your campaign"), s, c, a, now);
    }
  }

  private void act(
      String orgId, String id, String name, BudgetGuardStore.Settings s, Snapshot c, Action a, Instant now)
      throws Exception {
    String spent = rupees(c.spend());
    switch (a) {
      case PAUSE -> {
        launch.setCampaignStatus(orgId, id, "PAUSED", false);
        results.invalidate(orgId, id);
        store.record(orgId, new BudgetGuardStore.Event(id, NO_LEADS, PAUSED, c.spend(), 0, now));
        users.audit(orgId, null, "meta.campaign.guard_pause", id + ": spent " + spent + ", no leads");
        notify(
            orgId,
            "Paused \"" + name + "\" to save your money",
            "It spent " + spent + " and got no leads. Usually the photo, the area or the form isn't"
                + " working. Change one thing, then turn it back on from Campaigns.");
      }
      case WARN_NO_LEADS -> {
        store.record(orgId, new BudgetGuardStore.Event(id, NO_LEADS, WARNED, c.spend(), 0, now));
        notify(
            orgId,
            "\"" + name + "\" spent " + spent + " with no leads",
            "Consider pausing it, or change the photo or the area. (Automatic pausing is off in"
                + " Settings → Money guard.)");
      }
      case WARN_COSTLY -> {
        double cpl = c.spend() / c.results();
        store.record(orgId, new BudgetGuardStore.Event(id, COSTLY, WARNED, c.spend(), c.results(), now));
        notify(
            orgId,
            "Leads from \"" + name + "\" are costly",
            "Each lead costs about " + rupees(cpl) + ", over twice the " + rupees(s.targetCostPerLead())
                + " you expect. Try a wider area or a new photo, and pause it if this continues.");
      }
      default -> {}
    }
  }

  private void notify(String orgId, String title, String body) {
    try {
      notifications.notifyOrg(orgId, "campaign", title, body);
    } catch (Exception e) {
      log.debug("Money guard notification not saved: {}", e.getMessage());
    }
  }

  static Snapshot snapshot(Map<?, ?> row) {
    Double spend = row.get("spend") instanceof Number n ? n.doubleValue() : null;
    int ours = row.get("leads") instanceof Number n ? n.intValue() : 0;
    int meta = row.get("results") instanceof Number n ? n.intValue() : 0;
    Instant start = null;
    if (row.get("startTime") instanceof String st && !st.isBlank()) {
      try {
        start = MetaCampaignEditService.parseInstant(st);
      } catch (Exception ignored) {
        // unknown start: rely on spend alone
      }
    }
    return new Snapshot(String.valueOf(row.get("phase")), spend, Math.max(ours, meta), start);
  }

  /** ₹ with Indian grouping: ₹1,850 and ₹1,25,000. */
  static String rupees(double amount) {
    String digits = Long.toString(Math.abs(Math.round(amount)));
    StringBuilder out = new StringBuilder();
    int head = digits.length() - 3;
    if (head <= 0) {
      out.append(digits);
    } else {
      String front = digits.substring(0, head);
      int first = front.length() % 2 == 0 ? 2 : 1;
      out.append(front, 0, first);
      for (int i = first; i < front.length(); i += 2) out.append(',').append(front, i, i + 2);
      out.append(',').append(digits.substring(head));
    }
    return (amount < 0 ? "-₹" : "₹") + out;
  }
}
