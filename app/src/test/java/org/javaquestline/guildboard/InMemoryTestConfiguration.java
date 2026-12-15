package org.javaquestline.guildboard;

import org.javaquestline.guildboard.quest.adapter.storage.InMemoryQuestStore;
import org.javaquestline.guildboard.quest.application.QuestStore;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@org.springframework.context.annotation.Profile("test-memory")
@TestConfiguration(proxyBeanMethods = false)
public class InMemoryTestConfiguration {
  @Bean
  QuestStore questStore() {
    return new InMemoryQuestStore();
  }
}
