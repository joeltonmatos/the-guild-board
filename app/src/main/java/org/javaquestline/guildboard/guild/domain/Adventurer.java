package org.javaquestline.guildboard.guild.domain;

import java.util.UUID;

public record Adventurer(
    UUID id, UUID guildId, String name, String characterClass, String description) {}
