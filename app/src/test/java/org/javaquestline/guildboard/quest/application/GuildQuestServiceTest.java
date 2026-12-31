package org.javaquestline.guildboard.quest.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Guild;
import org.javaquestline.guildboard.party.adapter.storage.InMemoryPartyStore;
import org.javaquestline.guildboard.party.application.PartyClaimProfile;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.quest.adapter.storage.InMemoryGuildQuestStore;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttemptException;
import org.javaquestline.guildboard.quest.domain.GuildQuestClaimException;
import org.javaquestline.guildboard.quest.domain.QuestAvailabilityException;
import org.junit.jupiter.api.Test;

class GuildQuestServiceTest {
  @Test
  void claimsEligibleQuestAndCapturesPartyAndRewardSnapshot() {
    var now = Instant.parse("2026-12-30T12:00:00Z");
    var questId = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
    var attemptId = UUID.fromString("8b40f553-a7e6-4bde-b254-1b767e25d941");
    var reclaimedAttemptId = UUID.fromString("9b40f553-a7e6-4bde-b254-1b767e25d941");
    var partyId = UUID.fromString("abf1a199-0be2-4bbc-a4ee-058789ccafcb");
    var partyStore = new InMemoryPartyStore();
    partyStore.create(
        new Party(
            partyId,
            Guild.CONFIGURED_ID,
            "Silver party",
            PartyRank.SILVER,
            List.of(
                member(1),
                new PartyMember(new UUID(0, 2), Guild.CONFIGURED_ID, "Scout 2", "SCOUT"))));
    var questStore = new InMemoryGuildQuestStore();
    var ids = List.of(questId, attemptId, reclaimedAttemptId).iterator();
    var service =
        new GuildQuestService(
            questStore,
            new PartyService(partyStore, ignored -> Optional.empty()),
            Clock.fixed(now, ZoneOffset.UTC),
            ids::next);
    var posted =
        service.post("The Bell", "Silence it", GuildQuest.Difficulty.EASY, 80, null, null, null);

    var claimed = service.claim(posted.id(), partyId);

    assertThat(claimed.status()).isEqualTo(GuildQuest.Status.CLAIMED);
    assertThat(claimed.activeAttempt().id()).isEqualTo(attemptId);
    assertThat(claimed.activeAttempt().partyId()).isEqualTo(partyId);
    assertThat(claimed.activeAttempt().partyName()).isEqualTo("Silver party");
    assertThat(claimed.activeAttempt().promisedGold()).isEqualTo(80);
    assertThat(claimed.activeAttempt().startedAt()).isEqualTo(now);
    assertThat(questStore.findById(questId)).contains(claimed);
    assertThat(partyStore.activeQuestAttemptCount(partyId)).isEqualTo(1);
    assertThat(questStore.findAvailable(GuildQuestFilter.ALL, now)).isEmpty();

    var released = service.release(questId, attemptId);
    assertThat(released.status()).isEqualTo(GuildQuest.Status.OPEN);
    assertThat(released.activeAttempt()).isNull();
    assertThat(partyStore.activeQuestAttemptCount(partyId)).isZero();
    assertThat(service.attemptsForParty(partyId))
        .extracting(GuildQuestAttempt::status)
        .containsExactly(GuildQuestAttempt.Status.RELEASED);

    var reclaimed = service.claim(questId, partyId);
    assertThat(reclaimed.activeAttempt().id()).isEqualTo(reclaimedAttemptId);
    assertThat(reclaimed.activeAttempt().id()).isNotEqualTo(attemptId);
    assertThat(service.attemptsForParty(partyId))
        .extracting(GuildQuestAttempt::status)
        .containsExactly(GuildQuestAttempt.Status.RELEASED, GuildQuestAttempt.Status.ACTIVE);
    assertThatThrownBy(() -> service.release(questId, attemptId))
        .isInstanceOf(GuildQuestAttemptException.class)
        .hasMessage("Quest attempt has already ended");
  }

