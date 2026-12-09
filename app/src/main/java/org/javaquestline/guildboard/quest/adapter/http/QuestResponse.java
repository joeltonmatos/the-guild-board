package org.javaquestline.guildboard.quest.adapter.http;

import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.Quest;

public record QuestResponse(
    UUID id, String title, String description, Instant createdAt, String status, String claimedBy) {
  static QuestResponse from(Quest quest) {
    return new QuestResponse(
        quest.id(),
        quest.title(),
        quest.description(),
        quest.createdAt(),
        quest.status().name(),
        quest.claimedBy());
  }
}
