package org.javaquestline.guildboard.party.domain;

public final class PartyRosterFull extends RuntimeException {
  public PartyRosterFull() {
    super("Party roster is full");
  }
}
