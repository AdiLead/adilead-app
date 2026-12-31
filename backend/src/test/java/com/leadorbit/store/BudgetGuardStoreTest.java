package com.leadorbit.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class BudgetGuardStoreTest {

  @Test
  void defaultsUntilSavedThenKeepsTheOrgsChoice() {
    var jdbc =
        new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:guardset_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", ""));
    var store = new BudgetGuardStore(jdbc);
    // Before the migration: defaults, no errors.
    assertEquals(BudgetGuardStore.Settings.defaults(), store.settings("o1"));
    assertTrue(store.recent("o1", 5).isEmpty());

    jdbc.execute(
        "CREATE TABLE lo_budget_guard (org_id VARCHAR(64) PRIMARY KEY, enabled BOOLEAN DEFAULT TRUE NOT NULL,"
            + " auto_pause BOOLEAN DEFAULT TRUE NOT NULL, target_cost_per_lead DECIMAL(12,2) DEFAULT 600 NOT NULL,"
            + " updated_by VARCHAR(64), updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
    store.save("o1", new BudgetGuardStore.Settings(true, false, 900), "u1");
    store.save("o1", new BudgetGuardStore.Settings(true, false, 1200), "u1");
    assertEquals(new BudgetGuardStore.Settings(true, false, 1200), store.settings("o1"));
    assertEquals(BudgetGuardStore.Settings.defaults(), store.settings("o2"));
  }
}
