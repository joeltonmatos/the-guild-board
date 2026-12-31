package org.javaquestline.guildboard.quest.adapter.http;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ClaimGuildQuestRequest(@NotNull UUID partyId) {}
