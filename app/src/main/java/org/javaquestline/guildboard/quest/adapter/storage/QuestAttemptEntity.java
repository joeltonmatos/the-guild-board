package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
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

  @Column(name = "party_id")
  private UUID partyId;

  @Column(name = "promised_gold")
  private Integer promisedGold;

  protected QuestAttemptEntity() {}

  QuestAttemptEntity(QuestAttempt attempt) {
    id = attempt.id();
    questId = attempt.questId();
    partyName = attempt.partyName();
    startedAt = attempt.startedAt();
    endedAt = attempt.endedAt();
  }

  QuestAttemptEntity(GuildQuestAttempt attempt) {
    id = attempt.id();
    questId = attempt.questId();
    partyName = attempt.partyName();
    startedAt = attempt.startedAt();
    endedAt = attempt.endedAt();
    partyId = attempt.partyId();
    promisedGold = attempt.promisedGold();
  }

  QuestAttempt toDomain() {
    return new QuestAttempt(id, questId, partyName, startedAt, endedAt);
  }

  GuildQuestAttempt toGuildDomain() {
    return new GuildQuestAttempt(id, questId, partyId, partyName, promisedGold, startedAt, endedAt);
  }

  UUID questId() {
    return questId;
  }

  UUID partyId() {
    return partyId;
  }

  void applyEnd(QuestAttempt ended) {
    endedAt = ended.endedAt();
  }

  void applyEnd(GuildQuestAttempt ended) {
    endedAt = ended.endedAt();
  }
}
