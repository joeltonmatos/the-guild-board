package org.javaquestline.guildboard;

import static org.assertj.core.api.Assertions.assertThat;

import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.domain.Quest;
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
    try (var app = start()) {
      var service = app.getBean(QuestService.class);
      open = service.post("Restart open quest", "Retain this posting.");
      var other = service.post("Restart claimed quest", "Retain this claim.");
      claimed = service.claim(other.id(), "Lantern Company");
    }
    try (var app = start()) {
      var service = app.getBean(QuestService.class);
      assertThat(service.read(open.id())).isEqualTo(open);
      assertThat(service.read(claimed.id())).isEqualTo(claimed);
      assertThat(service.browseOpen()).contains(open).doesNotContain(claimed);
    }
  }

  private ConfigurableApplicationContext start() {
    return new SpringApplicationBuilder(GuildBoardApplication.class)
        .run("--server.port=0", "--spring.profiles.active=postgres-it");
  }
}
