package com.leadorbit.web;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.transaction.CannotCreateTransactionException;

/** Detects a temporary database connection failure and the message clients should show. */
public final class DatabaseAvailability {

  public static final String MESSAGE = "Temporarily unavailable. Try again in a moment.";

  private DatabaseAvailability() {}

  public static boolean isTransient(Throwable error) {
    Throwable current = error;
    int depth = 0;
    while (current != null && depth < 12) {
      if (current instanceof CannotGetJdbcConnectionException
          || current instanceof CannotCreateTransactionException
          || current instanceof DataAccessResourceFailureException
          || current instanceof SQLTransientConnectionException
          || timedOut(current)) {
        return true;
      }
      current = current.getCause();
      depth++;
    }
    return false;
  }

  private static boolean timedOut(Throwable error) {
    if (!(error instanceof SQLException) && !(error instanceof java.io.IOException)) {
      return false;
    }
    String message = error.getMessage();
    if (message == null) {
      return false;
    }
    String lower = message.toLowerCase();
    return lower.contains("timed out")
        || lower.contains("timeout")
        || lower.contains("connection is not available")
        || lower.contains("failed to obtain jdbc connection");
  }
}
