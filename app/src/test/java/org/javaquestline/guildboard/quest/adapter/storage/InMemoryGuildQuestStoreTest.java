package org.javaquestline.guildboard.quest.adapter.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.GuildQuestFilter;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.junit.jupiter.api.Test;

class InMemoryGuildQuestStoreTest {
  private static final UUID GUILD_ID = UUID.fromString("9b40f553-a7e6-4bde-b254-1b767e25d941");

  @Test
  void storesAndFindsGuildQuestById() {
    var store = new InMemoryGuildQuestStore();
    var quest = guildQuest(1);

    store.add(quest);

    assertThat(store.findById(quest.id())).contains(quest);
  }

  @Test
  void returnsEmptyWhenGuildQuestDoesNotExist() {
    var store = new InMemoryGuildQuestStore();

    assertThat(store.findById(new UUID(0, 1))).isEmpty();
  }

  @Test
  void listsUnexpiredGuildQuestsInInsertionOrderAndAppliesFilters() {
    var store = new InMemoryGuildQuestStore();
    assertThat(store.findAvailable(GuildQuestFilter.ALL, Instant.EPOCH)).isEmpty();
    var first = guildQuest(1, GuildQuest.Difficulty.EASY, "Northreach", null);
    var second = guildQuest(2, GuildQuest.Difficulty.HARD, "NORTHREACH", null);
    var expired = guildQuest(3, GuildQuest.Difficulty.EASY, "Northreach", Instant.EPOCH);
    store.add(first);
    store.add(second);
    store.add(expired);

    assertThat(
            store.findAvailable(
                new GuildQuestFilter("northreach", null), Instant.EPOCH.plusSeconds(1)))
        .containsExactly(first, second);
    assertThat(
            store.findAvailable(
                new GuildQuestFilter("northreach", GuildQuest.Difficulty.HARD),
                Instant.EPOCH.plusSeconds(1)))
        .containsExactly(second);
  }

  private GuildQuest guildQuest(long id) {
    return guildQuest(id, GuildQuest.Difficulty.EASY, null, null);
  }

  private GuildQuest guildQuest(
      long id, GuildQuest.Difficulty difficulty, String region, Instant claimDeadline) {
    return new GuildQuest(
        new UUID(0, id),
        GUILD_ID,
        "The Bell",
        "Silence the bell",
        difficulty,
        125,
        Instant.EPOCH,
        region,
        claimDeadline,
        null);
  }
}
