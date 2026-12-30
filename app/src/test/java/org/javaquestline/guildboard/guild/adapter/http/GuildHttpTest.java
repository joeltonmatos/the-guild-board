package org.javaquestline.guildboard.guild.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test-memory")
@org.springframework.context.annotation.Import(
    org.javaquestline.guildboard.InMemoryTestConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GuildHttpTest {
  @LocalServerPort private int port;
  @org.springframework.beans.factory.annotation.Autowired private ObjectMapper json;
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
  void readsTheConfiguredGuild() throws Exception {
    var response = get("/api/v2/guild");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(body(response))
        .isEqualTo(
            json.readTree(
                "{\"id\":\"00000000-0000-0000-0000-000000000001\",\"name\":\"The Guild Board\",\"locationId\":\"6d552ab9-4b6a-50d3-99fc-851fce55150d\"}"));
  }

  @Test
  void readsTheClassCatalogInDocumentedOrder() throws Exception {
    var response = get("/api/v2/adventurer-classes");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(body(response))
        .isEqualTo(
            json.readTree(
                """
                [
                  {"code":"FIGHTER","name":"Fighter","specialty":"Combat"},
                  {"code":"GUARDIAN","name":"Guardian","specialty":"Combat"},
                  {"code":"DUELIST","name":"Duelist","specialty":"Combat"},
                  {"code":"ARCHER","name":"Archer","specialty":"Combat"},
                  {"code":"SCOUT","name":"Scout","specialty":"Exploration"},
                  {"code":"HUNTER","name":"Hunter","specialty":"Exploration"},
                  {"code":"ROGUE","name":"Rogue","specialty":"Exploration"},
                  {"code":"BEASTKEEPER","name":"Beastkeeper","specialty":"Exploration"},
                  {"code":"MAGE","name":"Mage","specialty":"Magic and craft"},
                  {"code":"ELEMENTALIST","name":"Elementalist","specialty":"Magic and craft"},
                  {"code":"ENCHANTER","name":"Enchanter","specialty":"Magic and craft"},
                  {"code":"ALCHEMIST","name":"Alchemist","specialty":"Magic and craft"},
                  {"code":"HEALER","name":"Healer","specialty":"Party support"},
                  {"code":"BARD","name":"Bard","specialty":"Party support"},
                  {"code":"TACTICIAN","name":"Tactician","specialty":"Party support"},
                  {"code":"SMITH","name":"Smith","specialty":"Party support"}
                ]
                """));
  }

  @Test
  void registersAndReadsAdventurersAndAllowsDuplicateNames() throws Exception {
    var firstResponse =
        post(
            "/api/v2/adventurers",
            """
            {"name":" Mira Ashwood ","characterClass":"SCOUT","description":" A marsh courier. "}
            """);

    assertThat(firstResponse.statusCode()).isEqualTo(201);
    var first = body(firstResponse);
    var firstId = first.get("id").asText();
    assertThat(UUID.fromString(firstId)).isNotNull();
    assertThat(first.get("guildId").asText()).isEqualTo("00000000-0000-0000-0000-000000000001");
    assertThat(first.get("name").asText()).isEqualTo("Mira Ashwood");
    assertThat(first.get("characterClass").asText()).isEqualTo("SCOUT");
    assertThat(first.get("description").asText()).isEqualTo("A marsh courier.");
    assertThat(firstResponse.headers().firstValue("location"))
        .contains("/api/v2/adventurers/" + firstId);
    assertThat(body(get("/api/v2/adventurers/" + firstId))).isEqualTo(first);

    var secondResponse =
        post(
            "/api/v2/adventurers",
            """
            {"name":"Mira Ashwood","characterClass":"SCOUT","description":" "}
            """);
    assertThat(secondResponse.statusCode()).isEqualTo(201);
    var second = body(secondResponse);
    assertThat(second.get("id").asText()).isNotEqualTo(firstId);
    assertThat(second.has("description")).isFalse();

    var boundaryResponse =
        post(
            "/api/v2/adventurers",
            "{\"name\":\""
                + "n".repeat(80)
                + "\",\"characterClass\":\"SCOUT\",\"description\":\""
                + "d".repeat(500)
                + "\"}");
    assertThat(boundaryResponse.statusCode()).isEqualTo(201);
    var boundary = body(boundaryResponse);
    assertThat(boundary.get("name").asText()).hasSize(80);
    assertThat(boundary.get("description").asText()).hasSize(500);
  }

  @Test
  void rejectsInvalidAdventurersAndDistinguishesMalformedAndUnknownIds() throws Exception {
    for (var input :
        new String[] {
          "{}",
          "null",
          "{",
          "{\"name\":\" \",\"characterClass\":\"SCOUT\"}",
          "{\"name\":\"" + "n".repeat(81) + "\",\"characterClass\":\"SCOUT\"}",
          "{\"name\":\"Mira\",\"characterClass\":\"UNKNOWN\"}",
          "{\"name\":\"Mira\",\"characterClass\":\"SCOUT\",\"description\":\""
              + "d".repeat(501)
              + "\"}"
        }) {
      problem(post("/api/v2/adventurers", input), 400, "invalid_request");
    }
    problem(get("/api/v2/adventurers/not-a-uuid"), 400, "invalid_request");
    problem(
        get("/api/v2/adventurers/00000000-0000-0000-0000-000000000099"),
        404,
        "adventurer_not_found");
  }

  protected HttpResponse<String> post(String path, String payload) throws Exception {
    return send("POST", path, payload);
  }

  protected HttpResponse<String> send(String method, String path, String payload) throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(10));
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

  protected JsonNode body(HttpResponse<String> response) throws Exception {
    return json.readTree(response.body());
  }

  protected void problem(HttpResponse<String> response, int status, String code) throws Exception {
    assertThat(response.statusCode()).isEqualTo(status);
    assertThat(response.headers().firstValue("content-type"))
        .hasValueSatisfying(value -> assertThat(value).startsWith("application/problem+json"));
    assertThat(body(response).get("status").asInt()).isEqualTo(status);
    assertThat(body(response).get("code").asText()).isEqualTo(code);
  }

  protected HttpResponse<String> get(String path) throws Exception {
    return send("GET", path, null);
  }
}
