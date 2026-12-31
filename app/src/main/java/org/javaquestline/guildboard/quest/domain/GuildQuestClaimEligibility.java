package org.javaquestline.guildboard.quest.domain;

import java.util.Objects;
import java.util.UUID;

public record GuildQuestClaimEligibility(
    UUID partyGuildId, int rosterSize, boolean rankSufficient, int activeAttemptCount) {
  public GuildQuestClaimEligibility {
    Objects.requireNonNull(partyGuildId);
    if (rosterSize < 0 || activeAttemptCount < 0) {
      throw new IllegalArgumentException("Roster size and active attempt count cannot be negative");
    }
  }
}
