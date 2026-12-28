package org.javaquestline.guildboard.party.adapter.http;

import jakarta.validation.constraints.NotBlank;

public record AddPartyMemberRequest(@NotBlank String adventurerId) {
  public AddPartyMemberRequest {
    adventurerId = adventurerId == null ? null : adventurerId.strip();
  }
}
