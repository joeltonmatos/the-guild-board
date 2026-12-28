package org.javaquestline.guildboard.guild.adapter.storage;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.javaquestline.guildboard.guild.application.GuildStore;
import org.javaquestline.guildboard.guild.domain.Adventurer;
import org.javaquestline.guildboard.guild.domain.Guild;

public class InMemoryGuildStore implements GuildStore {
  private final ConcurrentMap<UUID, Adventurer> adventurers = new ConcurrentHashMap<>();

  @Override
  public Optional<Guild> findById(UUID id) {
    return Guild.CONFIGURED_ID.equals(id)
        ? Optional.of(
            new Guild(Guild.CONFIGURED_ID, Guild.CONFIGURED_NAME, Guild.CONFIGURED_HOME_ID))
        : Optional.empty();
  }

  @Override
  public Adventurer saveAdventurer(Adventurer adventurer) {
    adventurers.put(adventurer.id(), adventurer);
    return adventurer;
  }

  @Override
  public Optional<Adventurer> findAdventurerById(UUID id) {
    return Optional.ofNullable(adventurers.get(id));
  }
}
