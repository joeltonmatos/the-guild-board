package org.javaquestline.guildboard.party.domain;

import java.util.UUID;

public final class PartyRosterLocked extends RuntimeException {
  public PartyRosterLocked(UUID partyId) {
    super("Party roster is locked while a guild quest attempt is active: " + partyId);
  }
}
