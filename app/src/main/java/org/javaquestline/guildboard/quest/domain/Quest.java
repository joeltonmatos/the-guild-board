package org.javaquestline.guildboard.quest.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Quest(
    UUID id, String title, String description, Instant createdAt, Status status, String claimedBy) {

  public enum Status {
    OPEN,
    CLAIMED
  }

  public Quest {
    Objects.requireNonNull(id);
    Objects.requireNonNull(title);
    Objects.requireNonNull(description);
    Objects.requireNonNull(createdAt);
    Objects.requireNonNull(status);
    if ((status == Status.OPEN && claimedBy != null)
        || (status == Status.CLAIMED && (claimedBy == null || claimedBy.isBlank()))) {
      throw new IllegalArgumentException("Claiming party must match quest status");
    }
  }

  public static Quest post(UUID id, String title, String description, Instant createdAt) {
    return new Quest(id, title, description, createdAt, Status.OPEN, null);
  }

  public Quest claim(String partyName) {
    if (status == Status.CLAIMED) {
      throw new QuestAlreadyClaimed();
    }
    return new Quest(id, title, description, createdAt, Status.CLAIMED, partyName);
  }
}
