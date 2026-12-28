package org.javaquestline.guildboard.party.domain;

import java.util.UUID;

public final class PartyMemberNotFound extends RuntimeException {
  public PartyMemberNotFound(UUID adventurerId) {
    super("Party member not found: " + adventurerId);
  }
}
