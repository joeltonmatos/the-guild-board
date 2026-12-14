package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;
import org.javaquestline.guildboard.quest.domain.Quest;

@Entity
@Table(name = "quests")
class QuestEntity {
  @Id private UUID id;

  @Generated(event = EventType.INSERT)
  @Column(name = "posting_order", insertable = false, updatable = false)
  private Long postingOrder;

  @Column(nullable = false, length = 120)
  private String title;

  @Column(nullable = false, length = 1000)
  private String description;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private Quest.Status status;

  @Column(name = "claimed_by", length = 80)
  private String claimedBy;

  protected QuestEntity() {}

  QuestEntity(Quest quest) {
    id = quest.id();
    title = quest.title();
    description = quest.description();
    createdAt = quest.createdAt();
    status = quest.status();
    claimedBy = quest.claimedBy();
  }

  Quest toDomain() {
    return new Quest(id, title, description, createdAt, status, claimedBy);
  }

  void applyClaim(Quest claimed) {
    status = claimed.status();
    claimedBy = claimed.claimedBy();
  }
}
