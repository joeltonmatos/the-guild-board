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

  @Test
  void releaseAndReportAnOldAttemptWithoutChangingItsSuccessor() throws Exception {
    var posted =
        post(
            "",
            """
        {"title":"Bell","description":"Explore the marsh","region":" Marsh ","difficulty":"HARD"}
        """);
    assertThat(posted.statusCode()).isEqualTo(201);
    var quest = body(posted);
    var id = quest.get("id").asText();
    assertThat(quest.get("region").asText()).isEqualTo("Marsh");
    assertThat(ids(get("?region=marsh"))).contains(id);
    assertThat(ids(get("?difficulty=HARD&region=MARSH"))).contains(id);
    assertThat(ids(get("?difficulty=EASY"))).doesNotContain(id);
    problem(get("?region=%20"), 400, "invalid_request");
    problem(get("?difficulty=extreme"), 400, "invalid_request");
    problem(get("/claimed"), 400, "invalid_request");
    assertThat(ids(get("/claimed?partyName=Nobody"))).isEmpty();
    var claim = post("/" + id + "/claim", "{\"partyName\":\"Lantern Company\"}");
    assertThat(claim.statusCode()).isEqualTo(200);
    var first = body(claim).get("activeAttemptId").asText();
    var attempt = "/" + id + "/attempts/" + first;
    var reportBody =
        "{\"outcome\":\"SUCCESS\",\"account\":\" Silenced the bell. A character died. \"}";
    assertThat(ids(get("/claimed?partyName=%20Lantern%20Company%20"))).contains(id);
    assertThat(ids(get("/claimed?partyName=lantern%20company"))).doesNotContain(id);
    assertThat(ids(get("?region=marsh&difficulty=HARD"))).doesNotContain(id);
    problem(get(attempt + "/report"), 404, "quest_report_not_found");
    problem(post(attempt + "/report", reportBody), 409, "quest_attempt_active");
    var released = post(attempt + "/release", null);
    assertThat(released.statusCode()).isEqualTo(200);
    assertThat(body(released)).isEqualTo(quest);
    assertThat(ids(get("/claimed?partyName=Lantern%20Company"))).doesNotContain(id);
    assertThat(ids(get("?region=marsh&difficulty=HARD"))).contains(id);
    var reclaimed = post("/" + id + "/claim", "{\"partyName\":\"Stonebridge Circle\"}");
    assertThat(reclaimed.statusCode()).isEqualTo(200);
    assertThat(body(reclaimed).get("activeAttemptId").asText()).isNotEqualTo(first);
    problem(post(attempt + "/release", null), 409, "quest_attempt_ended");
    problem(
        post(attempt + "/report", "{\"outcome\":\"INVALID\",\"account\":\"x\"}"),
        400,
        "invalid_request");
    var report = post(attempt + "/report", reportBody);
    assertThat(report.statusCode()).isEqualTo(201);
    assertThat(report.headers().firstValue("location"))
        .contains("/api/v1/quests" + attempt + "/report");
    assertThat(body(report).get("account").asText())
        .isEqualTo("Silenced the bell. A character died.");
    assertThat(body(report).get("outcome").asText()).isEqualTo("SUCCESS");
    assertThat(body(report).get("recordedAt").asText()).isNotBlank();
    assertThat(body(get(attempt + "/report"))).isEqualTo(body(report));
    problem(post(attempt + "/report", reportBody), 409, "quest_report_exists");
    assertThat(body(get("/" + id))).isEqualTo(body(reclaimed));
  }

  @Test
  void partyListAndReopenedBoardKeepPostingOrder() throws Exception {
    var a =
        body(post("", "{\"title\":\"First\",\"description\":\"First posted\"}")).get("id").asText();
    var b =
        body(post("", "{\"title\":\"Second\",\"description\":\"Second posted\"}"))
            .get("id")
            .asText();
    var c =
        body(post("", "{\"title\":\"Third\",\"description\":\"Third posted\"}")).get("id").asText();
    var party = "{\"partyName\":\"Mapmakers\"}";
    assertThat(post("/" + b + "/claim", party).statusCode()).isEqualTo(200);
    var first = post("/" + a + "/claim", party);
    assertThat(first.statusCode()).isEqualTo(200);
    assertThat(post("/" + c + "/claim", "{\"partyName\":\"Surveyors\"}").statusCode())
        .isEqualTo(200);
    assertThat(ids(get("/claimed?partyName=Mapmakers"))).containsExactly(a, b);
    var attempt = body(first).get("activeAttemptId").asText();
    problem(
        post("/" + b + "/attempts/" + attempt + "/release", null), 404, "quest_attempt_not_found");
    var later =
        body(post("", "{\"title\":\"Later\",\"description\":\"Still open\"}")).get("id").asText();
    assertThat(post("/" + a + "/attempts/" + attempt + "/release", null).statusCode())
        .isEqualTo(200);
    var openIds = ids(get(""));
    assertThat(openIds).containsSubsequence(a, later).doesNotContain(b, c);
    assertThat(ids(get("/claimed?partyName=Mapmakers"))).containsExactly(b);
  }

  @Test
  void editsPostingFieldsAtomicallyWithOptionalClearing() throws Exception {
    var posted =
        post(
            "",
            """
        {"title":"Bell","description":"Initial posting","region":"Marsh","difficulty":"EASY",
         "claimDeadline":"2099-01-01T02:00:00+02:00","prize":" 40 gold pieces "}
        """);
    assertThat(posted.statusCode()).isEqualTo(201);
    var initial = body(posted);
    var id = initial.get("id").asText();
    var path = "/" + id;
    assertThat(initial.get("prize").asText()).isEqualTo("40 gold pieces");
    assertThat(initial.get("claimDeadline").asText()).isEqualTo("2099-01-01T00:00:00Z");
    for (var invalid :
        List.of(
            "{}",
            "[]",
            "{\"title\":null}",
            "{\"description\":\" \"}",
            "{\"prize\":20}",
            "{\"status\":\"OPEN\"}",
            "{\"title\":\"Changed\",\"claimDeadline\":\"2000-01-01T00:00:00Z\"}")) {
      problem(send("PATCH", path, invalid), 400, "invalid_request");
      assertThat(body(get(path))).isEqualTo(initial);
    }
    problem(
        post("", "{\"title\":\"Bell\",\"description\":\"Test\",\"prize\":\" \"}"),
        400,
        "invalid_request");
    problem(
        post("", "{\"title\":\"Bell\",\"description\":\"Test\",\"claimDeadline\":\"yesterday\"}"),
        400,
        "invalid_request");
    var edited =
        send(
            "PATCH",
            path,
            """
        {"title":" New bell ","region":"Forest","difficulty":"HARD","claimDeadline":null,"prize":null}
        """);
    assertThat(edited.statusCode()).isEqualTo(200);
    var current = body(edited);
    assertThat(current.get("title").asText()).isEqualTo("New bell");
    assertThat(current.get("description")).isEqualTo(initial.get("description"));
    assertThat(current.get("createdAt")).isEqualTo(initial.get("createdAt"));
    assertThat(current.has("claimDeadline")).isFalse();
    assertThat(current.has("prize")).isFalse();
    assertThat(ids(get("?region=Forest&difficulty=HARD"))).contains(id);
    assertThat(ids(get("?region=Marsh"))).doesNotContain(id);
    assertThat(post(path + "/claim", "{\"partyName\":\"Editors\"}").statusCode()).isEqualTo(200);
    problem(send("PATCH", path, "{\"title\":\"Too late\"}"), 409, "quest_not_editable");
    assertThat(body(get(path)).get("title").asText()).isEqualTo("New bell");
  }

  @Test
  void limitsPartyToThreeClaimsAndReleaseFreesOneSlot() throws Exception {
    var quests = new ArrayList<String>();
    for (int i = 0; i < 4; i++) {
      var posted = post("", "{\"title\":\"Capacity quest\",\"description\":\"Test party limit\"}");
      assertThat(posted.statusCode()).isEqualTo(201);
      quests.add("/" + body(posted).get("id").asText());
    }
    var party = "{\"partyName\":\" Capacity Party \"}";
    String attempt = null;
    for (int i = 0; i < 3; i++) {
      var claim = post(quests.get(i) + "/claim", party);
      assertThat(claim.statusCode()).isEqualTo(200);
      if (i == 0) attempt = body(claim).get("activeAttemptId").asText();
    }
    problem(post(quests.getLast() + "/claim", party), 409, "party_quest_limit_reached");
    assertThat(body(get(quests.getLast())).get("status").asText()).isEqualTo("OPEN");
    assertThat(post(quests.getFirst() + "/attempts/" + attempt + "/release", null).statusCode())
        .isEqualTo(200);
    assertThat(post(quests.getLast() + "/claim", party).statusCode()).isEqualTo(200);
    assertThat(ids(get("/claimed?partyName=Capacity%20Party"))).hasSize(3);
  }

  private HttpResponse<String> get(String path) throws Exception {
    return send("GET", path, null);
  }

  private HttpResponse<String> post(String path, String payload) throws Exception {
    return send("POST", path, payload);
  }

  HttpResponse<String> send(String method, String path, String payload) throws Exception {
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
