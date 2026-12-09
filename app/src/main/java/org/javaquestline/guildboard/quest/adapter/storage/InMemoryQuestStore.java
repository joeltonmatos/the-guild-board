package org.javaquestline.guildboard.quest.adapter.storage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.javaquestline.guildboard.quest.domain.Quest;

public final class InMemoryQuestStore implements QuestStore {
  private final Map<UUID, Quest> quests = new LinkedHashMap<>();

  @Override
  public synchronized void add(Quest quest) {
    if (quests.putIfAbsent(quest.id(), quest) != null) {
      throw new IllegalStateException("Quest ID already exists");
    }
  }

  @Override
  public synchronized List<Quest> findOpen() {
    return quests.values().stream().filter(q -> q.status() == Quest.Status.OPEN).toList();
  }

  @Override
  public synchronized Optional<Quest> findById(UUID id) {
    return Optional.ofNullable(quests.get(id));
  }

  @Override
  public synchronized Quest claim(UUID id, String partyName) {
    var current = findById(id).orElseThrow(QuestNotFound::new);
    var claimed = current.claim(partyName);
    quests.put(id, claimed);
    return claimed;
  }
}
