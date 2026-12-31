package com.leadorbit.security;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Builds the CORS origin-pattern list. Production split hosting serves the UI on
 * {@code https://app.adilead.com} and the API on {@code https://api.adilead.com}.
 * Next.js rewrites forward the browser {@code Origin}, so the API must allow the
 * app origin even when {@code CORS_ALLOWED_ORIGINS} still lists only an older host.
 */
public final class CorsOrigins {

  public static final String PRODUCTION_APP_ORIGIN = "https://app.adilead.com";

  private CorsOrigins() {}

  public static List<String> patterns(
      String allowedOrigins, String allowedOriginPatterns, String frontendUrl) {
    LinkedHashSet<String> patterns = new LinkedHashSet<>();
    addCsv(patterns, allowedOrigins);
    addCsv(patterns, allowedOriginPatterns);
    addOrigin(patterns, originOf(frontendUrl));
    patterns.add(PRODUCTION_APP_ORIGIN);
    return List.copyOf(patterns);
  }

  static String originOf(String url) {
    if (url == null || url.isBlank()) {
      return null;
    }
    try {
      URI uri = URI.create(url.trim());
      if (uri.getScheme() == null || uri.getHost() == null) {
        return null;
      }
      StringBuilder origin = new StringBuilder();
      origin.append(uri.getScheme()).append("://").append(uri.getHost());
      if (uri.getPort() > 0) {
        origin.append(":").append(uri.getPort());
      }
      return origin.toString();
    } catch (IllegalArgumentException ex) {
      return null;
    }
  }

  private static void addCsv(LinkedHashSet<String> patterns, String csv) {
    if (csv == null || csv.isBlank()) {
      return;
    }
    for (String part : csv.split(",")) {
      addOrigin(patterns, part.trim());
    }
  }

  private static void addOrigin(LinkedHashSet<String> patterns, String value) {
    if (value != null && !value.isBlank()) {
      patterns.add(value);
    }
  }
}
