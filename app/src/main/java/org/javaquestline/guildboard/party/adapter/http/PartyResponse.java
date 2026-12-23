package org.javaquestline.guildboard.party.adapter.http;

import java.util.List;
import java.util.UUID;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyRank;

public record PartyResponse(
    UUID id, UUID guildId, String name, PartyRank rank, List<PartyMemberResponse> members) {
  static PartyResponse from(Party party) {
    return new PartyResponse(
        party.id(),
        party.guildId(),
        party.name(),
        party.rank(),
        party.members().stream().map(PartyMemberResponse::from).toList());
  }
}
