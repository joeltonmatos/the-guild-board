package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

public record GuildQuest(
    UUID id,
    UUID issuerGuildId,
    String title,
    String description,
    Difficulty difficulty,
    int rewardGold,
    Instant createdAt,
    String region,
    Instant claimDeadline,
    String prize,
    GuildQuestAttempt activeAttempt) {
  public GuildQuest(
      UUID id,
      UUID issuerGuildId,
      String title,
      String description,
      Difficulty difficulty,
      int rewardGold,
      Instant createdAt,
      String region,
      Instant claimDeadline,
      String prize) {
    this(
        id,
        issuerGuildId,
        title,
        description,
        difficulty,
        rewardGold,
        createdAt,
        region,
        claimDeadline,
        prize,
        null);
  }

  public enum Difficulty {
    EASY,
    MODERATE,
    HARD
  }

  public enum Status {
    OPEN,
    CLAIMED
  }

  public GuildQuest {
    Objects.requireNonNull(id);
    Objects.requireNonNull(issuerGuildId);
    Objects.requireNonNull(difficulty);
    Objects.requireNonNull(title);
    Objects.requireNonNull(description);
    Objects.requireNonNull(createdAt);
    if (rewardGold < 0) {
      throw new IllegalArgumentException("Reward Gold must be non-negative");
    }
    if (title.isBlank()) {
      throw new IllegalArgumentException("Title cannot be blank");
    }
    if (description.isBlank()) {
      throw new IllegalArgumentException("Description cannot be blank");
    }
    claimDeadline = claimDeadline == null ? null : claimDeadline.truncatedTo(ChronoUnit.MICROS);
    if (activeAttempt != null
        && (!activeAttempt.questId().equals(id) || activeAttempt.endedAt() != null)) {
      throw new IllegalArgumentException(
          "Active attempt must belong to this quest and remain active");
    }
  }

  public void requireFutureDeadline(Instant now) {
    if (claimDeadline != null && !now.isBefore(claimDeadline)) {
      throw new QuestAvailabilityException(QuestAvailabilityException.Reason.INVALID_DEADLINE);
    }
  }

  public void requireEligibleForClaim(GuildQuestClaimEligibility eligibility, Instant now) {
    if (activeAttempt != null) {
      throw new GuildQuestClaimException(GuildQuestClaimException.Reason.QUEST_ALREADY_CLAIMED);
    }
    if (claimDeadline != null && !now.isBefore(claimDeadline)) {
      throw new GuildQuestClaimException(GuildQuestClaimException.Reason.QUEST_EXPIRED);
    }
    if (!issuerGuildId.equals(eligibility.partyGuildId())
        || eligibility.rosterSize() < 2
        || eligibility.rosterSize() > 5) {
      throw new GuildQuestClaimException(GuildQuestClaimException.Reason.PARTY_NOT_ELIGIBLE);
    }
    if (!eligibility.rankSufficient()) {
      throw new GuildQuestClaimException(GuildQuestClaimException.Reason.PARTY_RANK_INSUFFICIENT);
    }
    if (eligibility.activeAttemptCount() >= 3) {
      throw new GuildQuestClaimException(GuildQuestClaimException.Reason.PARTY_QUEST_LIMIT_REACHED);
    }
  }

  public GuildQuest claim(GuildQuestAttempt attempt) {
    if (activeAttempt != null) {
      throw new GuildQuestClaimException(GuildQuestClaimException.Reason.QUEST_ALREADY_CLAIMED);
    }
    if (!id.equals(attempt.questId()) || attempt.promisedGold() != rewardGold) {
      throw new IllegalArgumentException("Attempt snapshot does not match this quest");
    }
    return new GuildQuest(
        id,
        issuerGuildId,
        title,
        description,
        difficulty,
        rewardGold,
        createdAt,
        region,
        claimDeadline,
        prize,
        attempt);
  }

  public GuildQuest release(GuildQuestAttempt endedAttempt) {
    if (activeAttempt == null || !activeAttempt.id().equals(endedAttempt.id())) {
      throw new GuildQuestAttemptException(GuildQuestAttemptException.Reason.ATTEMPT_NOT_FOUND);
    }
    if (endedAttempt.endedAt() == null) {
      throw new IllegalArgumentException("Released attempt must have an end time");
    }
    return new GuildQuest(
        id,
        issuerGuildId,
        title,
        description,
        difficulty,
        rewardGold,
        createdAt,
        region,
        claimDeadline,
        prize);
  }

  public Status status() {
    return activeAttempt == null ? Status.OPEN : Status.CLAIMED;
  }
}
