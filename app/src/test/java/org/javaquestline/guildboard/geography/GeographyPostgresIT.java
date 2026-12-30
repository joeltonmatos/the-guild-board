package org.javaquestline.guildboard.geography;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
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
class GeographyPostgresIT {
  @LocalServerPort private int port;
  @Autowired private ObjectMapper json;
  @Autowired private JdbcClient jdbc;

  @Autowired private DataSource dataSource;

  @BeforeEach
  void requireDisposableDatabase() {
    assertThat(jdbc.sql("SELECT current_database()").query(String.class).single()).endsWith("_it");
  }

  @Test
  void createsAndMaintainsTheHierarchy() throws Exception {
    try (var client = HttpClient.newHttpClient()) {
      var continentBody =
          """
          {"code":"isle-%s","name":" North Isle ","description":"A test continent."}
          """
              .formatted(UUID.randomUUID());
      var first =
          client.sendAsync(
              request("POST", "/continents", continentBody), HttpResponse.BodyHandlers.ofString());
      var second =
          client.sendAsync(
              request("POST", "/continents", continentBody), HttpResponse.BodyHandlers.ofString());
      var responses = List.of(first.get(), second.get());
      assertThat(responses)
          .extracting(HttpResponse::statusCode)
          .containsExactlyInAnyOrder(201, 409);
      var continent =
          responses.stream()
              .filter(response -> response.statusCode() == 201)
              .findFirst()
              .orElseThrow();
      var continentId = json.readTree(continent.body()).get("id").asText();
      assertThat(continent.headers().firstValue("location"))
          .contains("/api/v2/continents/" + continentId);
      assertThat(json.readTree(continent.body()).get("name").asText()).isEqualTo("North Isle");

      var regionBody =
          """
          {"code":"reach-%s","name":"Gold Reach","description":"A test region.",
           "continentId":"%s","terrain":"PLAINS","climate":"TEMPERATE","tags":[" Trade ","ferry"]}
          """
              .formatted(UUID.randomUUID(), continentId);
      var region = send(client, "POST", "/regions", regionBody, 201);
      var regionId = region.get("id").asText();
      assertThat(region.get("tags").toString()).isEqualTo("[\"ferry\",\"trade\"]");
      assertThat(
              send(
                      client,
                      "GET",
                      "/regions?continentId=" + continentId + "&terrain=PLAINS",
                      null,
                      200)
                  .get(0))
          .isEqualTo(region);
      assertThat(
              send(
                  client,
                  "GET",
                  "/regions?continentId=" + continentId + "&terrain=FOREST",
                  null,
                  200))
          .isEmpty();

      var location =
          send(
              client,
              "POST",
              "/locations",
              """
          {"code":"tower-%s","name":"Ferry Tower","description":"An old tower.",
           "regionId":"%s","type":"RUINS","tags":["stone"]}
          """
                  .formatted(UUID.randomUUID(), regionId),
              201);
      var locationPath = "/locations/" + location.get("id").asText();
      var updated =
          send(
              client,
              "PATCH",
              locationPath,
              "{\"description\":\"A quiet tower.\",\"tags\":[]}",
              200);
      assertThat(updated.get("tags")).isEmpty();
      assertThat(updated.get("description").asText()).isEqualTo("A quiet tower.");
      assertThat(
              send(client, "GET", "/locations?regionId=" + regionId + "&type=RUINS", null, 200)
                  .get(0))
          .isEqualTo(updated);
      assertThat(
              send(client, "PATCH", locationPath, "{\"type\":\"CITY\"}", 400).get("code").asText())
          .isEqualTo("invalid_request");
      assertThat(send(client, "GET", locationPath, null, 200)).isEqualTo(updated);
      assertThat(
              send(client, "GET", "/regions?terrain=PLAINS&terrain=FOREST", null, 400)
                  .get("code")
                  .asText())
          .isEqualTo("invalid_request");
      assertThat(
              send(
                      client,
                      "POST",
                      "/regions",
                      regionBody.replace(continentId, UUID.randomUUID().toString()),
                      404)
                  .get("code")
                  .asText())
          .isEqualTo("continent_not_found");
    }
  }

