package com.leadorbit.store;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Money guard settings per org, and what the guard already did per campaign. */
@Repository
public class BudgetGuardStore {

  public static final double DEFAULT_TARGET = 600;

  public record Settings(boolean enabled, boolean autoPause, double targetCostPerLead) {
    public static Settings defaults() {
      return new Settings(true, true, DEFAULT_TARGET);
    }
  }

  public record Event(
      String campaignId, String rule, String action, double spendAt, int resultsAt, Instant at) {}

  private final JdbcTemplate jdbc;

  public BudgetGuardStore(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** The org's settings, or the defaults when none were saved (or the table isn't there yet). */
  public Settings settings(String orgId) {
    try {
      return jdbc
          .query(
              "SELECT enabled, auto_pause, target_cost_per_lead FROM lo_budget_guard WHERE org_id = ?",
              (rs, i) ->
                  new Settings(
                      rs.getBoolean("enabled"),
                      rs.getBoolean("auto_pause"),
                      rs.getBigDecimal("target_cost_per_lead").doubleValue()),
              orgId)
          .stream()
          .findFirst()
          .orElse(Settings.defaults());
    } catch (DataAccessException e) {
      return Settings.defaults();
    }
  }

  public Settings save(String orgId, Settings s, String userId) {
    int n =
        jdbc.update(
            """
            UPDATE lo_budget_guard
            SET enabled = ?, auto_pause = ?, target_cost_per_lead = ?, updated_by = ?, updated_at = ?
            WHERE org_id = ?
            """,
            s.enabled(),
            s.autoPause(),
            BigDecimal.valueOf(s.targetCostPerLead()),
            userId,
            Timestamp.from(Instant.now()),
            orgId);
    if (n == 0) {
      jdbc.update(
          """
          INSERT INTO lo_budget_guard
            (org_id, enabled, auto_pause, target_cost_per_lead, updated_by, updated_at)
          VALUES (?, ?, ?, ?, ?, ?)
          """,
          orgId,
          s.enabled(),
          s.autoPause(),
          BigDecimal.valueOf(s.targetCostPerLead()),
          userId,
          Timestamp.from(Instant.now()));
    }
    return settings(orgId);
  }

  /**
   * What was last done for this campaign and rule. Throws if the table is missing, so the guard
   * never acts when it can't remember what it already did.
   */
  public Optional<Event> last(String orgId, String campaignId, String rule) {
    return jdbc
        .query(
            """
            SELECT campaign_id, rule, action, spend_at, results_at, created_at
            FROM lo_budget_guard_events WHERE org_id = ? AND campaign_id = ? AND rule = ?
            """,
            (rs, i) -> map(rs),
            orgId,
            campaignId,
            rule)
        .stream()
        .findFirst();
  }

  public void record(String orgId, Event e) {
    int n =
        jdbc.update(
            """
            UPDATE lo_budget_guard_events
            SET action = ?, spend_at = ?, results_at = ?, created_at = ?
            WHERE org_id = ? AND campaign_id = ? AND rule = ?
            """,
            e.action(),
            BigDecimal.valueOf(e.spendAt()),
            e.resultsAt(),
            Timestamp.from(e.at()),
            orgId,
            e.campaignId(),
            e.rule());
    if (n == 0) {
      jdbc.update(
          """
          INSERT INTO lo_budget_guard_events
            (org_id, campaign_id, rule, action, spend_at, results_at, created_at)
          VALUES (?, ?, ?, ?, ?, ?, ?)
          """,
          orgId,
          e.campaignId(),
          e.rule(),
          e.action(),
          BigDecimal.valueOf(e.spendAt()),
          e.resultsAt(),
          Timestamp.from(e.at()));
    }
  }

  /** Latest actions, newest first (for the settings card). Empty when the table is missing. */
  public List<Event> recent(String orgId, int limit) {
    try {
      return jdbc.query(
          """
          SELECT campaign_id, rule, action, spend_at, results_at, created_at
          FROM lo_budget_guard_events WHERE org_id = ? ORDER BY created_at DESC LIMIT ?
          """,
          (rs, i) -> map(rs),
          orgId,
          limit);
    } catch (DataAccessException e) {
      return List.of();
    }
  }

  private static Event map(java.sql.ResultSet rs) throws java.sql.SQLException {
    Timestamp at = rs.getTimestamp("created_at");
    return new Event(
        rs.getString("campaign_id"),
        rs.getString("rule"),
        rs.getString("action"),
        rs.getBigDecimal("spend_at").doubleValue(),
        rs.getInt("results_at"),
        at == null ? Instant.now() : at.toInstant());
  }
}
