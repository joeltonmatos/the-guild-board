package org.javaquestline.guildboard.guild.adapter.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Adventurer;

public record AdventurerResponse(
    UUID id,
    UUID guildId,
    String name,
    String characterClass,
    @JsonInclude(JsonInclude.Include.NON_NULL) String description) {
  static AdventurerResponse from(Adventurer adventurer) {
    return new AdventurerResponse(
        adventurer.id(),
        adventurer.guildId(),
        adventurer.name(),
        adventurer.characterClass(),
        adventurer.description());
  }
}
