package org.javaquestline.guildboard.party.domain;

import java.util.UUID;

public final class AdventurerNotInPartyGuild extends RuntimeException {
  public AdventurerNotInPartyGuild(UUID adventurerId) {
    super("Adventurer is not registered in the party's guild: " + adventurerId);
  }
}
