package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestAttempt;

@Entity
@Table(name = "quests")
class QuestEntity {
  @Id private UUID id;

  @Column(nullable = false, length = 16)
  private String workflow = "LEGACY";

  @Column(name = "issuer_guild_id")
  private UUID issuerGuildId;

  @Column(name = "reward_gold")
  private Integer rewardGold;

  @Generated(event = EventType.INSERT)
  @Column(name = "posting_order", insertable = false, updatable = false)
  private Long postingOrder;

  @Column(nullable = false, length = 120)
  private String title;

  @Column(nullable = false, length = 1000)
  private String description;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(length = 80)
  private String region;

  @Enumerated(EnumType.STRING)
  @Column(length = 16)
  private Quest.Difficulty difficulty;

  @Column(name = "claim_deadline")
  private Instant claimDeadline;

  @Column(length = 200)
  private String prize;

  protected QuestEntity() {}

  QuestEntity(Quest quest) {
    id = quest.id();
    createdAt = quest.createdAt();
    applyPosting(quest);
  }

  QuestEntity(GuildQuest quest) {
    id = quest.id();
    workflow = "GUILD";
    issuerGuildId = quest.issuerGuildId();
    rewardGold = quest.rewardGold();
    title = quest.title();
    description = quest.description();
    createdAt = quest.createdAt();
    region = quest.region();
    difficulty = Quest.Difficulty.valueOf(quest.difficulty().name());
    claimDeadline = quest.claimDeadline();
    prize = quest.prize();
  }

  void applyPosting(Quest quest) {
    title = quest.title();
    description = quest.description();
    region = quest.region();
    difficulty = quest.difficulty();
    claimDeadline = quest.claimDeadline();
    prize = quest.prize();
  }

  Quest toDomain(QuestAttempt activeAttempt) {
    return new Quest(
        id, title, description, createdAt, region, difficulty, activeAttempt, claimDeadline, prize);
  }

  boolean isGuildQuest() {
    return "GUILD".equals(workflow);
  }

  GuildQuest toGuildDomain() {
    return toGuildDomain(null);
  }

  GuildQuest toGuildDomain(GuildQuestAttempt activeAttempt) {
    return new GuildQuest(
        id,
        issuerGuildId,
        title,
        description,
        GuildQuest.Difficulty.valueOf(difficulty.name()),
        rewardGold,
        createdAt,
        region,
        claimDeadline,
        prize,
        activeAttempt);
  }
}
