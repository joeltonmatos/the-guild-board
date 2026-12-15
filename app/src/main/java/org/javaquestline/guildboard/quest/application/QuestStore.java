package org.javaquestline.guildboard.quest.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestEdit;
import org.javaquestline.guildboard.quest.domain.QuestReport;

public interface QuestStore {
  void add(Quest quest);

  List<Quest> findOpen(OpenQuestFilter filter, Instant now);

  List<Quest> findClaimedBy(String partyName);

  Optional<Quest> findById(UUID id);

  // State changes and attempt writes are atomic within these operations.
  Quest claim(UUID id, UUID attemptId, String partyName, Clock clock);

  Quest edit(UUID id, QuestEdit edit, Clock clock);

  Quest release(UUID id, UUID attemptId, Instant endedAt);

  QuestReport recordReport(
      UUID id, UUID attemptId, QuestReport.Outcome outcome, String account, Instant recordedAt);

  QuestReport readReport(UUID id, UUID attemptId);
}
