package org.javaquestline.guildboard.quest.adapter.http;

import java.time.Instant;
import java.util.UUID;
import org.javaquestline.guildboard.quest.domain.QuestReport;

record QuestReportResponse(
    UUID questId, UUID attemptId, QuestReport.Outcome outcome, String account, Instant recordedAt) {
  static QuestReportResponse from(QuestReport report) {
    return new QuestReportResponse(
        report.questId(),
        report.attemptId(),
        report.outcome(),
        report.account(),
        report.recordedAt());
  }
}
