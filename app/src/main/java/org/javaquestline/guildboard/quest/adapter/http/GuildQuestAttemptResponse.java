package org.javaquestline.guildboard.quest.adapter.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;

@JsonInclude(JsonInclude.Include.NON_NULL)
record GuildQuestAttemptResponse(
    UUID id,
    UUID questId,
    UUID partyId,
    String partyName,
    int promisedGold,
    Instant startedAt,
    String status,
    Instant endedAt) {
  static GuildQuestAttemptResponse from(GuildQuestAttempt attempt) {
    return new GuildQuestAttemptResponse(
        attempt.id(),
        attempt.questId(),
        attempt.partyId(),
        attempt.partyName(),
        attempt.promisedGold(),
        attempt.startedAt(),
        attempt.status().name(),
        attempt.endedAt());
  }
}
