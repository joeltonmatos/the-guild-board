package org.javaquestline.guildboard.quest.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestReport;

public interface QuestStore {
  void add(Quest quest);

  default List<Quest> findOpen() {
    return findOpen(OpenQuestFilter.ALL);
  }

  List<Quest> findOpen(OpenQuestFilter filter);

  List<Quest> findClaimedBy(String partyName);

  Optional<Quest> findById(UUID id);

  // State changes and attempt writes are atomic within these operations.
  Quest claim(UUID id, UUID attemptId, String partyName, Instant startedAt);

  Quest release(UUID id, UUID attemptId, Instant endedAt);

  QuestReport recordReport(
      UUID id, UUID attemptId, QuestReport.Outcome outcome, String account, Instant recordedAt);

  QuestReport readReport(UUID id, UUID attemptId);
}
