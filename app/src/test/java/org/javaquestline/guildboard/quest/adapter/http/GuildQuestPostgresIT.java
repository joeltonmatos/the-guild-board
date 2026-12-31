package org.javaquestline.guildboard.quest.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.javaquestline.guildboard.guild.application.GuildService;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.party.domain.PartyRosterLocked;
import org.javaquestline.guildboard.quest.application.GuildQuestFilter;
import org.javaquestline.guildboard.quest.application.GuildQuestService;
import org.javaquestline.guildboard.quest.application.GuildQuestStore;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.GuildQuestClaimException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles(value = "postgres-it", inheritProfiles = false)
class GuildQuestPostgresIT extends GuildQuestHttpTest {
  @Autowired private DataSource datasource;
  @Autowired private GuildQuestService guildQuests;
  @Autowired private GuildQuestStore guildQuestStore;
  @Autowired private GuildService guilds;
  @Autowired private PartyService parties;
  @Autowired private QuestService legacyQuests;
  @Autowired private QuestStore legacyQuestStore;

  @BeforeEach
  void emptyDedicatedDatabase() {
    var sql = new JdbcTemplate(datasource);
    assertThat(sql.queryForObject("SELECT current_database()", String.class)).endsWith("_it");
    clearQuestState(sql);
  }

  @AfterEach
  void clearDedicatedQuestState() {
    clearQuestState(new JdbcTemplate(datasource));
  }

  private void clearQuestState(JdbcTemplate sql) {
    sql.execute(
        "TRUNCATE party_quest_reservations, quest_attempt_reports, quest_attempts, quests, quest_party_claim_locks RESTART IDENTITY");
  }

  @Test
  void storesGuildQuestsWithoutExposingThemThroughLegacyStore() {
    var guildQuest =
        guildQuests.post(
            "The Bell", "Silence it", GuildQuest.Difficulty.EASY, 80, null, null, null);

    assertThat(guildQuestStore.findById(guildQuest.id())).contains(guildQuest);
    assertThat(legacyQuestStore.findById(guildQuest.id())).isEmpty();

    var legacyQuest = legacyQuests.post("Old bell", "Keep this in the v1 workflow.");

    assertThat(legacyQuestStore.findById(legacyQuest.id())).contains(legacyQuest);
    assertThat(guildQuestStore.findById(legacyQuest.id())).isEmpty();
    assertThat(
            guildQuestStore.findAvailable(GuildQuestFilter.ALL, Instant.now()).stream()
                .map(GuildQuest::id))
        .contains(guildQuest.id())
        .doesNotContain(legacyQuest.id());
    assertThat(
            new JdbcTemplate(datasource)
                .queryForObject(
                    "SELECT workflow FROM quests WHERE id = ?", String.class, guildQuest.id()))
        .isEqualTo("GUILD");
  }

