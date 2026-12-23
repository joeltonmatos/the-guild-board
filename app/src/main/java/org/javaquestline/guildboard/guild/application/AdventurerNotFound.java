package org.javaquestline.guildboard.guild.application;

import java.util.UUID;

public final class AdventurerNotFound extends RuntimeException {
  public AdventurerNotFound(UUID id) {
    super("Adventurer not found: " + id);
  }
}
