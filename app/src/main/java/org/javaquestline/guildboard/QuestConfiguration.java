package org.javaquestline.guildboard;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.javaquestline.guildboard.quest.adapter.storage.JpaQuestStore;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
class QuestConfiguration {
  @Bean
  @Profile("!test-memory")
  QuestStore questStore(EntityManager entities) {
    return new JpaQuestStore(entities);
  }

  @Bean
  QuestService questService(QuestStore store) {
    return new QuestService(
        store, Clock.tick(Clock.systemUTC(), Duration.ofNanos(1000)), UUID::randomUUID);
  }
}
