package org.javaquestline.guildboard.guild.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Adventurer;
import org.javaquestline.guildboard.guild.domain.Guild;

public final class GuildService implements AdventurerDirectory {
  private final GuildStore store;
  private final AdventurerClassCatalog classes;

  public GuildService(GuildStore store, AdventurerClassCatalog classes) {
    this.store = store;
    this.classes = classes;
  }

  public Guild readConfiguredGuild() {
    return store
        .findById(Guild.CONFIGURED_ID)
        .orElseThrow(() -> new IllegalStateException("Configured guild is missing"));
  }

  public List<AdventurerClass> listClasses() {
    return classes.all();
  }

  public Adventurer registerAdventurer(String name, String classCode, String description) {
    if (!classes.containsCode(classCode)) {
      throw new InvalidAdventurerClass(classCode);
    }
    return store.saveAdventurer(
        new Adventurer(UUID.randomUUID(), Guild.CONFIGURED_ID, name, classCode, description));
  }

  public Adventurer readAdventurer(UUID id) {
    return store.findAdventurerById(id).orElseThrow(() -> new AdventurerNotFound(id));
  }

  @Override
  public Optional<AdventurerProfile> findAdventurer(UUID id) {
    return store.findAdventurerById(id).map(AdventurerProfile::from);
  }
}
