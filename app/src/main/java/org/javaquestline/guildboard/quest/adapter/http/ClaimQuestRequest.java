package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimQuestRequest(@NotBlank @Size(max = 80) String partyName) {
  public ClaimQuestRequest {
    partyName = partyName == null ? null : partyName.strip();
  }
}
