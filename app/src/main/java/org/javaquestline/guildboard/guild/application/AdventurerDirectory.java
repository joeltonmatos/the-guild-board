package org.javaquestline.guildboard.guild.application;

import java.util.Optional;
import java.util.UUID;

public interface AdventurerDirectory {
  Optional<AdventurerProfile> findAdventurer(UUID id);
}
