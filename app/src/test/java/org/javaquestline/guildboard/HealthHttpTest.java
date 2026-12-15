package org.javaquestline.guildboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.skyscreamer.jsonassert.JSONAssert.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@org.springframework.test.context.ActiveProfiles("test-memory")
@org.springframework.context.annotation.Import(
    org.javaquestline.guildboard.InMemoryTestConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthHttpTest {
  private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(5);

  @LocalServerPort private int port;

  @Test
  void exposesHealthWithoutDetails() throws Exception {
    try (var client = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build()) {
      var health = get(client, "/actuator/health");

      assertThat(health.statusCode()).isEqualTo(200);
      assertThat(health.headers().firstValue("content-type"))
          .hasValueSatisfying(contentType -> assertThat(contentType).contains("json"));
      assertEquals("{\"status\":\"UP\"}", health.body(), true);
    }
  }

  @Test
  void leavesOtherActuatorEndpointsUnexposed() throws Exception {
    try (var client = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build()) {
      assertThat(get(client, "/actuator/env").statusCode()).isEqualTo(404);
      assertThat(get(client, "/actuator/info").statusCode()).isEqualTo(404);
    }
  }

  private HttpResponse<String> get(HttpClient client, String path) throws Exception {
    return client.send(
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(HTTP_TIMEOUT)
            .GET()
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }
}
