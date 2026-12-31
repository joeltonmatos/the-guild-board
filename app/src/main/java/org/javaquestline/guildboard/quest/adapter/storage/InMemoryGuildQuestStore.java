package org.javaquestline.guildboard.quest.adapter.storage;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.GuildQuestFilter;
import org.javaquestline.guildboard.quest.application.GuildQuestStore;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttemptException;

public class InMemoryGuildQuestStore implements GuildQuestStore {
  private final Map<UUID, GuildQuest> quests = new LinkedHashMap<>();
  private final Map<UUID, GuildQuestAttempt> attempts = new LinkedHashMap<>();

  public void add(GuildQuest guildQuest) {
    quests.put(guildQuest.id(), guildQuest);
  }

  @Override
  public List<GuildQuest> findAvailable(GuildQuestFilter filter, java.time.Instant now) {
    return quests.values().stream()
        .filter(quest -> quest.claimDeadline() == null || now.isBefore(quest.claimDeadline()))
        .filter(quest -> activeAttempt(quest.id()) == null)
        .filter(
            quest -> filter.region() == null || filter.region().equalsIgnoreCase(quest.region()))
        .filter(quest -> filter.difficulty() == null || filter.difficulty() == quest.difficulty())
        .toList();
  }

  @Override
  public Optional<GuildQuest> findById(UUID id) {
    return Optional.ofNullable(quests.get(id))
        .map(quest -> withActiveAttempt(quest, activeAttempt(id)));
  }

  @Override
  public Optional<GuildQuest> lockForClaim(UUID id) {
    return findById(id);
  }

  @Override
  public void addAttempt(GuildQuestAttempt attempt) {
    attempts.put(attempt.id(), attempt);
  }

  @Override
  public Optional<GuildQuestAttempt> findAttempt(UUID questId, UUID attemptId) {
    return Optional.ofNullable(attempts.get(attemptId))
        .filter(attempt -> attempt.questId().equals(questId));
  }

  @Override
  public GuildQuestAttempt endAttempt(UUID questId, UUID attemptId, Instant endedAt) {
    var attempt =
        findAttempt(questId, attemptId)
            .orElseThrow(
                () ->
                    new GuildQuestAttemptException(
                        GuildQuestAttemptException.Reason.ATTEMPT_NOT_FOUND));
    var ended = attempt.end(endedAt);
    attempts.put(attemptId, ended);
    return ended;
  }

  @Override
  public List<GuildQuestAttempt> findAttemptsForParty(UUID partyId) {
    return attempts.values().stream()
        .filter(attempt -> attempt.partyId().equals(partyId))
        .sorted(
            Comparator.comparing(GuildQuestAttempt::startedAt).thenComparing(GuildQuestAttempt::id))
        .toList();
  }

  private GuildQuestAttempt activeAttempt(UUID questId) {
    return attempts.values().stream()
        .filter(attempt -> attempt.questId().equals(questId) && attempt.endedAt() == null)
        .findFirst()
        .orElse(null);
  }

  private GuildQuest withActiveAttempt(GuildQuest quest, GuildQuestAttempt attempt) {
    return new GuildQuest(
        quest.id(),
        quest.issuerGuildId(),
        quest.title(),
        quest.description(),
        quest.difficulty(),
        quest.rewardGold(),
        quest.createdAt(),
        quest.region(),
        quest.claimDeadline(),
        quest.prize(),
        attempt);
  }
}
