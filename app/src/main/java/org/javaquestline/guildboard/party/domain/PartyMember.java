package org.javaquestline.guildboard.party.domain;

import java.util.UUID;

public record PartyMember(UUID adventurerId, UUID guildId, String name, String characterClass) {}
