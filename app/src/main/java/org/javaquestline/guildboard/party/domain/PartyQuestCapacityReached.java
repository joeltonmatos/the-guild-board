package org.javaquestline.guildboard.party.domain;

public final class PartyQuestCapacityReached extends RuntimeException {
  public PartyQuestCapacityReached() {
    super("Party already has three active quest attempts");
  }
}
