package org.javaquestline.guildboard.party.adapter.http;

import jakarta.validation.constraints.NotNull;
import org.javaquestline.guildboard.party.domain.PartyRank;

public record SetPartyRankRequest(@NotNull PartyRank rank) {}
