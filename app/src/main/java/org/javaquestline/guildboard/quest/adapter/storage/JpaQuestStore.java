package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.javaquestline.guildboard.quest.application.QuestNotFound;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.javaquestline.guildboard.quest.domain.Quest;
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
  public List<Quest> findOpen() {
    return entities
        .createQuery(
            "select q from QuestEntity q where q.status = :status order by q.postingOrder",
            QuestEntity.class)
        .setParameter("status", Quest.Status.OPEN)
        .getResultList()
        .stream()
        .map(QuestEntity::toDomain)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Quest> findById(UUID id) {
    return Optional.ofNullable(entities.find(QuestEntity.class, id)).map(QuestEntity::toDomain);
  }

  @Override
  public Quest claim(UUID id, String partyName) {
    var entity = entities.find(QuestEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
    if (entity == null) {
      throw new QuestNotFound();
    }
    var claimed = entity.toDomain().claim(partyName);
    entity.applyClaim(claimed);
    return claimed;
  }
}
