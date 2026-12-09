package org.javaquestline.guildboard.quest.application;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.javaquestline.guildboard.quest.domain.Quest;

public final class QuestService {
  private final QuestStore store;
  private final Clock clock;
  private final Supplier<UUID> ids;

  public QuestService(QuestStore store, Clock clock, Supplier<UUID> ids) {
    this.store = store;
    this.clock = clock;
    this.ids = ids;
  }

  public Quest post(String title, String description) {
    var quest = Quest.post(ids.get(), title, description, clock.instant());
    store.add(quest);
    return quest;
  }

  public List<Quest> browseOpen() {
    return store.findOpen();
  }

  public Quest read(UUID id) {
    return store.findById(id).orElseThrow(QuestNotFound::new);
  }

  public Quest claim(UUID id, String partyName) {
    return store.claim(id, partyName);
  }
}
