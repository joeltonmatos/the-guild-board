package org.javaquestline.guildboard.guild.application;

public final class InvalidAdventurerClass extends RuntimeException {
  public InvalidAdventurerClass(String classCode) {
    super("Unsupported adventurer class: " + classCode);
  }
}
