package org.javaquestline.guildboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.javaquestline.guildboard.guild.application.AdventurerClass;
import org.javaquestline.guildboard.guild.application.GuildService;
import org.javaquestline.guildboard.guild.domain.Adventurer;
import org.javaquestline.guildboard.guild.domain.Guild;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.party.application.PartyStore;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.javaquestline.guildboard.questtemplate.application.QuestTemplateService;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Category;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Details;
import org.javaquestline.guildboard.questtemplate.domain.QuestTemplate.Difficulty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

class PostgresRestartIT {
  @Test
  @Timeout(60)
  void migrationsAndQuestStateSurviveClosingAndReopeningTheApplication() {
    Guild guild;
    Adventurer adventurer;
    List<AdventurerClass> classes;
    Party party;
    Quest open;
    Quest claimed;
    QuestReport report;
    QuestTemplate archivedTemplate;
    try (var app = start()) {
      var templates = app.getBean(QuestTemplateService.class);
      var template =
          templates.create(
              new Details(
                  "Restart template",
                  "Preserve the template.",
                  Category.RESCUE,
                  "Find a lost traveler",
                  "Search the riverbank.",
                  Difficulty.EASY,
                  80,
                  List.of("river")));
      archivedTemplate = templates.archive(template.id());
      var guildService = app.getBean(GuildService.class);
      guild = guildService.readConfiguredGuild();
      adventurer = guildService.registerAdventurer("Mira Ashwood", "SCOUT", "A marsh courier.");
      classes = guildService.listClasses();
      var partyService = app.getBean(PartyService.class);
      var partyMember = guildService.registerAdventurer("Tarin Vale", "FIGHTER", null);
      var formedParty = partyService.create("Lantern Company", adventurer.id());
      party = partyService.addMember(formedParty.id(), partyMember.id());
      party = partyService.setRank(party.id(), PartyRank.SILVER);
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
      var guildService = app.getBean(GuildService.class);
      var templates = app.getBean(QuestTemplateService.class);
      assertThat(templates.read(archivedTemplate.id())).isEqualTo(archivedTemplate);
      assertThat(templates.list(Category.RESCUE, Difficulty.EASY, "river"))
          .doesNotContain(archivedTemplate);
      assertThat(guildService.readConfiguredGuild()).isEqualTo(guild);
      assertThat(guildService.readAdventurer(adventurer.id())).isEqualTo(adventurer);
      assertThat(guildService.listClasses()).isEqualTo(classes);
      var partyService = app.getBean(PartyService.class);
      assertThat(app.getBean(PartyStore.class).findById(party.id())).contains(party);
      assertThat(partyService.read(party.id())).isEqualTo(party);
      assertThat(partyService.setRank(party.id(), PartyRank.SILVER)).isEqualTo(party);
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