  @Test
  void rejectsIneligibleClaimWithoutAttemptOrPartyReservation() {
    var now = Instant.parse("2026-12-30T12:00:00Z");
    var questId = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
    var partyId = UUID.fromString("abf1a199-0be2-4bbc-a4ee-058789ccafcb");
    var partyStore = new InMemoryPartyStore();
    partyStore.create(
        new Party(
            partyId,
            Guild.CONFIGURED_ID,
            "Bronze party",
            PartyRank.BRONZE,
            List.of(
                member(1),
                new PartyMember(new UUID(0, 2), Guild.CONFIGURED_ID, "Scout 2", "SCOUT"))));
    var questStore = new InMemoryGuildQuestStore();
    var service =
        new GuildQuestService(
            questStore,
            new PartyService(partyStore, ignored -> Optional.empty()),
            Clock.fixed(now, ZoneOffset.UTC),
            () -> questId);
    var posted =
        service.post(
            "Hard bell", "A dangerous bell", GuildQuest.Difficulty.HARD, 80, null, null, null);

    assertThatThrownBy(() -> service.claim(posted.id(), partyId))
        .isInstanceOfSatisfying(
            GuildQuestClaimException.class,
            exception ->
                assertThat(exception.reason())
                    .isEqualTo(GuildQuestClaimException.Reason.PARTY_RANK_INSUFFICIENT));

    assertThat(questStore.findById(questId)).contains(posted);
    assertThat(questStore.findById(questId).orElseThrow().activeAttempt()).isNull();
    assertThat(partyStore.activeQuestAttemptCount(partyId)).isZero();
  }

  @Test
  void checksMinimumPartyRankForEachDifficulty() {
    assertThat(GuildQuestService.hasSufficientRank(PartyRank.BRONZE, GuildQuest.Difficulty.EASY))
        .isTrue();
    assertThat(
            GuildQuestService.hasSufficientRank(PartyRank.BRONZE, GuildQuest.Difficulty.MODERATE))
        .isFalse();
    assertThat(
            GuildQuestService.hasSufficientRank(PartyRank.SILVER, GuildQuest.Difficulty.MODERATE))
        .isTrue();
    assertThat(GuildQuestService.hasSufficientRank(PartyRank.SILVER, GuildQuest.Difficulty.HARD))
        .isFalse();
    assertThat(GuildQuestService.hasSufficientRank(PartyRank.GOLD, GuildQuest.Difficulty.HARD))
        .isTrue();
  }

  @Test
  void combinesQuestRequirementsWithTheNarrowPartyProfile() {
    var now = Instant.parse("2026-12-30T12:00:00Z");
    var deadline = now.plusSeconds(60);
    var quest =
        new GuildQuest(
            UUID.randomUUID(),
            Guild.CONFIGURED_ID,
            "The Bell",
            "Silence it",
            GuildQuest.Difficulty.MODERATE,
            80,
            now.minusSeconds(1),
            null,
            deadline,
            null);
    var eligibleParty =
        new PartyClaimProfile(
            UUID.randomUUID(), Guild.CONFIGURED_ID, "Silver party", PartyRank.SILVER, 2);

    GuildQuestService.requireClaimEligibility(quest, eligibleParty, 2, now);

    var ineligibleParty =
        new PartyClaimProfile(
            UUID.randomUUID(), Guild.CONFIGURED_ID, "Bronze party", PartyRank.BRONZE, 2);
    assertThatThrownBy(
            () -> GuildQuestService.requireClaimEligibility(quest, ineligibleParty, 0, now))
        .isInstanceOfSatisfying(
            GuildQuestClaimException.class,
            exception ->
                assertThat(exception.reason())
                    .isEqualTo(GuildQuestClaimException.Reason.PARTY_RANK_INSUFFICIENT));
  }

