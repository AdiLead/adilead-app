package com.leadorbit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Public addresses used by the privacy and Meta data deletion pages. */
@ConfigurationProperties(prefix = "leadorbit.compliance")
public record ComplianceProperties(String apiBaseUrl) {

  public static final String DEFAULT_API_BASE_URL = "https://api.adilead.com";
  public static final String PRIVACY_URL = "https://adilead.com/privacy";
  public static final String DATA_DELETION_URL = "https://adilead.com/data-deletion";
  public static final String PRIVACY_EMAIL = "info@adilead.com";

  public String apiBaseUrl() {
    String url =
        apiBaseUrl == null || apiBaseUrl.isBlank() ? DEFAULT_API_BASE_URL : apiBaseUrl.trim();
    return url.replaceAll("/+$", "");
  }
}
