package org.javaquestline.guildboard.quest.application;

import static org.assertj.core.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.javaquestline.guildboard.quest.adapter.storage.InMemoryQuestStore;
import org.junit.jupiter.api.Test;

class QuestServiceTest {
  @Test
  void postingUsesTheServerClockAndIdSource() {
    var id = UUID.fromString("7b40f553-a7e6-4bde-b254-1b767e25d941");
    var now = Instant.parse("2026-12-08T16:00:00Z");
    var service =
        new QuestService(new InMemoryQuestStore(), Clock.fixed(now, ZoneOffset.UTC), () -> id);
    var quest = service.post("The Bell", "Silence the bell");
    assertThat(quest.id()).isEqualTo(id);
    assertThat(quest.createdAt()).isEqualTo(now);
    assertThat(service.read(id)).isEqualTo(quest);
    assertThat(service.browseOpen()).containsExactly(quest);
  }
}
