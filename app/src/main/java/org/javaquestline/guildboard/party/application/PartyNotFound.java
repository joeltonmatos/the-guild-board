package org.javaquestline.guildboard.party.application;

import java.util.UUID;

public final class PartyNotFound extends RuntimeException {
  public PartyNotFound(UUID id) {
    super("Party not found: " + id);
  }
}
