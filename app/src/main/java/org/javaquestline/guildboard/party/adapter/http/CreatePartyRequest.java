package org.javaquestline.guildboard.party.adapter.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePartyRequest(
    @NotBlank @Size(max = 80) String name, @NotBlank String founderAdventurerId) {
  public CreatePartyRequest {
    name = name == null ? null : name.strip();
    founderAdventurerId = founderAdventurerId == null ? null : founderAdventurerId.strip();
  }
}
