package org.javaquestline.guildboard.party.domain;

public final class PartyRequiresMember extends RuntimeException {
  public PartyRequiresMember() {
    super("A party must have at least one member");
  }
}