  @Test
  void resolvesTheSeededGuildHomeThroughTheCatalog() throws Exception {
    try (var client = HttpClient.newHttpClient()) {
      var guild = send(client, "GET", "/guild", null, 200);
      var location =
          send(client, "GET", "/locations/" + guild.get("locationId").asText(), null, 200);
      assertThat(location.get("code").asText()).isEqualTo("thornhaven");
      assertThat(location.get("type").asText()).isEqualTo("CITY");
      var region = send(client, "GET", "/regions/" + location.get("regionId").asText(), null, 200);
      assertThat(region.get("code").asText()).isEqualTo("whispering-reach");
      var continent =
          send(client, "GET", "/continents/" + region.get("continentId").asText(), null, 200);
      assertThat(continent.get("code").asText()).isEqualTo("vardheim");
      var continents = send(client, "GET", "/continents", null, 200);
      assertThat(
              StreamSupport.stream(continents.spliterator(), false)
                  .map(node -> node.get("code").asText()))
          .isSorted();
    }
  }

  @Test
  void upgradesV10WithItsRosterAndRejectsAnUnsuitableHome() {
    var schema = "geography_upgrade_" + UUID.randomUUID().toString().replace("-", "");
    var guildId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    var adventurerId = UUID.randomUUID();
    var partyId = UUID.randomUUID();
    try {
      Flyway.configure().dataSource(dataSource).schemas(schema).target("10").load().migrate();
      jdbc.sql("INSERT INTO " + schema + ".adventurers VALUES (:id, :guild, 'Mira', 'SCOUT', NULL)")
          .param("id", adventurerId)
          .param("guild", guildId)
          .update();
      jdbc.sql(
              "INSERT INTO "
                  + schema
                  + ".parties VALUES (:id, :guild, 'Lantern Company', 'BRONZE')")
          .param("id", partyId)
          .param("guild", guildId)
          .update();
      jdbc.sql(
              "INSERT INTO "
                  + schema
                  + ".party_members VALUES (:member, :party, 'Mira', 'SCOUT', 1)")
          .param("member", adventurerId)
          .param("party", partyId)
          .update();

      var latest = Flyway.configure().dataSource(dataSource).schemas(schema).load();
      var seedVersion =
          Arrays.stream(latest.info().all())
              .filter(migration -> migration.getDescription().equals("seed vardheim catalog"))
              .findFirst()
              .orElseThrow()
              .getVersion()
              .getVersion();
      Flyway.configure()
          .dataSource(dataSource)
          .schemas(schema)
          .target(seedVersion)
          .load()
          .migrate();
      jdbc.sql("UPDATE " + schema + ".locations SET type = 'RUINS' WHERE code = 'thornhaven'")
          .update();
      assertThatThrownBy(latest::migrate)
          .isInstanceOf(FlywayException.class)
          .hasMessageContaining("Configured guild or its home settlement is missing");
      jdbc.sql("UPDATE " + schema + ".locations SET type = 'CITY' WHERE code = 'thornhaven'")
          .update();
      latest.migrate();

      assertThat(
              jdbc.sql(
                      "SELECT adventurer_id FROM " + schema + ".party_members WHERE party_id = :id")
                  .param("id", partyId)
                  .query(UUID.class)
                  .single())
          .isEqualTo(adventurerId);
      assertThat(
              jdbc.sql(
                      "SELECT l.code FROM "
                          + schema
                          + ".guilds g JOIN "
                          + schema
                          + ".locations l ON l.id = g.location_id WHERE g.id = :id")
                  .param("id", guildId)
                  .query(String.class)
                  .single())
          .isEqualTo("thornhaven");
    } finally {
      jdbc.sql("DROP SCHEMA IF EXISTS " + schema + " CASCADE").update();
    }
  }

  private JsonNode send(HttpClient client, String method, String path, String body, int status)
      throws Exception {
    var response = client.send(request(method, path, body), HttpResponse.BodyHandlers.ofString());
    assertThat(response.statusCode())
        .as("%s %s received %s", method, path, response.body())
        .isEqualTo(status);
    return json.readTree(response.body());
  }

  private HttpRequest request(String method, String path, String body) {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v2" + path))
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
