package org.javaquestline.guildboard.quest.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GuildQuestAttemptTest {
  private static final UUID ATTEMPT_ID = UUID.fromString("8b40f553-a7e6-4bde-b254-1b767e25d941");
  private static final UUID QUEST_ID = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
  private static final UUID PARTY_ID = UUID.fromString("abf1a199-0be2-4bbc-a4ee-058789ccafcb");
  private static final Instant STARTED_AT = Instant.parse("2026-12-30T12:00:00Z");

  @Test
  void releasePreservesAttemptSnapshotAndSetsEndedTime() {
    var attempt =
        new GuildQuestAttempt(ATTEMPT_ID, QUEST_ID, PARTY_ID, "Silver party", 80, STARTED_AT, null);
    var endedAt = STARTED_AT.plusSeconds(60);

    var released = attempt.end(endedAt);

    assertThat(attempt.status()).isEqualTo(GuildQuestAttempt.Status.ACTIVE);
    assertThat(released.status()).isEqualTo(GuildQuestAttempt.Status.RELEASED);
    assertThat(released.id()).isEqualTo(ATTEMPT_ID);
    assertThat(released.questId()).isEqualTo(QUEST_ID);
    assertThat(released.partyId()).isEqualTo(PARTY_ID);
    assertThat(released.partyName()).isEqualTo("Silver party");
    assertThat(released.promisedGold()).isEqualTo(80);
    assertThat(released.startedAt()).isEqualTo(STARTED_AT);
    assertThat(released.endedAt()).isEqualTo(endedAt);
  }

  @Test
  void rejectsReleaseBeforeStartAndRepeatedRelease() {
    var attempt =
        new GuildQuestAttempt(ATTEMPT_ID, QUEST_ID, PARTY_ID, "Silver party", 80, STARTED_AT, null);

    assertThatThrownBy(() -> attempt.end(STARTED_AT.minusSeconds(1)))
        .isInstanceOf(IllegalArgumentException.class);

    var released = attempt.end(STARTED_AT.plusSeconds(1));
    assertThatThrownBy(() -> released.end(STARTED_AT.plusSeconds(2)))
        .isInstanceOf(GuildQuestAttemptException.class)
        .hasMessage("Quest attempt has already ended");
  }

  @Test
  void releaseRemainsValidAfterTheQuestDeadline() {
    var deadline = STARTED_AT.plusSeconds(10);
    var quest =
        new GuildQuest(
            QUEST_ID,
            UUID.fromString("9b40f553-a7e6-4bde-b254-1b767e25d941"),
            "The Bell",
            "Silence it",
            GuildQuest.Difficulty.EASY,
            80,
            STARTED_AT.minusSeconds(1),
            null,
            deadline,
            null);
    var attempt =
        new GuildQuestAttempt(ATTEMPT_ID, QUEST_ID, PARTY_ID, "Silver party", 80, STARTED_AT, null);

    var released = quest.claim(attempt).release(attempt.end(deadline.plusSeconds(1)));

    assertThat(released.status()).isEqualTo(GuildQuest.Status.OPEN);
    assertThat(released.claimDeadline()).isEqualTo(deadline);
  }
}
