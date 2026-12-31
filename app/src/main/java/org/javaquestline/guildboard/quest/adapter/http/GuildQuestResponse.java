package org.javaquestline.guildboard.quest.adapter.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.GuildQuest;

@JsonInclude(JsonInclude.Include.NON_NULL)
record GuildQuestResponse(
    UUID id,
    UUID issuerGuildId,
    String title,
    String description,
    GuildQuest.Difficulty difficulty,
    int rewardGold,
    Instant createdAt,
    String status,
    String region,
    Instant claimDeadline,
    String prize,
    UUID activeAttemptId,
    UUID claimedByPartyId,
    String claimedByPartyName) {
  static GuildQuestResponse from(GuildQuest quest) {
    return new GuildQuestResponse(
        quest.id(),
        quest.issuerGuildId(),
        quest.title(),
        quest.description(),
        quest.difficulty(),
        quest.rewardGold(),
        quest.createdAt(),
        quest.status().name(),
        quest.region(),
        quest.claimDeadline(),
        quest.prize(),
        quest.activeAttempt() == null ? null : quest.activeAttempt().id(),
        quest.activeAttempt() == null ? null : quest.activeAttempt().partyId(),
        quest.activeAttempt() == null ? null : quest.activeAttempt().partyName());
  }
}
