package org.javaquestline.guildboard.quest.domain;

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuestTest {
  private final Quest open =
      Quest.post(
          UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941"),
          "The Bell",
          "Silence the bell",
          Instant.parse("2026-12-08T16:00:00Z"));

  private final UUID attemptId = UUID.randomUUID();

  @Test
  void claimCreatesAnAttemptAndPreservesThePosting() {
    var claimed = open.claim(attemptId, "The Lantern Company", open.createdAt());
    assertThat(open.status()).isEqualTo(Quest.Status.OPEN);
    assertThat(open.claimedBy()).isNull();
    assertThat(claimed.status()).isEqualTo(Quest.Status.CLAIMED);
    assertThat(claimed.activeAttempt())
        .isEqualTo(
            new QuestAttempt(attemptId, open.id(), "The Lantern Company", open.createdAt(), null));
    assertThat(claimed.withAttempt(null)).isEqualTo(open);
  }

  @Test
  void repeatsIncludingTheSamePartyCannotReplaceAClaim() {
    var claimed = open.claim(attemptId, "The Lantern Company", open.createdAt());
    for (String party : new String[] {"The Lantern Company", "The Stonebridge Circle"}) {
      assertThatThrownBy(() -> claimed.claim(UUID.randomUUID(), party, open.createdAt()))
          .isInstanceOf(QuestAlreadyClaimed.class);
    }
  }

  @Test
  void aReportDescribesAnEndedAttemptAndTheAttemptCannotEndTwice() {
    var active = open.claim(attemptId, "Lantern Company", open.createdAt()).activeAttempt();
    var later = open.createdAt().plusSeconds(1);
    assertThatThrownBy(() -> active.report(QuestReport.Outcome.SUCCESS, "Silenced the bell", later))
        .isInstanceOfSatisfying(
            QuestHistoryException.class,
            e -> assertThat(e.reason()).isEqualTo(QuestHistoryException.Reason.ATTEMPT_ACTIVE));
    var ended = active.end(later);
    assertThat(ended.endedAt()).isEqualTo(later);
    assertThat(ended.report(QuestReport.Outcome.SUCCESS, "Silenced the bell", later).attemptId())
        .isEqualTo(attemptId);
    assertThatThrownBy(() -> ended.end(later))
        .isInstanceOfSatisfying(
            QuestHistoryException.class,
            e -> assertThat(e.reason()).isEqualTo(QuestHistoryException.Reason.ATTEMPT_ENDED));
  }
}
