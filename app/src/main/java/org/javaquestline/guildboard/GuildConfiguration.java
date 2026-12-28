package org.javaquestline.guildboard;

import jakarta.persistence.EntityManager;
import org.javaquestline.guildboard.guild.adapter.storage.JpaGuildStore;
import org.javaquestline.guildboard.guild.application.AdventurerClassCatalog;
import org.javaquestline.guildboard.guild.application.GuildService;
import org.javaquestline.guildboard.guild.application.GuildStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
class GuildConfiguration {
  @Bean
  @Profile("!test-memory")
  GuildStore guildStore(EntityManager entities) {
    return new JpaGuildStore(entities);
  }

  @Bean
  AdventurerClassCatalog adventurerClassCatalog() {
    return new AdventurerClassCatalog();
  }

  @Bean
  GuildService guildService(GuildStore store, AdventurerClassCatalog classes) {
    return new GuildService(store, classes);
  }
}
