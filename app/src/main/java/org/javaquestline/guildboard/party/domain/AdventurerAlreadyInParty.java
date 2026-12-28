package org.javaquestline.guildboard.party.domain;

import java.util.UUID;

public final class AdventurerAlreadyInParty extends RuntimeException {
  public AdventurerAlreadyInParty(UUID adventurerId) {
    super("Adventurer is already assigned to a party: " + adventurerId);
  }
}
