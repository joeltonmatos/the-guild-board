package org.javaquestline.guildboard;

import static org.assertj.core.api.Assertions.assertThat;

import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class PostgresRestartIT {
  @Test
  @Timeout(60)
  void migrationsAndQuestStateSurviveClosingAndReopeningTheApplication() {
    Quest open;
    Quest claimed;
    QuestReport report;
    try (var app = start()) {
      var service = app.getBean(QuestService.class);
      open =
          service.post(
              "Restart open quest",
              "Retain this posting.",
              null,
              null,
              java.time.Instant.parse("2099-01-01T00:00:00Z"),
              "A silver key");
      var other = service.post("Restart claimed quest", "Retain this claim.");
      var prior = service.claim(other.id(), "A prior party").activeAttempt();
      service.release(other.id(), prior.id());
      report =
          service.recordReport(
              other.id(), prior.id(), QuestReport.Outcome.FAILURE, "The bell kept ringing.");
      claimed = service.claim(other.id(), "Lantern Company");
    }
    try (var app = start()) {
      var service = app.getBean(QuestService.class);
      assertThat(service.read(open.id())).isEqualTo(open);
      assertThat(service.read(claimed.id())).isEqualTo(claimed);
      assertThat(service.readReport(report.questId(), report.attemptId())).isEqualTo(report);
      assertThat(service.browseOpen()).contains(open).doesNotContain(claimed);
    }
  }

  private ConfigurableApplicationContext start() {
    return new SpringApplicationBuilder(GuildBoardApplication.class)
        .run("--server.port=0", "--spring.profiles.active=postgres-it");
  }
}
