package org.javaquestline.guildboard.quest.adapter.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.Quest;

public record QuestResponse(
    UUID id,
    String title,
    String description,
    Instant createdAt,
    String status,
    String claimedBy,
    @JsonInclude(JsonInclude.Include.NON_NULL) UUID activeAttemptId,
    @JsonInclude(JsonInclude.Include.NON_NULL) String region,
    @JsonInclude(JsonInclude.Include.NON_NULL) Quest.Difficulty difficulty,
    @JsonInclude(JsonInclude.Include.NON_NULL) Instant claimDeadline,
    @JsonInclude(JsonInclude.Include.NON_NULL) String prize) {
  static QuestResponse from(Quest quest) {
    return new QuestResponse(
        quest.id(),
        quest.title(),
        quest.description(),
        quest.createdAt(),
        quest.status().name(),
        quest.claimedBy(),
        quest.activeAttempt() == null ? null : quest.activeAttempt().id(),
        quest.region(),
        quest.difficulty(),
        quest.claimDeadline(),
        quest.prize());
  }
}
