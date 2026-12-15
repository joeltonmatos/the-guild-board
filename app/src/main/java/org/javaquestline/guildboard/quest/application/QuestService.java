package org.javaquestline.guildboard.quest.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestEdit;
import org.javaquestline.guildboard.quest.domain.QuestReport;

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
    return post(title, description, null, null, null, null);
  }

  public Quest post(
      String title,
      String description,
      String region,
      Quest.Difficulty difficulty,
      Instant claimDeadline,
      String prize) {
    var now = clock.instant();
    var quest =
        new Quest(
            ids.get(), title, description, now, region, difficulty, null, claimDeadline, prize);
    quest.requireFutureDeadline(now);
    store.add(quest);
    return quest;
  }

  public List<Quest> browseOpen() {
    return browseOpen(OpenQuestFilter.ALL);
  }

  public List<Quest> browseOpen(OpenQuestFilter filter) {
    return store.findOpen(filter, clock.instant());
  }

  public List<Quest> browseClaimed(String partyName) {
    return store.findClaimedBy(partyName);
  }

  public Quest read(UUID id) {
    return store.findById(id).orElseThrow(QuestNotFound::new);
  }

  public Quest claim(UUID id, String partyName) {
    return store.claim(id, ids.get(), partyName, clock);
  }

  public Quest edit(UUID id, QuestEdit edit) {
    return store.edit(id, edit, clock);
  }

  public Quest release(UUID id, UUID attemptId) {
    return store.release(id, attemptId, clock.instant());
  }

  public QuestReport recordReport(
      UUID id, UUID attemptId, QuestReport.Outcome outcome, String account) {
    return store.recordReport(id, attemptId, outcome, account, clock.instant());
  }

  public QuestReport readReport(UUID id, UUID attemptId) {
    return store.readReport(id, attemptId);
  }
}
