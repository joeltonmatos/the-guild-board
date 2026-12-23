package org.javaquestline.guildboard.guild.adapter.http;

final class InvalidAdventurerRequest extends RuntimeException {
  InvalidAdventurerRequest(String message) {
    super(message);
  }
}
