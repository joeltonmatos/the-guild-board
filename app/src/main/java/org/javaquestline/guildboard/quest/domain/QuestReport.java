package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record QuestReport(
    UUID questId, UUID attemptId, Outcome outcome, String account, Instant recordedAt) {
  public enum Outcome {
    SUCCESS,
    PARTIAL_SUCCESS,
    FAILURE
  }

  public QuestReport {
    Objects.requireNonNull(questId);
    Objects.requireNonNull(attemptId);
    Objects.requireNonNull(outcome);
    Objects.requireNonNull(recordedAt);
    if (account == null || account.isBlank() || account.length() > 1000) {
      throw new IllegalArgumentException("Invalid report account");
    }
  }
}
