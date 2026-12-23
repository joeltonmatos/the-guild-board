package org.javaquestline.guildboard.party.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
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
class PartyHttpTest {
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
  void createsPartyWithItsFoundingMember() throws Exception {
    var founderId = registerAdventurer("Mira Ashwood", "SCOUT");

    var response =
        post(
            "/api/v2/parties",
            "{\"name\":\" The Lantern Company \",\"founderAdventurerId\":\"" + founderId + "\"}");

    assertThat(response.statusCode()).isEqualTo(201);
    var party = body(response);
    var partyId = party.get("id").asText();
    assertThat(UUID.fromString(partyId)).isNotNull();
    assertThat(party.get("guildId").asText()).isEqualTo("00000000-0000-0000-0000-000000000001");
    assertThat(party.get("name").asText()).isEqualTo("The Lantern Company");
    assertThat(party.get("rank").asText()).isEqualTo("BRONZE");
    assertThat(party.get("members"))
        .isEqualTo(
            json.readTree(
                "[{\"adventurerId\":\""
                    + founderId
                    + "\",\"name\":\"Mira Ashwood\",\"characterClass\":\"SCOUT\"}]"));
    assertThat(response.headers().firstValue("location")).contains("/api/v2/parties/" + partyId);
  }

  @Test
  void addsAtMostFiveMembersAndRepeatedAdditionKeepsTheRoster() throws Exception {
    var adventurers = new ArrayList<String>();
    for (int i = 0; i < 6; i++) {
      adventurers.add(registerAdventurer("Adventurer " + i, "SCOUT"));
    }
    var party = createParty("Lantern Company", adventurers.getFirst());
    var partyId = party.get("id").asText();
    JsonNode roster = party;

    for (int i = 1; i < 5; i++) {
      var response = addMember(partyId, adventurers.get(i));
      assertThat(response.statusCode()).isEqualTo(200);
      roster = body(response);
    }
    assertThat(roster.get("members")).hasSize(5);

    var repeated = addMember(partyId, adventurers.get(1));
    assertThat(repeated.statusCode()).isEqualTo(200);
    assertThat(body(repeated)).isEqualTo(roster);

    problem(addMember(partyId, adventurers.get(5)), 409, "party_roster_full");
    assertThat(body(addMember(partyId, adventurers.get(1)))).isEqualTo(roster);
  }

  @Test
  void removingMembersPreservesThePartyMinimum() throws Exception {
    var founderId = registerAdventurer("Mira Ashwood", "SCOUT");
    var secondId = registerAdventurer("Tarin Vale", "FIGHTER");
    var party = createParty("Lantern Company", founderId);
    var partyId = party.get("id").asText();
    addMember(partyId, secondId);

    var removed = send("DELETE", "/api/v2/parties/" + partyId + "/members/" + secondId, null);
    assertThat(removed.statusCode()).isEqualTo(204);

    problem(
        send("DELETE", "/api/v2/parties/" + partyId + "/members/" + founderId, null),
        409,
        "party_requires_member");
    assertThat(body(addMember(partyId, founderId)).get("members")).hasSize(1);
  }

  @Test
  void mapsMissingResourcesAndMalformedPartyRequests() throws Exception {
    problem(
        post(
            "/api/v2/parties",
            "{\"name\":\"Lantern Company\",\"founderAdventurerId\":\"00000000-0000-0000-0000-000000000099\"}"),
        404,
        "adventurer_not_found");
    problem(post("/api/v2/parties", "{\"name\":\" \"}"), 400, "invalid_request");
    problem(
        post(
            "/api/v2/parties",
            "{\"name\":\"Lantern Company\",\"founderAdventurerId\":\"not-a-uuid\"}"),
        400,
        "invalid_request");

    var adventurerId = registerAdventurer("Mira Ashwood", "SCOUT");
    var missingParty = "00000000-0000-0000-0000-000000000099";
    problem(addMember(missingParty, adventurerId), 404, "party_not_found");
    problem(
        send("DELETE", "/api/v2/parties/" + missingParty + "/members/" + adventurerId, null),
        404,
        "party_not_found");
    problem(
        send("DELETE", "/api/v2/parties/not-a-uuid/members/" + adventurerId, null),
        400,
        "invalid_request");
  }

