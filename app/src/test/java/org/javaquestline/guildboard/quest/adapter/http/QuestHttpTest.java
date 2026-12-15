package org.javaquestline.guildboard.quest.adapter.http;

import static org.assertj.core.api.Assertions.*;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@org.springframework.test.context.ActiveProfiles("test-memory")
@org.springframework.context.annotation.Import(
    org.javaquestline.guildboard.InMemoryTestConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QuestHttpTest {
  @LocalServerPort private int port;
  @Autowired private ObjectMapper json;
  private HttpClient client;

  @BeforeEach
  void openClient() {
    client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  }

  @AfterEach
  void closeClient() {
    client.close();
  }

  @Test
  void postBrowseReadClaimAndConflictPreserveTheFirstParty() throws Exception {
    var before = Instant.now();
    var posted =
        post(
            "",
            "{\"title\":\"  The Bell Beneath the Marsh  \",\"description\":\" Find the bell. \",\"id\":\"ignored\",\"status\":\"CLAIMED\"}");
    assertThat(posted.statusCode()).isEqualTo(201);
    var quest = body(posted);
    var id = quest.get("id").asText();
    assertThat(UUID.fromString(id)).isNotNull();
    assertThat(Instant.parse(quest.get("createdAt").asText())).isBetween(before, Instant.now());
    assertThat(quest.get("title").asText()).isEqualTo("The Bell Beneath the Marsh");
    assertThat(quest.get("description").asText()).isEqualTo("Find the bell.");
    assertThat(quest.get("status").asText()).isEqualTo("OPEN");
    assertThat(quest.get("claimedBy").isNull()).isTrue();
    assertThat(posted.headers().firstValue("location")).contains("/api/v1/quests/" + id);
    assertThat(body(get("/" + id))).isEqualTo(quest);
    assertThat(ids(get(""))).contains(id);
    assertThat(body(get("?status=OPEN"))).isEqualTo(body(get("")));

    var claim = post("/" + id + "/claim", "{\"partyName\":\" The Lantern Company \"}");
    assertThat(claim.statusCode()).isEqualTo(200);
    var claimed = body(claim);
    assertThat(claimed.get("status").asText()).isEqualTo("CLAIMED");
    assertThat(claimed.get("claimedBy").asText()).isEqualTo("The Lantern Company");
    assertThat(claimed.get("createdAt")).isEqualTo(quest.get("createdAt"));
    problem(
        post("/" + id + "/claim", "{\"partyName\":\"The Stonebridge Circle\"}"),
        409,
        "quest_already_claimed");
    problem(
        post("/" + id + "/claim", "{\"partyName\":\"The Lantern Company\"}"),
        409,
        "quest_already_claimed");
    assertThat(body(get("/" + id))).isEqualTo(claimed);
    assertThat(ids(get(""))).doesNotContain(id);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "null",
        "{",
        "{\"title\":\" \",\"description\":\"x\"}",
        "{\"title\":\"x\"}",
        "{\"title\":null,\"description\":\"x\"}",
        "{\"title\":\"x\",\"description\":\" \"}"
      })
  void invalidPostingDoesNotCreateAQuest(String input) throws Exception {
    var before = body(get(""));
    problem(post("", input), 400, "invalid_request");
    assertThat(body(get(""))).isEqualTo(before);
  }

  @Test
  void validatesTrimmedLengthsAndClaimsWithoutMutatingState() throws Exception {
    var response =
        post(
            "",
            json.writeValueAsString(
                Map.of(
                    "title",
                    " " + "t".repeat(120) + " ",
                    "description",
                    " " + "d".repeat(1000) + " ")));
    assertThat(response.statusCode()).isEqualTo(201);
    var id = body(response).get("id").asText();
    var original = body(get("/" + id));
    for (var invalid :
        List.of(
            "{}",
            "null",
            "{",
            "{\"partyName\":null}",
            "{\"partyName\":\" \"}",
            json.writeValueAsString(Map.of("partyName", "p".repeat(81))))) {
      problem(post("/" + id + "/claim", invalid), 400, "invalid_request");
      assertThat(body(get("/" + id))).isEqualTo(original);
    }
    var before = body(get(""));
    problem(
        post("", json.writeValueAsString(Map.of("title", "t".repeat(121), "description", "valid"))),
        400,
        "invalid_request");
    problem(
        post(
            "", json.writeValueAsString(Map.of("title", "valid", "description", "d".repeat(1001)))),
        400,
        "invalid_request");
    assertThat(body(get(""))).isEqualTo(before);
    assertThat(
            post(
                    "/" + id + "/claim",
                    json.writeValueAsString(Map.of("partyName", " " + "p".repeat(80) + " ")))
                .statusCode())
        .isEqualTo(200);
  }

  @Test
  void rejectsUnsupportedFiltersAndInvalidIdsAndReportsMissingQuests() throws Exception {
    for (var filter : List.of("CLAIMED", "", "open")) {
      problem(get("?status=" + filter), 400, "invalid_request");
    }
    for (var id : List.of("invalid", "1-1-1-1-1")) {
      problem(get("/" + id), 400, "invalid_request");
      problem(
          post("/" + id + "/claim", "{\"partyName\":\"The Lantern Company\"}"),
          400,
          "invalid_request");
    }
    String missing = "/00000000-0000-0000-0000-000000000000";
    problem(get(missing), 404, "quest_not_found");
    problem(
        post(missing + "/claim", "{\"partyName\":\"The Lantern Company\"}"),
        404,
        "quest_not_found");
  }

  private HttpResponse<String> get(String path) throws Exception {
    return send("GET", path, null);
  }

  private HttpResponse<String> post(String path, String payload) throws Exception {
    return send("POST", path, payload);
  }

  private HttpResponse<String> send(String method, String path, String payload) throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/quests" + path))
            .timeout(Duration.ofSeconds(5));
    if (payload != null) {
      request.header("Content-Type", "application/json");
    }
    return client.send(
        request
            .method(
                method,
                payload == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(payload))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private JsonNode body(HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private List<String> ids(HttpResponse<String> response) {
    assertThat(response.statusCode()).isEqualTo(200);
    var ids = new ArrayList<String>();
    body(response).forEach(q -> ids.add(q.get("id").asText()));
    return ids;
  }

  private void problem(HttpResponse<String> response, int status, String code) {
    assertThat(response.statusCode()).isEqualTo(status);
    assertThat(response.headers().firstValue("content-type"))
        .hasValueSatisfying(value -> assertThat(value).startsWith("application/problem+json"));
    assertThat(body(response).get("status").asInt()).isEqualTo(status);
    assertThat(body(response).get("code").asText()).isEqualTo(code);
  }
}
