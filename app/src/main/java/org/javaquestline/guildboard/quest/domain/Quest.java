package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

public record Quest(
    UUID id,
    String title,
    String description,
    Instant createdAt,
    String region,
    Difficulty difficulty,
    QuestAttempt activeAttempt,
    Instant claimDeadline,
    String prize) {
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
    claimDeadline = claimDeadline == null ? null : claimDeadline.truncatedTo(ChronoUnit.MICROS);
    if (activeAttempt != null
        && (!id.equals(activeAttempt.questId()) || activeAttempt.endedAt() != null)) {
      throw new IllegalArgumentException("Quest must reference its own active attempt");
    }
  }

  public static Quest post(UUID id, String title, String description, Instant createdAt) {
    return new Quest(id, title, description, createdAt, null, null, null, null, null);
  }

  public Status status() {
    return activeAttempt == null ? Status.OPEN : Status.CLAIMED;
  }

  public String claimedBy() {
    return activeAttempt == null ? null : activeAttempt.partyName();
  }

  public Quest claim(UUID attemptId, String partyName, Instant startedAt) {
    if (activeAttempt != null) throw new QuestAlreadyClaimed();
    if (expiredAt(startedAt))
      throw new QuestAvailabilityException(QuestAvailabilityException.Reason.EXPIRED);
    return withAttempt(
        new QuestAttempt(attemptId, id, partyName, Objects.requireNonNull(startedAt), null));
  }

  public boolean availableAt(Instant now) {
    return activeAttempt == null && !expiredAt(now);
  }

  private boolean expiredAt(Instant now) {
    return claimDeadline != null && !now.isBefore(claimDeadline);
  }

  public void requireFutureDeadline(Instant now) {
    if (expiredAt(now))
      throw new QuestAvailabilityException(QuestAvailabilityException.Reason.INVALID_DEADLINE);
  }

  public static void requirePartyCapacity(long activeClaims) {
    if (activeClaims >= 3)
      throw new QuestAvailabilityException(QuestAvailabilityException.Reason.PARTY_LIMIT);
  }

  public Quest withAttempt(QuestAttempt attempt) {
    return new Quest(
        id, title, description, createdAt, region, difficulty, attempt, claimDeadline, prize);
  }
}
