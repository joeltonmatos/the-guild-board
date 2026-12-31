package org.javaquestline.guildboard;

import org.javaquestline.guildboard.guild.adapter.storage.InMemoryGuildStore;
import org.javaquestline.guildboard.guild.application.GuildStore;
import org.javaquestline.guildboard.party.adapter.storage.InMemoryPartyStore;
import org.javaquestline.guildboard.party.application.PartyStore;
import org.javaquestline.guildboard.quest.adapter.storage.InMemoryGuildQuestStore;
import org.javaquestline.guildboard.quest.adapter.storage.InMemoryQuestStore;
import org.javaquestline.guildboard.quest.application.GuildQuestStore;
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

  @Bean
  GuildQuestStore guildQuestStore() {
    return new InMemoryGuildQuestStore();
  }

  @Bean
  GuildStore guildStore() {
    return new InMemoryGuildStore();
  }

  @Bean
  PartyStore partyStore() {
    return new InMemoryPartyStore();
  }
}
