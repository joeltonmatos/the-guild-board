package org.javaquestline.guildboard.quest.adapter.storage;

import static org.javaquestline.guildboard.quest.domain.QuestHistoryException.Reason.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.OpenQuestFilter;
import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestAlreadyClaimed;
import org.javaquestline.guildboard.quest.domain.QuestAttempt;
import org.javaquestline.guildboard.quest.domain.QuestEdit;
import org.javaquestline.guildboard.quest.domain.QuestHistoryException;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(isolation = Isolation.READ_COMMITTED, timeout = 15)
public class JpaQuestStore implements QuestStore {
  private final EntityManager entities;

  public JpaQuestStore(EntityManager entities) {
    this.entities = entities;
  }

  @Override
  public void add(Quest quest) {
    entities.persist(new QuestEntity(quest));
  }

  @Override
  @Transactional(readOnly = true)
  public List<Quest> findOpen(OpenQuestFilter filter, Instant now) {
    var hql =
        new StringBuilder(
            """
        select q from QuestEntity q
        where q.workflow = 'LEGACY'
        and not exists (select a.id from QuestAttemptEntity a where a.questId = q.id and a.endedAt is null)
        and (q.claimDeadline is null or q.claimDeadline > :now)
        """);
    if (filter.region() != null) hql.append(" and lower(q.region) = lower(:region)");
    if (filter.difficulty() != null) hql.append(" and q.difficulty = :difficulty");
    hql.append(" order by q.postingOrder");
    var query = entities.createQuery(hql.toString(), QuestEntity.class).setParameter("now", now);
    if (filter.region() != null) query.setParameter("region", filter.region());
    if (filter.difficulty() != null) query.setParameter("difficulty", filter.difficulty());
    return query.getResultList().stream().map(q -> q.toDomain(null)).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<Quest> findClaimedBy(String partyName) {
    return entities
        .createQuery(
            "select q, a from QuestEntity q join QuestAttemptEntity a on a.questId = q.id where q.workflow = 'LEGACY' and a.endedAt is null and a.partyName = :party order by q.postingOrder",
            Object[].class)
        .setParameter("party", partyName)
        .getResultList()
        .stream()
        .map(this::toQuest)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Quest> findById(UUID id) {
    return entities
        .createQuery(
            "select q, a from QuestEntity q left join QuestAttemptEntity a on a.questId = q.id and a.endedAt is null where q.id = :id and q.workflow = 'LEGACY'",
            Object[].class)
        .setParameter("id", id)
        .getResultList()
        .stream()
        .findFirst()
        .map(this::toQuest);
  }

  @Override
  public Quest claim(UUID id, UUID attemptId, String partyName, Clock clock) {
    var quest = requireQuest(id, LockModeType.PESSIMISTIC_WRITE);
    if (findActiveAttempt(id) != null) throw new QuestAlreadyClaimed();
    lockParty(partyName);
    var claimed = quest.toDomain(null).claim(attemptId, partyName, clock.instant());
    var count =
        entities
            .createQuery(
                "select count(a) from QuestAttemptEntity a where a.partyName = :party and a.endedAt is null",
                Long.class)
            .setParameter("party", partyName)
            .getSingleResult();
    Quest.requirePartyCapacity(count);
    entities.persist(new QuestAttemptEntity(claimed.activeAttempt()));
    return claimed;
  }

  @Override
  public Quest edit(UUID id, QuestEdit edit, Clock clock) {
    var quest = requireQuest(id, LockModeType.PESSIMISTIC_WRITE);
    var updated = edit.apply(quest.toDomain(findActiveAttempt(id)), clock.instant());
    quest.applyPosting(updated);
    return updated;
  }

  private QuestAttempt findActiveAttempt(UUID id) {
    var active =
        entities
            .createQuery(
                "from QuestAttemptEntity a where a.questId = :id and a.endedAt is null",
                QuestAttemptEntity.class)
            .setParameter("id", id)
            .getSingleResultOrNull();
    return active == null ? null : active.toDomain();
  }

  private void lockParty(String partyName) {
    // The caller holds the quest row first. Keep both locks until the attempt write commits.
    entities
        .createNativeQuery(
            "INSERT INTO quest_party_claim_locks (party_name) VALUES (:party) ON CONFLICT DO NOTHING")
        .setParameter("party", partyName)
        .executeUpdate();
    entities
        .createNativeQuery(
            "SELECT party_name FROM quest_party_claim_locks WHERE party_name = :party FOR UPDATE",
            String.class)
        .setParameter("party", partyName)
        .getSingleResult();
  }

  @Override
  public Quest release(UUID id, UUID attemptId, Instant endedAt) {
    var quest = requireQuest(id, LockModeType.PESSIMISTIC_WRITE);
    var attempt = requireAttempt(id, attemptId);
    var ended = attempt.toDomain().end(endedAt);
    lockParty(ended.partyName());
    attempt.applyEnd(ended);
    return quest.toDomain(null);
  }

  @Override
  public QuestReport recordReport(
      UUID id, UUID attemptId, QuestReport.Outcome outcome, String account, Instant recordedAt) {
    requireQuest(id, LockModeType.PESSIMISTIC_WRITE);
    QuestReport report =
        requireAttempt(id, attemptId).toDomain().report(outcome, account, recordedAt);
    if (entities.find(QuestReportEntity.class, attemptId) != null)
      throw new QuestHistoryException(REPORT_EXISTS);
    entities.persist(new QuestReportEntity(report));
    return report;
  }

  @Override
  @Transactional(readOnly = true)
  public QuestReport readReport(UUID id, UUID attemptId) {
    requireQuest(id, LockModeType.NONE);
    requireAttempt(id, attemptId);
    var report = entities.find(QuestReportEntity.class, attemptId);
    if (report == null) throw new QuestHistoryException(REPORT_NOT_FOUND);
    return report.toDomain(id);
  }

  private QuestEntity requireQuest(UUID id, LockModeType mode) {
    var quest = entities.find(QuestEntity.class, id, mode);
    if (quest == null || quest.isGuildQuest()) throw new QuestNotFound();
    return quest;
  }

  private QuestAttemptEntity requireAttempt(UUID questId, UUID attemptId) {
    var attempt = entities.find(QuestAttemptEntity.class, attemptId);
    if (attempt == null || !attempt.toDomain().questId().equals(questId))
      throw new QuestHistoryException(ATTEMPT_NOT_FOUND);
    return attempt;
  }

  private Quest toQuest(Object[] row) {
    var attempt = (QuestAttemptEntity) row[1];
    return ((QuestEntity) row[0]).toDomain(attempt == null ? null : attempt.toDomain());
  }
}
