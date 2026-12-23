package org.javaquestline.guildboard.guild.adapter.storage;

import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.guild.application.GuildStore;
import org.javaquestline.guildboard.guild.domain.Adventurer;
import org.javaquestline.guildboard.guild.domain.Guild;
import org.springframework.transaction.annotation.Transactional;

public class JpaGuildStore implements GuildStore {
  private final EntityManager entities;

  public JpaGuildStore(EntityManager entities) {
    this.entities = entities;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Guild> findById(UUID id) {
    return Optional.ofNullable(entities.find(GuildEntity.class, id)).map(GuildEntity::toDomain);
  }

  @Override
  @Transactional
  public Adventurer saveAdventurer(Adventurer adventurer) {
    var entity = AdventurerEntity.from(adventurer);
    entities.persist(entity);
    return entity.toDomain();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Adventurer> findAdventurerById(UUID id) {
    return Optional.ofNullable(entities.find(AdventurerEntity.class, id))
        .map(AdventurerEntity::toDomain);
  }
}
