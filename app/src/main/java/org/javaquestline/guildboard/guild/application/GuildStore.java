package org.javaquestline.guildboard.guild.application;

import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Adventurer;
import org.javaquestline.guildboard.guild.domain.Guild;

public interface GuildStore {
  Optional<Guild> findById(UUID id);

  Adventurer saveAdventurer(Adventurer adventurer);

  Optional<Adventurer> findAdventurerById(UUID id);
}
