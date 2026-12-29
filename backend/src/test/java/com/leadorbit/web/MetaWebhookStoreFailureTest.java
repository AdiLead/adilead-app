package com.leadorbit.web;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.leadorbit.store.MetaWebhookEventStore;
import java.nio.charset.StandardCharsets;
import java.sql.SQLTransientConnectionException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestPropertySource(
    properties = {
      "leadorbit.meta.app-secret=test-secret",
      "leadorbit.token-encryption-key=unit-test-encryption-key-32bytes!!",
      "spring.datasource.url=jdbc:h2:mem:lo_meta_store_fail;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH"
    })
class MetaWebhookStoreFailureTest {

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper mapper;
  @MockBean MetaWebhookEventStore events;

  @Test
  void transientStoreFailureReturnsRetryableErrorAndDoesNotAcknowledgeTheLead() throws Exception {
    when(events.acceptDelivery(anyString(), anyString(), anyString(), anyString()))
        .thenThrow(
            new CannotGetJdbcConnectionException(
                "Failed to obtain JDBC Connection",
                new SQLTransientConnectionException(
                    "Connection is not available, request timed out after 8000ms")));

    String payload = webhookBody("lg_unstored");
    mvc.perform(
            post("/api/v1/meta/webhooks/leads")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", sign(payload))
                .content(payload))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.ok").doesNotExist())
        .andExpect(jsonPath("$.detail").value(DatabaseAvailability.MESSAGE));
  }

  private String webhookBody(String leadgenId) throws Exception {
    Map<String, Object> body =
        Map.of(
            "object",
            "page",
            "entry",
            List.of(
                Map.of(
                    "id",
                    "page_99",
                    "changes",
                    List.of(
                        Map.of(
                            "field",
                            "leadgen",
                            "value",
                            Map.of("leadgen_id", leadgenId, "form_id", "form_1"))))));
    return mapper.writeValueAsString(body);
  }

  private static String sign(String body) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec("test-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
  }
}