  @Test
  void readsPartyWithRosterInJoinOrder() throws Exception {
    var founderId = registerAdventurer("Mira Ashwood", "SCOUT");
    var secondId = registerAdventurer("Tarin Vale", "FIGHTER");
    var thirdId = registerAdventurer("Edda Moss", "HEALER");
    var party = createParty("Lantern Company", founderId);
    var partyId = party.get("id").asText();
    addMember(partyId, secondId);
    addMember(partyId, thirdId);

    var response = send("GET", "/api/v2/parties/" + partyId, null);

    assertThat(response.statusCode()).isEqualTo(200);
    var body = body(response);
    assertThat(body.get("rank").asText()).isEqualTo("BRONZE");
    var members = body.get("members");
    assertThat(members).hasSize(3);
    assertThat(members.get(0).get("adventurerId").asText()).isEqualTo(founderId);
    assertThat(members.get(1).get("adventurerId").asText()).isEqualTo(secondId);
    assertThat(members.get(2).get("adventurerId").asText()).isEqualTo(thirdId);
  }

  @Test
  void replacesPartyRankIdempotentlyAndPreservesItWhenRankIsInvalid() throws Exception {
    var founderId = registerAdventurer("Mira Ashwood", "SCOUT");
    var party = createParty("Lantern Company", founderId);
    var partyId = party.get("id").asText();
    var path = "/api/v2/parties/" + partyId + "/rank";

    var updated = send("PUT", path, "{\"rank\":\"SILVER\"}");
    assertThat(updated.statusCode()).isEqualTo(200);
    assertThat(body(updated).get("rank").asText()).isEqualTo("SILVER");
    assertThat(body(send("PUT", path, "{\"rank\":\"SILVER\"}"))).isEqualTo(body(updated));

    problem(send("PUT", path, "{\"rank\":\"PLATINUM\"}"), 400, "invalid_request");
    problem(send("PUT", path, "{\"rank\":null}"), 400, "invalid_request");
    assertThat(body(send("GET", "/api/v2/parties/" + partyId, null)).get("rank").asText())
        .isEqualTo("SILVER");
  }

  @Test
  void mapsMissingAndMalformedPartyReadAndRankRequests() throws Exception {
    var missingParty = "00000000-0000-0000-0000-000000000099";

    problem(send("GET", "/api/v2/parties/" + missingParty, null), 404, "party_not_found");
    problem(
        send("PUT", "/api/v2/parties/" + missingParty + "/rank", "{\"rank\":\"GOLD\"}"),
        404,
        "party_not_found");
    problem(send("GET", "/api/v2/parties/not-a-uuid", null), 400, "invalid_request");
    problem(
        send("PUT", "/api/v2/parties/not-a-uuid/rank", "{\"rank\":\"GOLD\"}"),
        400,
        "invalid_request");
  }

  protected String registerAdventurer(String name, String characterClass) throws Exception {
    var response =
        post(
            "/api/v2/adventurers",
            "{\"name\":\"" + name + "\",\"characterClass\":\"" + characterClass + "\"}");
    assertThat(response.statusCode()).isEqualTo(201);
    return body(response).get("id").asText();
  }

  protected JsonNode createParty(String name, String founderId) throws Exception {
    var response =
        post(
            "/api/v2/parties",
            "{\"name\":\"" + name + "\",\"founderAdventurerId\":\"" + founderId + "\"}");
    assertThat(response.statusCode()).isEqualTo(201);
    return body(response);
  }

  protected HttpResponse<String> addMember(String partyId, String adventurerId) throws Exception {
    return post(
        "/api/v2/parties/" + partyId + "/members", "{\"adventurerId\":\"" + adventurerId + "\"}");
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
}
