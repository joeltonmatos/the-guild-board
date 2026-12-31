package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.GuildQuestFilter;
import org.javaquestline.guildboard.quest.application.GuildQuestStore;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttemptException;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(isolation = Isolation.READ_COMMITTED, timeout = 15)
public class JpaGuildQuestStore implements GuildQuestStore {
  private final EntityManager entities;

  public JpaGuildQuestStore(EntityManager entities) {
    this.entities = entities;
  }

  @Override
  public void add(GuildQuest guildQuest) {
    entities.persist(new QuestEntity(guildQuest));
  }

  @Override
  @Transactional(readOnly = true)
  public List<GuildQuest> findAvailable(GuildQuestFilter filter, Instant now) {
    var hql =
        new StringBuilder(
            """
        select q from QuestEntity q
        where q.workflow = 'GUILD'
        and not exists (
            select a.id from QuestAttemptEntity a where a.questId = q.id and a.endedAt is null)
        and (q.claimDeadline is null or q.claimDeadline > :now)
        """);
    if (filter.region() != null) hql.append(" and lower(q.region) = lower(:region)");
    if (filter.difficulty() != null) hql.append(" and q.difficulty = :difficulty");
    hql.append(" order by q.postingOrder");
    var query = entities.createQuery(hql.toString(), QuestEntity.class).setParameter("now", now);
    if (filter.region() != null) query.setParameter("region", filter.region());
    if (filter.difficulty() != null) {
      query.setParameter("difficulty", Quest.Difficulty.valueOf(filter.difficulty().name()));
    }
    return query.getResultList().stream().map(QuestEntity::toGuildDomain).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<GuildQuest> findById(UUID id) {
    var quest = entities.find(QuestEntity.class, id);
    return quest == null || !quest.isGuildQuest()
        ? Optional.empty()
        : Optional.of(quest.toGuildDomain(findActiveAttempt(id)));
  }

  @Override
  public Optional<GuildQuest> lockForClaim(UUID id) {
    var quest = entities.find(QuestEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
    return quest == null || !quest.isGuildQuest()
        ? Optional.empty()
        : Optional.of(quest.toGuildDomain(findActiveAttempt(id)));
  }

  @Override
  public void addAttempt(GuildQuestAttempt attempt) {
    entities.persist(new QuestAttemptEntity(attempt));
    entities.flush();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<GuildQuestAttempt> findAttempt(UUID questId, UUID attemptId) {
    var attempt = entities.find(QuestAttemptEntity.class, attemptId);
    return attempt == null || !attempt.questId().equals(questId) || attempt.partyId() == null
        ? Optional.empty()
        : Optional.of(attempt.toGuildDomain());
  }

  @Override
  public GuildQuestAttempt endAttempt(UUID questId, UUID attemptId, Instant endedAt) {
    var attempt =
        entities.find(QuestAttemptEntity.class, attemptId, LockModeType.PESSIMISTIC_WRITE);
    if (attempt == null || !attempt.questId().equals(questId) || attempt.partyId() == null) {
      throw new GuildQuestAttemptException(GuildQuestAttemptException.Reason.ATTEMPT_NOT_FOUND);
    }
    var ended = attempt.toGuildDomain().end(endedAt);
    attempt.applyEnd(ended);
    entities.flush();
    return ended;
  }

  @Override
  @Transactional(readOnly = true)
  public List<GuildQuestAttempt> findAttemptsForParty(UUID partyId) {
    return entities
        .createQuery(
            "from QuestAttemptEntity a where a.partyId = :partyId order by a.startedAt, a.id",
            QuestAttemptEntity.class)
        .setParameter("partyId", partyId)
        .getResultList()
        .stream()
        .map(QuestAttemptEntity::toGuildDomain)
        .toList();
  }

  private GuildQuestAttempt findActiveAttempt(UUID questId) {
    var attempt =
        entities
            .createQuery(
                "from QuestAttemptEntity a where a.questId = :questId and a.partyId is not null and a.endedAt is null",
                QuestAttemptEntity.class)
            .setParameter("questId", questId)
            .getSingleResultOrNull();
    return attempt == null ? null : attempt.toGuildDomain();
  }
}
