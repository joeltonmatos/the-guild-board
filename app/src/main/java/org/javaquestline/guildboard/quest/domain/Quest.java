package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Quest(
    UUID id,
    String title,
    String description,
    Instant createdAt,
    String region,
    Difficulty difficulty,
    QuestAttempt activeAttempt) {
  public enum Status {
    OPEN,
    CLAIMED
  }

  public enum Difficulty {
    EASY,
    MODERATE,
    HARD
  }

  public Quest {
    Objects.requireNonNull(id);
    Objects.requireNonNull(title);
    Objects.requireNonNull(description);
    Objects.requireNonNull(createdAt);
    if (activeAttempt != null
        && (!id.equals(activeAttempt.questId()) || activeAttempt.endedAt() != null)) {
      throw new IllegalArgumentException("Quest must reference its own active attempt");
    }
  }

  public static Quest post(UUID id, String title, String description, Instant createdAt) {
    return new Quest(id, title, description, createdAt, null, null, null);
  }

  public Status status() {
    return activeAttempt == null ? Status.OPEN : Status.CLAIMED;
  }

  public String claimedBy() {
    return activeAttempt == null ? null : activeAttempt.partyName();
  }

  public Quest claim(UUID attemptId, String partyName, Instant startedAt) {
    if (activeAttempt != null) throw new QuestAlreadyClaimed();
    return withAttempt(
        new QuestAttempt(attemptId, id, partyName, Objects.requireNonNull(startedAt), null));
  }

  public Quest withAttempt(QuestAttempt attempt) {
    return new Quest(id, title, description, createdAt, region, difficulty, attempt);
  }
}
