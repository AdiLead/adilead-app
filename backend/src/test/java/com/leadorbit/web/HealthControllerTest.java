package com.leadorbit.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.leadorbit.config.SupabaseProperties;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.env.MockEnvironment;

/** The public health check must not reveal connection details unless explicitly turned on. */
class HealthControllerTest {

  private static HealthController controller(boolean details) {
    var jdbc =
        new JdbcTemplate(
            new DriverManagerDataSource("jdbc:h2:mem:health_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", ""));
    var env =
        new MockEnvironment()
            .withProperty("DATABASE_URL", "jdbc:postgresql://db.example.internal:6543/postgres")
            .withProperty("DATABASE_USERNAME", "postgres.ref");
    return new HealthController(
        jdbc, env, new SupabaseProperties("https://ref.supabase.co", "anon", "ref"), details);
  }

  @Test
  void publicHealthShowsOnlyStatus() {
    Map<String, Object> body = controller(false).health("adilead");
    assertEquals("ok", body.get("status"));
    assertEquals("up", body.get("db"));
    assertEquals(Map.of("app", "adilead", "status", "ok", "db", "up").keySet(), body.keySet());
    assertFalse(body.toString().contains("supabase.co"));
    assertFalse(body.toString().contains("example.internal"));
  }

  @Test
  void detailsCanBeTurnedOnForDebugging() {
    Map<String, Object> body = controller(true).health("adilead");
    assertEquals("db.example.internal:6543", body.get("databaseUrlHost"));
    assertTrue((Boolean) body.get("databaseUserSet"));
    assertEquals("https://ref.supabase.co", body.get("supabaseUrl"));
  }
}
