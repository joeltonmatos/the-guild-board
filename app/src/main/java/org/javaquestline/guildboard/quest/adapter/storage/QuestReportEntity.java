package org.javaquestline.guildboard.quest.adapter.storage;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.QuestReport;

@Entity
@Table(name = "quest_attempt_reports")
class QuestReportEntity {
  @Id
  @Column(name = "attempt_id")
  private UUID attemptId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 16)
  private QuestReport.Outcome outcome;

  @Column(nullable = false, length = 1000)
  private String account;

  @Column(name = "recorded_at", nullable = false)
  private Instant recordedAt;

  protected QuestReportEntity() {}

  QuestReportEntity(QuestReport report) {
    attemptId = report.attemptId();
    outcome = report.outcome();
    account = report.account();
    recordedAt = report.recordedAt();
  }

  QuestReport toDomain(UUID questId) {
    return new QuestReport(questId, attemptId, outcome, account, recordedAt);
  }
}
