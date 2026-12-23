package org.javaquestline.guildboard.guild.adapter.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterAdventurerRequest(
    @NotBlank @Size(max = 80) String name,
    @NotBlank @Size(max = 32) String characterClass,
    @Size(max = 500) String description) {
  public RegisterAdventurerRequest {
    name = name == null ? null : name.strip();
    characterClass = characterClass == null ? null : characterClass.strip();
    description = description == null ? null : description.strip();
    if (description != null && description.isBlank()) description = null;
  }
}
