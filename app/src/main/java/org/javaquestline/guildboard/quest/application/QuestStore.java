package org.javaquestline.guildboard.quest.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.Quest;

public interface QuestStore {
  void add(Quest quest);

  List<Quest> findOpen();

  Optional<Quest> findById(UUID id);

  /** Look up, apply the domain transition, and save as one atomic operation. */
  Quest claim(UUID id, String partyName);
}
