package org.javaquestline.guildboard.guild.adapter.http;

import java.util.UUID;
import org.javaquestline.guildboard.guild.domain.Guild;

public record GuildResponse(UUID id, String name, UUID locationId) {
  static GuildResponse from(Guild guild) {
    return new GuildResponse(guild.id(), guild.name(), guild.locationId());
  }
}
