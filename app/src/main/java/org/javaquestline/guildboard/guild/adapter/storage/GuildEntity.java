package org.javaquestline.guildboard.guild.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Guild;

@Entity
@Table(name = "guilds")
class GuildEntity {
  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "name", nullable = false, length = 80)
  private String name;

  @Column(name = "location_id", nullable = false)
  private UUID locationId;

  protected GuildEntity() {}

  Guild toDomain() {
    return new Guild(id, name, locationId);
  }
}
