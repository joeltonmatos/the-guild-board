package org.javaquestline.guildboard.questtemplate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("postgres-it")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QuestTemplatePostgresIT {
  private static final String BASE = "/api/v2/quest-templates";
  @LocalServerPort private int port;
  @Autowired private ObjectMapper json;
  @Autowired private JdbcClient jdbc;

  @BeforeEach
  void requireDisposableDatabase() {
    assertThat(jdbc.sql("SELECT current_database()").query(String.class).single()).endsWith("_it");
  }

  @Test
  void maintainsTemplatesAndFiltersTheActiveCatalog() throws Exception {
    var tag = "e-" + UUID.randomUUID();
    try (var client = HttpClient.newHttpClient()) {
      var request = payload("2147483647", tag);
      var first = client.send(request("POST", BASE, request), HttpResponse.BodyHandlers.ofString());
      assertThat(first.statusCode()).isEqualTo(201);
      var firstBody = json.readTree(first.body());
      var firstPath = BASE + "/" + firstBody.get("id").asText();
      assertThat(first.headers().firstValue("location")).contains(firstPath);
      assertThat(firstBody.get("defaultRewardGold").asInt()).isEqualTo(Integer.MAX_VALUE);
      assertThat(firstBody.get("name").asText()).isEqualTo("Medicine convoy");
      assertThat(firstBody.get("tags").toString()).isEqualTo("[\"" + tag + "\",\"routes\"]");
      assertThat(send(client, "GET", firstPath, null, 200)).isEqualTo(firstBody);

      var second = send(client, "POST", BASE, payload("0", tag), 201);
      var filtered =
          BASE + "?category=ESCORT&difficulty=EASY&tag=" + tag.toUpperCase(java.util.Locale.ROOT);
      assertThat(send(client, "GET", filtered, null, 200)).containsExactly(firstBody, second);
      assertThat(send(client, "GET", BASE + "?category=HUNTING&tag=" + tag, null, 200)).isEmpty();

      var patch = "{\"suggestedTitle\":\"Cross the ferry\",\"defaultRewardGold\":0,\"tags\":[]}";
      var updated = send(client, "PATCH", firstPath, patch, 200);
      assertThat(updated.get("suggestedTitle").asText()).isEqualTo("Cross the ferry");
      assertThat(updated.get("defaultRewardGold").asInt()).isZero();
      assertThat(updated.get("tags")).isEmpty();
      assertThat(updated.get("description")).isEqualTo(firstBody.get("description"));
      assertThat(updated.get("createdAt")).isEqualTo(firstBody.get("createdAt"));
      assertThat(send(client, "PATCH", firstPath, patch, 200)).isEqualTo(updated);

      var secondPath = BASE + "/" + second.get("id").asText();
      var archive = send(client, "POST", secondPath + "/archive", null, 200);
      assertThat(archive.get("active").asBoolean()).isFalse();
      problem(send(client, "POST", secondPath + "/archive", null, 409), "quest_template_archived");
      problem(send(client, "PATCH", secondPath, patch, 409), "quest_template_archived");
      assertThat(send(client, "GET", secondPath, null, 200)).isEqualTo(archive);
      assertThat(send(client, "GET", filtered, null, 200)).isEmpty();
    }
  }

  @Test
  void rejectsInvalidValuesAndUnknownTemplatesWithoutCreatingRows() throws Exception {
    var tag = "v-" + UUID.randomUUID();
    try (var client = HttpClient.newHttpClient()) {
      for (var gold : List.of("-1", "1.5", "2147483648", "\"80\"", "null")) {
        problem(send(client, "POST", BASE, payload(gold, tag), 400), "invalid_request");
      }
      problem(
          send(client, "POST", BASE, payload("0", tag).replace("ESCORT", "UNKNOWN"), 400),
          "invalid_request");
      problem(
          send(
              client,
              "POST",
              BASE,
              payload("0", tag).replace("Routes", tag.toUpperCase(java.util.Locale.ROOT)),
              400),
          "invalid_request");
      for (var filter :
          List.of("?difficulty=UNKNOWN", "?active=true", "?tag=", "?tag=one&tag=two")) {
        problem(send(client, "GET", BASE + filter, null, 400), "invalid_request");
      }
      problem(send(client, "GET", BASE + "/1-1-1-1-1", null, 400), "invalid_request");
      problem(
          send(client, "GET", BASE + "/" + UUID.randomUUID(), null, 404),
          "quest_template_not_found");
      assertThat(send(client, "GET", BASE + "?tag=" + tag, null, 200)).isEmpty();
      var created = send(client, "POST", BASE, payload("0", tag), 201);
      var path = BASE + "/" + created.get("id").asText();
      for (var patch : List.of("{}", "{\"active\":false}", "{\"suggestedTitle\":null}")) {
        problem(send(client, "PATCH", path, patch, 400), "invalid_request");
      }
      assertThat(send(client, "GET", path, null, 200)).isEqualTo(created);
    }
  }

  @Test
  void onlyOneConcurrentArchiveCanChangeTheTemplate() throws Exception {
    try (var client = HttpClient.newHttpClient()) {
      var template = send(client, "POST", BASE, payload("0", "archive"), 201);
      var path = BASE + "/" + template.get("id").asText();
      var first =
          client.sendAsync(
              request("POST", path + "/archive", null), HttpResponse.BodyHandlers.ofString());
      var second =
          client.sendAsync(
              request("POST", path + "/archive", null), HttpResponse.BodyHandlers.ofString());
      var responses = List.of(first.get(), second.get());
      assertThat(responses)
          .extracting(HttpResponse::statusCode)
          .containsExactlyInAnyOrder(200, 409);
      var winner =
          responses.stream()
              .filter(response -> response.statusCode() == 200)
              .findFirst()
              .orElseThrow();
      assertThat(send(client, "GET", path, null, 200)).isEqualTo(json.readTree(winner.body()));
    }
  }

  private static String payload(String gold, String tag) {
    return """
        {"name":" Medicine convoy ","description":"A reusable idea.","category":"ESCORT",
         "suggestedTitle":"Escort a convoy","suggestedDescription":"Follow the river.",
         "defaultDifficulty":"EASY","defaultRewardGold":%s,"tags":[" Routes ","%s"]}
        """
        .formatted(gold, tag);
  }

  private JsonNode send(HttpClient client, String method, String path, String body, int status)
      throws Exception {
    var response = client.send(request(method, path, body), HttpResponse.BodyHandlers.ofString());
    assertThat(response.statusCode())
        .as("%s %s received %s", method, path, response.body())
        .isEqualTo(status);
    if (status >= 400) {
      assertThat(response.headers().firstValue("content-type"))
          .hasValueSatisfying(value -> assertThat(value).startsWith("application/problem+json"));
    }
    return json.readTree(response.body());
  }

  private static void problem(JsonNode body, String code) {
    assertThat(body.get("code").asText()).isEqualTo(code);
  }

  private HttpRequest request(String method, String path, String body) {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(10));
    if (body != null) {
      request.header("Content-Type", "application/json");
    }
    return request
        .method(
            method,
            body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body))
        .build();
  }
}