  @Test
  void concurrentClaimsForOneQuestHaveExactlyOneWinner() throws Exception {
    var quest =
        guildQuests.post(
            "Shared bell",
            "Only one party can claim it",
            GuildQuest.Difficulty.EASY,
            80,
            null,
            null,
            null);
    var firstParty = createParty("First party", PartyRank.SILVER, 2);
    var secondParty = createParty("Second party", PartyRank.SILVER, 2);
    var ready = new CountDownLatch(1);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var first =
          submitClaim(
              executor,
              ready,
              quest.id(),
              firstParty.id(),
              GuildQuestClaimException.Reason.QUEST_ALREADY_CLAIMED);
      var second =
          submitClaim(
              executor,
              ready,
              quest.id(),
              secondParty.id(),
              GuildQuestClaimException.Reason.QUEST_ALREADY_CLAIMED);
      ready.countDown();

      assertThat(List.of(first.get(), second.get()).stream().filter(Boolean::booleanValue).count())
          .isEqualTo(1);
      assertThat(
              new JdbcTemplate(datasource)
                  .queryForObject(
                      "SELECT count(*) FROM quest_attempts WHERE quest_id = ? AND party_id IS NOT NULL AND ended_at IS NULL",
                      Long.class,
                      quest.id()))
          .isEqualTo(1L);
      assertThat(
              new JdbcTemplate(datasource)
                  .queryForObject("SELECT count(*) FROM party_quest_reservations", Long.class))
          .isEqualTo(1L);
      assertThat(guildQuestStore.findById(quest.id()).orElseThrow().status())
          .isEqualTo(GuildQuest.Status.CLAIMED);
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void concurrentClaimsForDifferentQuestsCannotExceedPartyCapacity() throws Exception {
    var party = createParty("Last slot", PartyRank.GOLD, 2);
    for (var index = 0; index < 2; index++) {
      var occupied =
          guildQuests.post(
              "Occupied " + index,
              "Already claimed",
              GuildQuest.Difficulty.EASY,
              10,
              null,
              null,
              null);
      guildQuests.claim(occupied.id(), party.id());
    }
    var firstQuest =
        guildQuests.post(
            "First last slot", "Race one", GuildQuest.Difficulty.EASY, 10, null, null, null);
    var secondQuest =
        guildQuests.post(
            "Second last slot", "Race two", GuildQuest.Difficulty.EASY, 10, null, null, null);
    var ready = new CountDownLatch(1);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var first =
          submitClaim(
              executor,
              ready,
              firstQuest.id(),
              party.id(),
              GuildQuestClaimException.Reason.PARTY_QUEST_LIMIT_REACHED);
      var second =
          submitClaim(
              executor,
              ready,
              secondQuest.id(),
              party.id(),
              GuildQuestClaimException.Reason.PARTY_QUEST_LIMIT_REACHED);
      ready.countDown();

      assertThat(List.of(first.get(), second.get()).stream().filter(Boolean::booleanValue).count())
          .isEqualTo(1);
      assertThat(parties.activeQuestAttemptCount(party.id())).isEqualTo(3);
      assertThat(
              new JdbcTemplate(datasource)
                  .queryForObject("SELECT count(*) FROM party_quest_reservations", Long.class))
          .isEqualTo(3L);
      assertThat(
              List.of(
                      guildQuestStore.findById(firstQuest.id()).orElseThrow().status(),
                      guildQuestStore.findById(secondQuest.id()).orElseThrow().status())
                  .stream()
                  .filter(status -> status == GuildQuest.Status.CLAIMED)
                  .count())
          .isEqualTo(1);
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void activeGuildAttemptPreventsPostgresRosterChanges() {
    var party = createParty("Locked roster", PartyRank.SILVER, 2);
    var quest =
        guildQuests.post(
            "Roster bell", "Keep its roster", GuildQuest.Difficulty.EASY, 10, null, null, null);
    guildQuests.claim(quest.id(), party.id());

    assertThatThrownBy(
            () -> parties.removeMember(party.id(), party.members().get(1).adventurerId()))
        .isInstanceOf(PartyRosterLocked.class);
  }

  @Test
  void releaseAfterDeadlinePreservesHistoryAndKeepsQuestOffTheBoard() {
    var party = createParty("Release after deadline", PartyRank.SILVER, 2);
    var quest =
        guildQuests.post(
            "Expiring bell",
            "Release remains available",
            GuildQuest.Difficulty.EASY,
            30,
            null,
            null,
            null);
    var claimed = guildQuests.claim(quest.id(), party.id());
    new JdbcTemplate(datasource)
        .update(
            "UPDATE quests SET claim_deadline = now() - interval '1 second' WHERE id = ?",
            quest.id());

    var released = guildQuests.release(quest.id(), claimed.activeAttempt().id());

    assertThat(released.status()).isEqualTo(GuildQuest.Status.OPEN);
    assertThat(released.claimDeadline()).isBefore(Instant.now());
    assertThat(guildQuestStore.findAvailable(GuildQuestFilter.ALL, Instant.now()))
        .noneMatch(available -> available.id().equals(quest.id()));
    assertThat(guildQuests.attemptsForParty(party.id()))
        .extracting(GuildQuestAttempt::status)
        .containsExactly(GuildQuestAttempt.Status.RELEASED);
    assertThat(parties.activeQuestAttemptCount(party.id())).isZero();
  }

  private Party createParty(String name, PartyRank rank, int rosterSize) {
    var founder = guilds.registerAdventurer(name + " founder", "SCOUT", null);
    var party = parties.create(name, founder.id());
    for (var index = 1; index < rosterSize; index++) {
      var member = guilds.registerAdventurer(name + " member " + index, "SCOUT", null);
      parties.addMember(party.id(), member.id());
    }
    return parties.setRank(party.id(), rank);
  }

  private java.util.concurrent.Future<Boolean> submitClaim(
      java.util.concurrent.ExecutorService executor,
      CountDownLatch ready,
      UUID questId,
      UUID partyId,
      GuildQuestClaimException.Reason expectedFailure) {
    return executor.submit(
        () -> {
          ready.await();
          try {
            guildQuests.claim(questId, partyId);
            return true;
          } catch (GuildQuestClaimException exception) {
            assertThat(exception.reason()).isEqualTo(expectedFailure);
            return false;
          }
        });
  }
}
