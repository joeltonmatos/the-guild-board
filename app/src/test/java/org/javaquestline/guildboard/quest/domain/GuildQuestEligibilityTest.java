package org.javaquestline.guildboard.quest.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.GuildQuest.Difficulty;
import org.junit.jupiter.api.Test;

class GuildQuestEligibilityTest {
  private static final UUID GUILD_ID = UUID.fromString("9b40f553-a7e6-4bde-b254-1b767e25d941");
  private static final Instant NOW = Instant.parse("2026-12-30T12:00:00Z");

  @Test
  void acceptsEligibleRosterBeforeDeadlineWithRemainingPartyCapacity() {
    assertThatCode(
            () ->
                quest(NOW.plusSeconds(1))
                    .requireEligibleForClaim(eligibility(GUILD_ID, 2, true, 2), NOW))
        .doesNotThrowAnyException();
  }

  @Test
  void rejectsPartyFromAnotherGuildOrRosterOutsideTwoToFiveMembers() {
    assertReason(
        quest(null),
        eligibility(UUID.randomUUID(), 2, true, 0),
        GuildQuestClaimException.Reason.PARTY_NOT_ELIGIBLE);
    assertReason(
        quest(null),
        eligibility(GUILD_ID, 1, true, 0),
        GuildQuestClaimException.Reason.PARTY_NOT_ELIGIBLE);
    assertReason(
        quest(null),
        eligibility(GUILD_ID, 6, true, 0),
        GuildQuestClaimException.Reason.PARTY_NOT_ELIGIBLE);
  }

  @Test
  void rejectsInsufficientRank() {
    assertReason(
        quest(null),
        eligibility(GUILD_ID, 2, false, 0),
        GuildQuestClaimException.Reason.PARTY_RANK_INSUFFICIENT);
  }

  @Test
  void rejectsExpiredDeadlineIncludingTheExactDeadlineInstant() {
    assertReason(
        quest(NOW),
        eligibility(GUILD_ID, 2, true, 0),
        GuildQuestClaimException.Reason.QUEST_EXPIRED);
  }

  @Test
  void rejectsTheFourthActiveAttempt() {
    assertReason(
        quest(null),
        eligibility(GUILD_ID, 2, true, 3),
        GuildQuestClaimException.Reason.PARTY_QUEST_LIMIT_REACHED);
  }

  private static void assertReason(
      GuildQuest quest,
      GuildQuestClaimEligibility eligibility,
      GuildQuestClaimException.Reason reason) {
    assertThatThrownBy(() -> quest.requireEligibleForClaim(eligibility, NOW))
        .isInstanceOfSatisfying(
            GuildQuestClaimException.class,
            exception -> assertThat(exception.reason()).isEqualTo(reason));
  }

  private static GuildQuestClaimEligibility eligibility(
      UUID partyGuildId, int rosterSize, boolean rankSufficient, int activeAttemptCount) {
    return new GuildQuestClaimEligibility(
        partyGuildId, rosterSize, rankSufficient, activeAttemptCount);
  }

  private static GuildQuest quest(Instant deadline) {
    return new GuildQuest(
        UUID.randomUUID(),
        GUILD_ID,
        "The Bell",
        "Silence it",
        Difficulty.EASY,
        80,
        NOW.minusSeconds(1),
        null,
        deadline,
        null);
  }
}
