package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record GuildQuestAttempt(
    UUID id,
    UUID questId,
    UUID partyId,
    String partyName,
    int promisedGold,
    Instant startedAt,
    Instant endedAt) {
  public GuildQuestAttempt {
    Objects.requireNonNull(id);
    Objects.requireNonNull(questId);
    Objects.requireNonNull(partyId);
    Objects.requireNonNull(startedAt);
    if (partyName == null || partyName.isBlank() || promisedGold < 0) {
      throw new IllegalArgumentException("Invalid guild quest attempt");
    }
    if (endedAt != null && endedAt.isBefore(startedAt)) {
      throw new IllegalArgumentException("Attempt cannot end before it starts");
    }
  }

  public GuildQuestAttempt end(Instant time) {
    if (endedAt != null) {
      throw new GuildQuestAttemptException(GuildQuestAttemptException.Reason.ATTEMPT_ENDED);
    }
    return new GuildQuestAttempt(
        id, questId, partyId, partyName, promisedGold, startedAt, Objects.requireNonNull(time));
  }

  public Status status() {
    return endedAt == null ? Status.ACTIVE : Status.RELEASED;
  }

  public enum Status {
    ACTIVE,
    RELEASED
  }
}
