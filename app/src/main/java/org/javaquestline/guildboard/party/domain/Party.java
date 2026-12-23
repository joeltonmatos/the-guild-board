package org.javaquestline.guildboard.party.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record Party(UUID id, UUID guildId, String name, PartyRank rank, List<PartyMember> members) {
  public static final int MAX_MEMBERS = 5;

  public Party {
    members = List.copyOf(members);
    if (members.isEmpty() || members.size() > MAX_MEMBERS) {
      throw new IllegalArgumentException("Party must have between one and five members");
    }
  }

  public Party addMember(PartyMember member) {
    if (members.stream()
        .anyMatch(existing -> existing.adventurerId().equals(member.adventurerId()))) {
      return this;
    }
    if (!guildId.equals(member.guildId())) {
      throw new AdventurerNotInPartyGuild(member.adventurerId());
    }
    if (members.size() == MAX_MEMBERS) {
      throw new PartyRosterFull();
    }
    var updated = new ArrayList<>(members);
    updated.add(member);
    return new Party(id, guildId, name, rank, updated);
  }

  public Party withRank(PartyRank updatedRank) {
    return new Party(id, guildId, name, updatedRank, members);
  }

  public Party removeMember(UUID adventurerId) {
    if (members.stream().noneMatch(member -> member.adventurerId().equals(adventurerId))) {
      throw new PartyMemberNotFound(adventurerId);
    }
    if (members.size() == 1) {
      throw new PartyRequiresMember();
    }
    return new Party(
        id,
        guildId,
        name,
        rank,
        members.stream().filter(member -> !member.adventurerId().equals(adventurerId)).toList());
  }
}
