package org.javaquestline.guildboard;

import jakarta.persistence.EntityManager;
import org.javaquestline.guildboard.guild.application.AdventurerDirectory;
import org.javaquestline.guildboard.party.adapter.storage.JpaPartyStore;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.party.application.PartyStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
class PartyConfiguration {
  @Bean
  @Profile("!test-memory")
  PartyStore partyStore(EntityManager entities) {
    return new JpaPartyStore(entities);
  }

  @Bean
  PartyService partyService(PartyStore store, AdventurerDirectory adventurers) {
    return new PartyService(store, adventurers);
  }
}
