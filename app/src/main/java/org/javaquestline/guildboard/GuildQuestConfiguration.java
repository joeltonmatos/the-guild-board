package org.javaquestline.guildboard;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.quest.adapter.storage.JpaGuildQuestStore;
import org.javaquestline.guildboard.quest.application.GuildQuestService;
import org.javaquestline.guildboard.quest.application.GuildQuestStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
class GuildQuestConfiguration {
  @Bean
  @Profile("!test-memory")
  GuildQuestStore guildQuestStore(EntityManager entities) {
    return new JpaGuildQuestStore(entities);
  }

  @Bean
  GuildQuestService guildQuestService(GuildQuestStore store, PartyService parties) {
    return new GuildQuestService(
        store, parties, Clock.tick(Clock.systemUTC(), Duration.ofNanos(1000)), UUID::randomUUID);
  }
}
