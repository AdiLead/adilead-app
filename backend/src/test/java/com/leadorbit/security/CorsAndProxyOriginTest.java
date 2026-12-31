package com.leadorbit.security;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:lo_cors_proxy;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
      "leadorbit.api-auth-required=true",
      "leadorbit.cors.allowed-origins=http://127.0.0.1:34127,http://localhost:34127",
      "leadorbit.frontend-url=http://127.0.0.1:34127",
    })
@AutoConfigureMockMvc
class CorsAndProxyOriginTest {

  @Autowired private MockMvc mvc;

  @Test
  void allowsForwardedProductionAppOriginOnLoginAndHealth() throws Exception {
    mvc.perform(
            post("/api/v1/auth/login")
                .header(HttpHeaders.ORIGIN, CorsOrigins.PRODUCTION_APP_ORIGIN)
                .header(HttpHeaders.HOST, "api.adilead.com")
                .header("Sec-Fetch-Site", "same-origin")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@example.com\",\"password\":\"StrongPassword!2026\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(
            header().string("Access-Control-Allow-Origin", CorsOrigins.PRODUCTION_APP_ORIGIN));

    mvc.perform(
            get("/api/v1/health").header(HttpHeaders.ORIGIN, CorsOrigins.PRODUCTION_APP_ORIGIN))
        .andExpect(status().isOk())
        .andExpect(
            header().string("Access-Control-Allow-Origin", CorsOrigins.PRODUCTION_APP_ORIGIN));
  }

  @Test
  void allowsProductionAppOriginPreflight() throws Exception {
    mvc.perform(
            options("/api/v1/auth/login")
                .header(HttpHeaders.ORIGIN, CorsOrigins.PRODUCTION_APP_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
        .andExpect(status().isOk())
        .andExpect(
            header().string("Access-Control-Allow-Origin", CorsOrigins.PRODUCTION_APP_ORIGIN));
  }

  @Test
  void rejectsUnknownBrowserOrigins() throws Exception {
    mvc.perform(
            post("/api/v1/auth/login")
                .header(HttpHeaders.ORIGIN, "https://evil.example")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@example.com\",\"password\":\"StrongPassword!2026\"}"))
        .andExpect(status().isForbidden())
        .andExpect(content().string(containsString("Invalid CORS request")));
  }

  @Test
  void stillBlocksCrossSiteWritesFromTheBrowser() throws Exception {
    mvc.perform(
            post("/api/v1/auth/logout")
                .header(HttpHeaders.ORIGIN, CorsOrigins.PRODUCTION_APP_ORIGIN)
                .header("Sec-Fetch-Site", "cross-site"))
        .andExpect(status().isForbidden());
  }
}
