package org.javaquestline.guildboard.guild.adapter.http;

import org.javaquestline.guildboard.guild.application.AdventurerClass;

public record AdventurerClassResponse(String code, String name, String specialty) {
  static AdventurerClassResponse from(AdventurerClass adventurerClass) {
    return new AdventurerClassResponse(
        adventurerClass.code(), adventurerClass.name(), adventurerClass.specialty());
  }
}