  @Test
  void postingUsesConfiguredGuildClockAndIdSourceAndStoresQuest() {
    var id = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
    var now = Instant.parse("2026-12-30T12:00:00Z");
    var deadline = now.plusSeconds(3_600);
    var store = new RecordingGuildQuestStore();
    var service =
        new GuildQuestService(store, partyService(), Clock.fixed(now, ZoneOffset.UTC), () -> id);

    var quest =
        service.post(
            "The Bell",
            "Silence the bell",
            GuildQuest.Difficulty.EASY,
            125,
            "Northreach",
            deadline,
            "A pouch of silver");

    assertThat(quest.id()).isEqualTo(id);
    assertThat(quest.issuerGuildId()).isEqualTo(Guild.CONFIGURED_ID);
    assertThat(quest.title()).isEqualTo("The Bell");
    assertThat(quest.description()).isEqualTo("Silence the bell");
    assertThat(quest.difficulty()).isEqualTo(GuildQuest.Difficulty.EASY);
    assertThat(quest.rewardGold()).isEqualTo(125);
    assertThat(quest.createdAt()).isEqualTo(now);
    assertThat(quest.region()).isEqualTo("Northreach");
    assertThat(quest.claimDeadline()).isEqualTo(deadline);
    assertThat(quest.prize()).isEqualTo("A pouch of silver");
    assertThat(store.findById(id)).contains(quest);
  }

  @Test
  void rejectsDeadlineAtCurrentTimeWithoutStoringQuest() {
    var id = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
    var now = Instant.parse("2026-12-30T12:00:00Z");
    var store = new RecordingGuildQuestStore();
    var service =
        new GuildQuestService(store, partyService(), Clock.fixed(now, ZoneOffset.UTC), () -> id);

    assertThatThrownBy(
            () ->
                service.post(
                    "The Bell",
                    "Silence the bell",
                    GuildQuest.Difficulty.EASY,
                    125,
                    null,
                    now,
                    null))
        .isInstanceOfSatisfying(
            QuestAvailabilityException.class,
            exception ->
                assertThat(exception.reason())
                    .isEqualTo(QuestAvailabilityException.Reason.INVALID_DEADLINE));

    assertThat(store.findById(id)).isEmpty();
  }

  private static final class RecordingGuildQuestStore implements GuildQuestStore {
    private final Map<UUID, GuildQuest> quests = new HashMap<>();
    private final Map<UUID, GuildQuestAttempt> attempts = new HashMap<>();

    @Override
    public void add(GuildQuest guildQuest) {
      quests.put(guildQuest.id(), guildQuest);
    }

    @Override
    public List<GuildQuest> findAvailable(GuildQuestFilter filter, Instant now) {
      return List.of();
    }

    @Override
    public Optional<GuildQuest> findById(UUID id) {
      return Optional.ofNullable(quests.get(id));
    }

    @Override
    public Optional<GuildQuest> lockForClaim(UUID id) {
      return findById(id);
    }

    @Override
    public void addAttempt(GuildQuestAttempt attempt) {
      attempts.put(attempt.id(), attempt);
      var quest = quests.get(attempt.questId());
      quests.put(quest.id(), quest.claim(attempt));
    }

    @Override
    public Optional<GuildQuestAttempt> findAttempt(UUID questId, UUID attemptId) {
      return Optional.ofNullable(attempts.get(attemptId))
          .filter(attempt -> attempt.questId().equals(questId));
    }

    @Override
    public GuildQuestAttempt endAttempt(UUID questId, UUID attemptId, Instant endedAt) {
      var attempt = findAttempt(questId, attemptId).orElseThrow();
      var ended = attempt.end(endedAt);
      attempts.put(attemptId, ended);
      return ended;
    }

    @Override
    public List<GuildQuestAttempt> findAttemptsForParty(UUID partyId) {
      return attempts.values().stream()
          .filter(attempt -> attempt.partyId().equals(partyId))
          .sorted(Comparator.comparing(GuildQuestAttempt::startedAt))
          .toList();
    }
  }

  private static PartyService partyService() {
    return new PartyService(new InMemoryPartyStore(), ignored -> Optional.empty());
  }

  private static PartyMember member(long id) {
    return new PartyMember(new UUID(0, id), Guild.CONFIGURED_ID, "Scout " + id, "SCOUT");
  }
}
