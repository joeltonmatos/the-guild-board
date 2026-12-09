package org.javaquestline.guildboard;

import java.time.Clock;
import java.util.UUID;
import org.javaquestline.guildboard.quest.adapter.storage.InMemoryQuestStore;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class QuestConfiguration {
  @Bean
  QuestStore questStore() {
    return new InMemoryQuestStore();
  }

  @Bean
  QuestService questService(QuestStore store) {
    return new QuestService(store, Clock.systemUTC(), UUID::randomUUID);
  }
}
