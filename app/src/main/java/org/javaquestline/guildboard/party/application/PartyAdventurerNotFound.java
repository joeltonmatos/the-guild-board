package org.javaquestline.guildboard.party.application;

import java.util.UUID;

public final class PartyAdventurerNotFound extends RuntimeException {
  public PartyAdventurerNotFound(UUID id) {
    super("Adventurer not found: " + id);
  }
}
