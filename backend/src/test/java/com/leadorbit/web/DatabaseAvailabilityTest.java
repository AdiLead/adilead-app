package com.leadorbit.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLTransientConnectionException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.CannotGetJdbcConnectionException;

class DatabaseAvailabilityTest {

  @Test
  void connectionTimeoutIsTemporarilyUnavailableAndNotASetupHint() {
    var handler = new ApiExceptionHandler();
    var response =
        handler.generic(
            new CannotGetJdbcConnectionException(
                "Failed to obtain JDBC Connection",
                new SQLTransientConnectionException(
                    "HikariPool-1 - Connection is not available, request timed out after 8000ms")));

    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
    String detail = String.valueOf(response.getBody().get("detail"));
    assertEquals(DatabaseAvailability.MESSAGE, detail);
    assertTrue(detail.toLowerCase().contains("temporarily unavailable"));
    assertTrue(detail.toLowerCase().contains("try again"));
    assertFalse(detail.contains("DATABASE_URL"));
  }

  @Test
  void unrelatedErrorsStayServerErrors() {
    assertFalse(DatabaseAvailability.isTransient(new IllegalStateException("boom")));
    var handler = new ApiExceptionHandler();
    var response = handler.generic(new IllegalStateException("boom"));
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
  }
}
