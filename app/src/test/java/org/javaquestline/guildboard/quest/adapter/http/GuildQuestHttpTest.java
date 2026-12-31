package org.javaquestline.guildboard.quest.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Guild;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.quest.application.GuildQuestStore;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test-memory")
@Import(org.javaquestline.guildboard.InMemoryTestConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GuildQuestHttpTest {
  @LocalServerPort private int port;
  @Autowired private ObjectMapper json;
  @Autowired private GuildQuestStore guildQuestStore;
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
  void postsGuildQuestWithServerOwnedIdentityAndLocation() throws Exception {
    var before = Instant.now();
    var response =
        send(
            "POST",
            "/api/v2/quests",
            """
            {"title":" The Bell ","description":" Silence it ","difficulty":"EASY","rewardGold":80,"region":" Northreach ","prize":" Silver key "}
            """);

    assertThat(response.statusCode()).isEqualTo(201);
    var body = json.readTree(response.body());
    var id = body.get("id").asText();
    assertThat(Instant.parse(body.get("createdAt").asText())).isBetween(before, Instant.now());
    assertThat(body.get("issuerGuildId").asText())
        .isEqualTo("00000000-0000-0000-0000-000000000001");
    assertThat(body.get("title").asText()).isEqualTo("The Bell");
    assertThat(body.get("description").asText()).isEqualTo("Silence it");
    assertThat(body.get("difficulty").asText()).isEqualTo("EASY");
    assertThat(body.get("rewardGold").asInt()).isEqualTo(80);
    assertThat(body.get("status").asText()).isEqualTo("OPEN");
    assertThat(body.get("region").asText()).isEqualTo("Northreach");
    assertThat(body.get("prize").asText()).isEqualTo("Silver key");
    assertThat(body.has("activeAttemptId")).isFalse();
    assertThat(response.headers().firstValue("location")).contains("/api/v2/quests/" + id);
  }

  @Test
  void rejectsInvalidPostingInputWithStableProblemCode() throws Exception {
    for (var body :
        new String[] {
          "{}",
          "{\"title\":\" \",\"description\":\"x\",\"difficulty\":\"EASY\",\"rewardGold\":1}",
          "{\"title\":\"x\",\"description\":\"x\",\"difficulty\":\"UNKNOWN\",\"rewardGold\":1}",
          "{\"title\":\"x\",\"description\":\"x\",\"difficulty\":\"EASY\",\"rewardGold\":-1}",
          "{\"title\":\"x\",\"description\":\"x\",\"difficulty\":\"EASY\",\"rewardGold\":1,\"region\":\" \"}",
          "{\"title\":\"x\",\"description\":\"x\",\"difficulty\":\"EASY\",\"rewardGold\":1,\"claimDeadline\":\"2020-01-01T00:00:00Z\"}"
        }) {
      var response = send("POST", "/api/v2/quests", body);
      assertThat(response.statusCode()).isEqualTo(400);
      JsonNode problem = json.readTree(response.body());
      assertThat(problem.get("code").asText()).isEqualTo("invalid_request");
    }
  }

  @Test
  void browsesAvailableGuildQuestsInPublicationOrderWithCombinedFilters() throws Exception {
    var first = publish("Read first", "ReadOrder", "EASY");
    var second = publish("Read second", "ReadOrder", "HARD");
    publish("Different region", "Elsewhere", "HARD");

    var allInRegion = send("GET", "/api/v2/quests?region=ReadOrder", "");
    assertThat(allInRegion.statusCode()).isEqualTo(200);
    JsonNode quests = json.readTree(allInRegion.body());
    var orderedIds = new ArrayList<String>();
    quests.forEach(quest -> orderedIds.add(quest.get("id").asText()));
    assertThat(orderedIds).containsExactly(first, second);

    var combined = send("GET", "/api/v2/quests?region=ReadOrder&difficulty=HARD", "");
    assertThat(combined.statusCode()).isEqualTo(200);
    var combinedIds = new ArrayList<String>();
    json.readTree(combined.body()).forEach(quest -> combinedIds.add(quest.get("id").asText()));
    assertThat(combinedIds).containsExactly(second);
  }

  @Test
  void readsGuildQuestAndKeepsLegacyDetailsIsolated() throws Exception {
    var guildQuestId = publish("Details", "DetailRegion", "EASY");
    var detail = send("GET", "/api/v2/quests/" + guildQuestId, "");
    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(json.readTree(detail.body()).get("id").asText()).isEqualTo(guildQuestId);

    var legacy =
        send(
            "POST", "/api/v1/quests", "{\"title\":\"Legacy details\",\"description\":\"v1 only\"}");
    assertThat(legacy.statusCode()).isEqualTo(201);
    var legacyId = json.readTree(legacy.body()).get("id").asText();
    assertThat(send("GET", "/api/v2/quests/" + legacyId, "").statusCode()).isEqualTo(404);
    assertThat(send("GET", "/api/v1/quests/" + guildQuestId, "").statusCode()).isEqualTo(404);

    var guildBoard = send("GET", "/api/v2/quests?region=DetailRegion", "");
    var guildBoardIds = new ArrayList<String>();
    json.readTree(guildBoard.body()).forEach(quest -> guildBoardIds.add(quest.get("id").asText()));
    assertThat(guildBoardIds).contains(guildQuestId).doesNotContain(legacyId);
    var legacyBoard = send("GET", "/api/v1/quests", "");
    var legacyBoardIds = new ArrayList<String>();
    json.readTree(legacyBoard.body())
        .forEach(quest -> legacyBoardIds.add(quest.get("id").asText()));
    assertThat(legacyBoardIds).doesNotContain(guildQuestId);
  }

  @Test
  void rejectsMalformedIdsUnknownQuestsAndInvalidFilters() throws Exception {
    var malformedId = send("GET", "/api/v2/quests/not-a-uuid", "");
    assertThat(malformedId.statusCode()).isEqualTo(400);
    assertThat(json.readTree(malformedId.body()).get("code").asText()).isEqualTo("invalid_request");

    var missingQuest = send("GET", "/api/v2/quests/" + UUID.randomUUID(), "");
    assertThat(missingQuest.statusCode()).isEqualTo(404);
    assertThat(json.readTree(missingQuest.body()).get("code").asText())
        .isEqualTo("quest_not_found");

    for (var path :
        new String[] {
          "/api/v2/quests?region=%20",
          "/api/v2/quests?region=" + "r".repeat(81),
          "/api/v2/quests?difficulty=UNKNOWN"
        }) {
      var response = send("GET", path, "");
      assertThat(response.statusCode()).isEqualTo(400);
      assertThat(json.readTree(response.body()).get("code").asText()).isEqualTo("invalid_request");
    }
  }

  @Test
  void claimsGuildQuestAndReturnsPartySnapshot() throws Exception {
    var questId = publish("Claim me", "ClaimRegion", "EASY");
    var partyId = createParty(PartyRank.SILVER, 2);

    var response = send("POST", "/api/v2/quests/" + questId + "/claim", claimBody(partyId));

    assertThat(response.statusCode()).isEqualTo(200);
    var body = json.readTree(response.body());
    assertThat(body.get("status").asText()).isEqualTo("CLAIMED");
    assertThat(body.get("activeAttemptId").asText()).isNotBlank();
    assertThat(body.get("claimedByPartyId").asText()).isEqualTo(partyId.toString());
    assertThat(body.get("claimedByPartyName").asText()).contains("Test party");
    var firstAttemptId = body.get("activeAttemptId").asText();

    var repeated = send("POST", "/api/v2/quests/" + questId + "/claim", claimBody(partyId));
    assertThat(repeated.statusCode()).isEqualTo(409);
    assertThat(json.readTree(repeated.body()).get("code").asText())
        .isEqualTo("quest_already_claimed");

    var unrelatedQuestId =
        UUID.fromString(publish("Other release target", "OtherReleaseRegion", "EASY"));
    var wrongAttemptRelease =
        send(
            "POST",
            "/api/v2/quests/" + unrelatedQuestId + "/attempts/" + firstAttemptId + "/release",
            "");
    assertThat(wrongAttemptRelease.statusCode()).isEqualTo(404);
    assertThat(json.readTree(wrongAttemptRelease.body()).get("code").asText())
        .isEqualTo("quest_attempt_not_found");

    var newMemberId = registerAdventurer("Late member " + UUID.randomUUID());
    var blockedRosterChange =
        send(
            "POST",
            "/api/v2/parties/" + partyId + "/members",
            "{\"adventurerId\":\"" + newMemberId + "\"}");
    assertThat(blockedRosterChange.statusCode()).isEqualTo(409);
    assertThat(json.readTree(blockedRosterChange.body()).get("code").asText())
        .isEqualTo("party_roster_locked");

    var released =
        send("POST", "/api/v2/quests/" + questId + "/attempts/" + firstAttemptId + "/release", "");
    assertThat(released.statusCode()).isEqualTo(200);
    var releasedQuest = json.readTree(released.body());
    assertThat(releasedQuest.get("status").asText()).isEqualTo("OPEN");
    assertThat(releasedQuest.has("activeAttemptId")).isFalse();

    var historyResponse = send("GET", "/api/v2/parties/" + partyId + "/quest-attempts", "");
    assertThat(historyResponse.statusCode()).isEqualTo(200);
    var history = json.readTree(historyResponse.body());
    assertThat(history).hasSize(1);
    assertThat(history.get(0).get("id").asText()).isEqualTo(firstAttemptId);
    assertThat(history.get(0).get("status").asText()).isEqualTo("RELEASED");
    assertThat(history.get(0).get("endedAt")).isNotNull();

    var repeatedRelease =
        send("POST", "/api/v2/quests/" + questId + "/attempts/" + firstAttemptId + "/release", "");
    assertThat(repeatedRelease.statusCode()).isEqualTo(409);
    assertThat(json.readTree(repeatedRelease.body()).get("code").asText())
        .isEqualTo("quest_attempt_ended");

    var rosterChangeAfterRelease =
        send(
            "POST",
            "/api/v2/parties/" + partyId + "/members",
            "{\"adventurerId\":\"" + newMemberId + "\"}");
    assertThat(rosterChangeAfterRelease.statusCode()).isEqualTo(200);

    var reclaimed = send("POST", "/api/v2/quests/" + questId + "/claim", claimBody(partyId));
    assertThat(reclaimed.statusCode()).isEqualTo(200);
    var secondAttemptId = json.readTree(reclaimed.body()).get("activeAttemptId").asText();
    assertThat(secondAttemptId).isNotEqualTo(firstAttemptId);
    var fullHistory =
        json.readTree(send("GET", "/api/v2/parties/" + partyId + "/quest-attempts", "").body());
    assertThat(fullHistory).hasSize(2);
    assertThat(fullHistory.get(0).get("id").asText()).isEqualTo(firstAttemptId);
    assertThat(fullHistory.get(0).get("status").asText()).isEqualTo("RELEASED");
    assertThat(fullHistory.get(1).get("id").asText()).isEqualTo(secondAttemptId);
    assertThat(fullHistory.get(1).get("status").asText()).isEqualTo("ACTIVE");

    var wrongQuestRelease =
        send(
            "POST",
            "/api/v2/quests/" + UUID.randomUUID() + "/attempts/" + firstAttemptId + "/release",
            "");
    assertThat(wrongQuestRelease.statusCode()).isEqualTo(404);
    assertThat(json.readTree(wrongQuestRelease.body()).get("code").asText())
        .isEqualTo("quest_not_found");
  }

  @Test
  void rejectsIneligibleAndCapacityLimitedClaimsWithoutMutatingQuest() throws Exception {
    var oneMemberQuestId = UUID.fromString(publish("One member", "OneMemberRegion", "EASY"));
    var oneMemberPartyId = createParty(PartyRank.GOLD, 1);
    assertClaimFailure(oneMemberQuestId, oneMemberPartyId, 409, "party_not_eligible");

    var rankQuestId = UUID.fromString(publish("Rank test", "RankRegion", "HARD"));
    var bronzePartyId = createParty(PartyRank.BRONZE, 2);
    assertClaimFailure(rankQuestId, bronzePartyId, 409, "party_rank_insufficient");

    var capacityQuestId = UUID.fromString(publish("Capacity test", "CapacityRegion", "EASY"));
    var fullPartyId = createParty(PartyRank.GOLD, 2);
    for (var index = 0; index < 3; index++) {
      var activeQuestId = publish("Active " + index, "ActiveRegion" + index, "EASY");
      var activeClaim =
          send("POST", "/api/v2/quests/" + activeQuestId + "/claim", claimBody(fullPartyId));
      assertThat(activeClaim.statusCode()).isEqualTo(200);
    }
    assertClaimFailure(capacityQuestId, fullPartyId, 409, "party_quest_limit_reached");

    var missingPartyQuestId =
        UUID.fromString(publish("Missing party", "MissingPartyRegion", "EASY"));
    assertClaimFailure(missingPartyQuestId, UUID.randomUUID(), 404, "party_not_found");
  }

  @Test
  void rejectsExpiredClaimWithoutCreatingAttempt() throws Exception {
    var now = Instant.now();
    var expiredQuestId = UUID.randomUUID();
    guildQuestStore.add(
        new GuildQuest(
            expiredQuestId,
            Guild.CONFIGURED_ID,
            "Expired bell",
            "Too late",
            GuildQuest.Difficulty.EASY,
            1,
            now.minusSeconds(120),
            null,
            now.minusSeconds(60),
            null));
    var partyId = createParty(PartyRank.GOLD, 2);

    assertClaimFailure(expiredQuestId, partyId, 409, "quest_expired");
    var detail = send("GET", "/api/v2/quests/" + expiredQuestId, "");
    assertThat(json.readTree(detail.body()).get("status").asText()).isEqualTo("OPEN");
  }

  @Test
  void validatesPartyHistoryIdsAndUnknownParty() throws Exception {
    var malformed = send("GET", "/api/v2/parties/not-a-uuid/quest-attempts", "");
    assertThat(malformed.statusCode()).isEqualTo(400);
    assertThat(json.readTree(malformed.body()).get("code").asText()).isEqualTo("invalid_request");

    var missing = send("GET", "/api/v2/parties/" + UUID.randomUUID() + "/quest-attempts", "");
    assertThat(missing.statusCode()).isEqualTo(404);
    assertThat(json.readTree(missing.body()).get("code").asText()).isEqualTo("party_not_found");
  }

  private String publish(String title, String region, String difficulty) throws Exception {
    var response =
        send(
            "POST",
            "/api/v2/quests",
            "{\"title\":\""
                + title
                + "\",\"description\":\"A description\",\"difficulty\":\""
                + difficulty
                + "\",\"rewardGold\":1,\"region\":\""
                + region
                + "\"}");
    assertThat(response.statusCode()).isEqualTo(201);
    return json.readTree(response.body()).get("id").asText();
  }

  private UUID createParty(PartyRank rank, int rosterSize) throws Exception {
    var founderId = registerAdventurer("Founder " + UUID.randomUUID());
    var createParty =
        send(
            "POST",
            "/api/v2/parties",
            "{\"name\":\"Test party "
                + UUID.randomUUID()
                + "\",\"founderAdventurerId\":\""
                + founderId
                + "\"}");
    assertThat(createParty.statusCode()).isEqualTo(201);
    var partyId = UUID.fromString(json.readTree(createParty.body()).get("id").asText());

    for (var index = 1; index < rosterSize; index++) {
      var memberId = registerAdventurer("Member " + UUID.randomUUID());
      var added =
          send(
              "POST",
              "/api/v2/parties/" + partyId + "/members",
              "{\"adventurerId\":\"" + memberId + "\"}");
      assertThat(added.statusCode()).isEqualTo(200);
    }

    if (rank != PartyRank.BRONZE) {
      var ranked =
          send("PUT", "/api/v2/parties/" + partyId + "/rank", "{\"rank\":\"" + rank + "\"}");
      assertThat(ranked.statusCode()).isEqualTo(200);
    }
    return partyId;
  }

  private UUID registerAdventurer(String name) throws Exception {
    var response =
        send(
            "POST",
            "/api/v2/adventurers",
            "{\"name\":\"" + name + "\",\"characterClass\":\"SCOUT\"}");
    assertThat(response.statusCode()).isEqualTo(201);
    return UUID.fromString(json.readTree(response.body()).get("id").asText());
  }

  private void assertClaimFailure(UUID questId, UUID partyId, int status, String code)
      throws Exception {
    var response = send("POST", "/api/v2/quests/" + questId + "/claim", claimBody(partyId));
    assertThat(response.statusCode()).isEqualTo(status);
    assertThat(json.readTree(response.body()).get("code").asText()).isEqualTo(code);
    var detail = send("GET", "/api/v2/quests/" + questId, "");
    assertThat(json.readTree(detail.body()).get("status").asText()).isEqualTo("OPEN");
  }

  private String claimBody(UUID partyId) {
    return "{\"partyId\":\"" + partyId + "\"}";
  }

  private HttpResponse<String> send(String method, String path, String body) throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(10))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString(body))
            .build();
    return client.send(request, HttpResponse.BodyHandlers.ofString());
  }
}
