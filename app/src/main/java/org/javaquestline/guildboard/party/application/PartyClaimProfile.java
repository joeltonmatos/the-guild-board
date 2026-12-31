package org.javaquestline.guildboard.party.application;

import java.util.UUID;
import org.javaquestline.guildboard.party.domain.PartyRank;

public record PartyClaimProfile(
    UUID partyId, UUID guildId, String name, PartyRank rank, int rosterSize) {}
