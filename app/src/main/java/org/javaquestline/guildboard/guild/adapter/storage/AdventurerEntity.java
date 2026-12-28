package org.javaquestline.guildboard.guild.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Adventurer;

@Entity
@Table(name = "adventurers")
class AdventurerEntity {
  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "guild_id", nullable = false)
  private UUID guildId;

  @Column(name = "name", nullable = false, length = 80)
  private String name;

  @Column(name = "character_class", nullable = false, length = 20)
  private String characterClass;

  @Column(name = "description", length = 500)
  private String description;

  protected AdventurerEntity() {}

  static AdventurerEntity from(Adventurer adventurer) {
    var entity = new AdventurerEntity();
    entity.id = adventurer.id();
    entity.guildId = adventurer.guildId();
    entity.name = adventurer.name();
    entity.characterClass = adventurer.characterClass();
    entity.description = adventurer.description();
    return entity;
  }

  Adventurer toDomain() {
    return new Adventurer(id, guildId, name, characterClass, description);
  }
}
