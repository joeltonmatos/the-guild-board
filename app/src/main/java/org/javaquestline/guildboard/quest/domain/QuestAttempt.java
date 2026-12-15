package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record QuestAttempt(
    UUID id, UUID questId, String partyName, Instant startedAt, Instant endedAt) {
  public QuestAttempt {
    Objects.requireNonNull(id);
    Objects.requireNonNull(questId);
    if (partyName == null
        || partyName.isBlank()
        || (startedAt != null && endedAt != null && endedAt.isBefore(startedAt))) {
      throw new IllegalArgumentException("Invalid attempt state");
    }
  }

  public QuestAttempt end(Instant time) {
    if (endedAt != null)
      throw new QuestHistoryException(QuestHistoryException.Reason.ATTEMPT_ENDED);
    return new QuestAttempt(id, questId, partyName, startedAt, Objects.requireNonNull(time));
  }

  public QuestReport report(QuestReport.Outcome outcome, String account, Instant time) {
    if (endedAt == null)
      throw new QuestHistoryException(QuestHistoryException.Reason.ATTEMPT_ACTIVE);
    return new QuestReport(questId, id, outcome, account, time);
  }
}
