package com.leadorbit.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CorsOriginsTest {

  @Test
  void alwaysAllowsTheProductionAppOriginAndFrontendUrl() {
    List<String> patterns =
        CorsOrigins.patterns(
            "http://127.0.0.1:34127,http://localhost:34127",
            "https://*.vercel.app",
            "https://app.adilead.com/login");

    assertTrue(patterns.contains("https://app.adilead.com"));
    assertTrue(patterns.contains("http://127.0.0.1:34127"));
    assertTrue(patterns.contains("https://*.vercel.app"));
    assertFalse(patterns.contains("https://evil.example"));
  }

  @Test
  void originOfStripsPathAndKeepsNonDefaultPort() {
    assertEquals("https://app.adilead.com", CorsOrigins.originOf("https://app.adilead.com/"));
    assertEquals("http://127.0.0.1:34127", CorsOrigins.originOf("http://127.0.0.1:34127"));
    assertEquals(null, CorsOrigins.originOf("not a url"));
  }
}
