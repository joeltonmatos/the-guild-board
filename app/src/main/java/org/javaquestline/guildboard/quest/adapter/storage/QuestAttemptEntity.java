package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.QuestAttempt;

@Entity
@Table(name = "quest_attempts")
class QuestAttemptEntity {
  @Id private UUID id;

  @Column(name = "quest_id", nullable = false)
  private UUID questId;

  @Column(name = "party_name", nullable = false, length = 80)
  private String partyName;

  @Column(name = "started_at")
  private Instant startedAt;

  @Column(name = "ended_at")
  private Instant endedAt;

  protected QuestAttemptEntity() {}

  QuestAttemptEntity(QuestAttempt attempt) {
    id = attempt.id();
    questId = attempt.questId();
    partyName = attempt.partyName();
    startedAt = attempt.startedAt();
    endedAt = attempt.endedAt();
  }

  QuestAttempt toDomain() {
    return new QuestAttempt(id, questId, partyName, startedAt, endedAt);
  }

  void applyEnd(QuestAttempt ended) {
    endedAt = ended.endedAt();
  }
}
