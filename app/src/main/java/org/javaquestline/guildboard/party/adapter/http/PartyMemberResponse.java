package org.javaquestline.guildboard.party.adapter.http;

import java.util.UUID;
import org.javaquestline.guildboard.party.domain.PartyMember;

public record PartyMemberResponse(UUID adventurerId, String name, String characterClass) {
  static PartyMemberResponse from(PartyMember member) {
    return new PartyMemberResponse(member.adventurerId(), member.name(), member.characterClass());
  }
}
