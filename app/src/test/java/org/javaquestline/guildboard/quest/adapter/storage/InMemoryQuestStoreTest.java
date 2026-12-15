package org.javaquestline.guildboard.quest.adapter.storage;

import static org.assertj.core.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.*;
import org.javaquestline.guildboard.quest.application.OpenQuestFilter;
import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.domain.*;
import org.junit.jupiter.api.Test;

class InMemoryQuestStoreTest {
  private static final Clock CLOCK = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

  private Quest quest(int number) {
    return Quest.post(new UUID(0, number), "Quest " + number, "Description", Instant.EPOCH);
  }

  @Test
  void preservesInsertionOrderAndReturnsSnapshots() {
    var store = new InMemoryQuestStore();
    var first = quest(2);
    var second = quest(1);
    store.add(first);
    store.add(second);
    var snapshot = store.findOpen(OpenQuestFilter.ALL, CLOCK.instant());
    store.claim(first.id(), UUID.randomUUID(), "The Lantern Company", CLOCK);
    assertThat(snapshot).containsExactly(first, second);
    assertThat(store.findOpen(OpenQuestFilter.ALL, CLOCK.instant())).containsExactly(second);
    assertThatThrownBy(() -> store.claim(new UUID(0, 3), UUID.randomUUID(), "Another party", CLOCK))
        .isInstanceOf(QuestNotFound.class);
  }

  @Test
  void overlappingClaimsHaveExactlyOneWinnerAndPreserveThatParty() throws Exception {
    var store = new InMemoryQuestStore();
    var quest = quest(1);
    store.add(quest);
    int attempts = 16;
    var ready = new CountDownLatch(attempts);
    var start = new CountDownLatch(1);
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      var futures = new ArrayList<Future<String>>();
      for (int i = 0; i < attempts; i++) {
        String party = "Party " + i;
        futures.add(
            executor.submit(
                () -> {
                  ready.countDown();
                  if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new TimeoutException();
                  }
                  try {
                    return store.claim(quest.id(), UUID.randomUUID(), party, CLOCK).claimedBy();
                  } catch (QuestAlreadyClaimed exception) {
                    return null;
                  }
                }));
      }
      try {
        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      } finally {
        start.countDown();
      }
      var winners = new ArrayList<String>();
      for (var future : futures) {
        var winner = future.get(5, TimeUnit.SECONDS);
        if (winner != null) {
          winners.add(winner);
        }
      }
      assertThat(winners).hasSize(1);
      assertThat(store.findById(quest.id()).orElseThrow().claimedBy())
          .isEqualTo(winners.getFirst());
      assertThat(store.findOpen(OpenQuestFilter.ALL, CLOCK.instant())).isEmpty();
    }
  }
}
