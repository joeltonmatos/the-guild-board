package org.javaquestline.guildboard.party.adapter.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.party.application.PartyNotFound;
import org.javaquestline.guildboard.party.application.PartyStore;
import org.javaquestline.guildboard.party.domain.AdventurerAlreadyInParty;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyMember;
import org.javaquestline.guildboard.party.domain.PartyRank;

public class InMemoryPartyStore implements PartyStore {
  private final Map<UUID, Party> parties = new HashMap<>();
  private final Map<UUID, UUID> partyByAdventurer = new HashMap<>();

  @Override
  public synchronized Party create(Party party) {
    var founderId = party.members().getFirst().adventurerId();
    if (partyByAdventurer.containsKey(founderId)) {
      throw new AdventurerAlreadyInParty(founderId);
    }
    parties.put(party.id(), party);
    partyByAdventurer.put(founderId, party.id());
    return party;
  }

  @Override
  public synchronized Optional<Party> findById(UUID id) {
    return Optional.ofNullable(parties.get(id));
  }

  @Override
  public synchronized Optional<Party> addMember(UUID partyId, PartyMember member) {
    var party = parties.get(partyId);
    if (party == null) return Optional.empty();
    var updated = party.addMember(member);
    if (updated == party) return Optional.of(party);
    var existingPartyId = partyByAdventurer.get(member.adventurerId());
    if (existingPartyId != null && !existingPartyId.equals(partyId)) {
      throw new AdventurerAlreadyInParty(member.adventurerId());
    }
    parties.put(partyId, updated);
    partyByAdventurer.put(member.adventurerId(), partyId);
    return Optional.of(updated);
  }

  @Override
  public synchronized void removeMember(UUID partyId, UUID adventurerId) {
    var party = parties.get(partyId);
    if (party == null) throw new PartyNotFound(partyId);
    var updated = party.removeMember(adventurerId);
    parties.put(partyId, updated);
    partyByAdventurer.remove(adventurerId);
  }

  @Override
  public synchronized Optional<Party> updateRank(UUID partyId, PartyRank rank) {
    var party = parties.get(partyId);
    if (party == null) return Optional.empty();
    var updated = party.withRank(rank);
    parties.put(partyId, updated);
    return Optional.of(updated);
  }
}
