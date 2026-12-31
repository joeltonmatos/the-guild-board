package org.javaquestline.guildboard.party.application;

import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.guild.application.AdventurerDirectory;
import org.javaquestline.guildboard.guild.application.AdventurerProfile;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyRank;

public final class PartyService {
  private final PartyStore store;
  private final AdventurerDirectory adventurers;

  public PartyService(PartyStore store, AdventurerDirectory adventurers) {
    this.store = store;
    this.adventurers = adventurers;
  }

  public Party create(String name, UUID founderAdventurerId) {
    var founder = requireAdventurer(founderAdventurerId);
    var party =
        new Party(
            UUID.randomUUID(),
            founder.guildId(),
            name,
            PartyRank.BRONZE,
            List.of(toPartyMember(founder)));
    return store.create(party);
  }

  public Party addMember(UUID partyId, UUID adventurerId) {
    var member = toPartyMember(requireAdventurer(adventurerId));
    return store.addMember(partyId, member).orElseThrow(() -> new PartyNotFound(partyId));
  }

  public Party read(UUID partyId) {
    return store.findById(partyId).orElseThrow(() -> new PartyNotFound(partyId));
  }

  public PartyClaimProfile claimProfile(UUID partyId) {
    var party = read(partyId);
    return new PartyClaimProfile(
        party.id(), party.guildId(), party.name(), party.rank(), party.members().size());
  }

  public PartyClaimProfile lockForQuestClaim(UUID partyId) {
    return store.lockForQuestClaim(partyId);
  }

  public int activeQuestAttemptCount(UUID partyId) {
    return store.activeQuestAttemptCount(partyId);
  }

  public void reserveQuestAttempt(UUID partyId, UUID attemptId) {
    store.reserveQuestAttempt(partyId, attemptId);
  }

  public void releaseQuestAttempt(UUID partyId, UUID attemptId) {
    store.releaseQuestAttempt(partyId, attemptId);
  }

  public Party setRank(UUID partyId, PartyRank rank) {
    return store.updateRank(partyId, rank).orElseThrow(() -> new PartyNotFound(partyId));
  }

  public void removeMember(UUID partyId, UUID adventurerId) {
    store.removeMember(partyId, adventurerId);
  }

  private AdventurerProfile requireAdventurer(UUID id) {
    return adventurers.findAdventurer(id).orElseThrow(() -> new PartyAdventurerNotFound(id));
  }

  private PartyMember toPartyMember(AdventurerProfile adventurer) {
    return new PartyMember(
        adventurer.id(), adventurer.guildId(), adventurer.name(), adventurer.characterClass());
  }
}
