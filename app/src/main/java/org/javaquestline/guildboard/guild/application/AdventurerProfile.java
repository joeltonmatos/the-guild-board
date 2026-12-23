package org.javaquestline.guildboard.guild.application;

import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Adventurer;

public record AdventurerProfile(UUID id, UUID guildId, String name, String characterClass) {
  static AdventurerProfile from(Adventurer adventurer) {
    return new AdventurerProfile(
        adventurer.id(), adventurer.guildId(), adventurer.name(), adventurer.characterClass());
  }
}
