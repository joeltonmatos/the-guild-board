package org.javaquestline.guildboard.quest.adapter.storage;

import static org.javaquestline.guildboard.quest.domain.QuestHistoryException.Reason.*;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.OpenQuestFilter;
import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestAttempt;
import org.javaquestline.guildboard.quest.domain.QuestEdit;
import org.javaquestline.guildboard.quest.domain.QuestHistoryException;
import org.javaquestline.guildboard.quest.domain.QuestReport;

public final class InMemoryQuestStore implements QuestStore {
  private final Map<UUID, Quest> quests = new LinkedHashMap<>();
  private final Map<UUID, QuestAttempt> attempts = new HashMap<>();
  private final Map<UUID, QuestReport> reports = new HashMap<>();

  @Override
  public synchronized void add(Quest quest) {
    if (quests.putIfAbsent(quest.id(), quest) != null)
      throw new IllegalStateException("Quest ID already exists");
  }

  @Override
  public synchronized List<Quest> findOpen(OpenQuestFilter filter, Instant now) {
    return quests.values().stream()
        .filter(q -> q.availableAt(now))
        .filter(q -> filter.region() == null || filter.region().equalsIgnoreCase(q.region()))
        .filter(q -> filter.difficulty() == null || filter.difficulty() == q.difficulty())
        .toList();
  }

  @Override
  public synchronized List<Quest> findClaimedBy(String partyName) {
    return quests.values().stream().filter(q -> partyName.equals(q.claimedBy())).toList();
  }

  @Override
  public synchronized Optional<Quest> findById(UUID id) {
    return Optional.ofNullable(quests.get(id));
  }

  @Override
  public synchronized Quest claim(UUID id, UUID attemptId, String partyName, Clock clock) {
    var claimed = requireQuest(id).claim(attemptId, partyName, clock.instant());
    Quest.requirePartyCapacity(
        quests.values().stream().filter(q -> partyName.equals(q.claimedBy())).count());
    if (attempts.putIfAbsent(attemptId, claimed.activeAttempt()) != null)
      throw new IllegalStateException("Attempt ID already exists");
    quests.put(id, claimed);
    return claimed;
  }

  @Override
  public synchronized Quest edit(UUID id, QuestEdit edit, Clock clock) {
    var updated = edit.apply(requireQuest(id), clock.instant());
    quests.put(id, updated);
    return updated;
  }

  @Override
  public synchronized Quest release(UUID id, UUID attemptId, Instant endedAt) {
    var open = requireQuest(id).withAttempt(null);
    var ended = requireAttempt(id, attemptId).end(endedAt);
    attempts.put(attemptId, ended);
    quests.put(id, open);
    return open;
  }

  @Override
  public synchronized QuestReport recordReport(
      UUID id, UUID attemptId, QuestReport.Outcome outcome, String account, Instant recordedAt) {
    requireQuest(id);
    var report = requireAttempt(id, attemptId).report(outcome, account, recordedAt);
    if (reports.putIfAbsent(attemptId, report) != null)
      throw new QuestHistoryException(REPORT_EXISTS);
    return report;
  }

  @Override
  public synchronized QuestReport readReport(UUID id, UUID attemptId) {
    requireQuest(id);
    requireAttempt(id, attemptId);
    var report = reports.get(attemptId);
    if (report == null) throw new QuestHistoryException(REPORT_NOT_FOUND);
    return report;
  }

  private Quest requireQuest(UUID id) {
    return findById(id).orElseThrow(QuestNotFound::new);
  }

  private QuestAttempt requireAttempt(UUID id, UUID attemptId) {
    var attempt = attempts.get(attemptId);
    if (attempt == null || !attempt.questId().equals(id))
      throw new QuestHistoryException(ATTEMPT_NOT_FOUND);
    return attempt;
  }
}
