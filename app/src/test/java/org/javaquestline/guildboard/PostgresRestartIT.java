package org.javaquestline.guildboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import javax.sql.DataSource;
import org.javaquestline.guildboard.guild.application.AdventurerClass;
import org.javaquestline.guildboard.guild.application.GuildService;
import org.javaquestline.guildboard.guild.domain.Adventurer;
import org.javaquestline.guildboard.guild.domain.Guild;
import org.javaquestline.guildboard.party.application.PartyService;
import org.javaquestline.guildboard.party.application.PartyStore;
import org.javaquestline.guildboard.party.domain.Party;
import org.javaquestline.guildboard.party.domain.PartyRank;
import org.javaquestline.guildboard.quest.application.GuildQuestService;
import org.javaquestline.guildboard.quest.application.QuestService;
import org.javaquestline.guildboard.quest.domain.GuildQuest;
import org.javaquestline.guildboard.quest.domain.GuildQuestAttempt;
import org.javaquestline.guildboard.quest.domain.Quest;
import org.javaquestline.guildboard.quest.domain.QuestReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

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
    GuildQuest activeGuildQuest;
    GuildQuest releasedGuildQuest;
    GuildQuestAttempt activeGuildAttempt;
    GuildQuestAttempt releasedGuildAttempt;
    var runId = java.util.UUID.randomUUID().toString();
    try (var app = start()) {
      var guildService = app.getBean(GuildService.class);
      guild = guildService.readConfiguredGuild();
      adventurer =
          guildService.registerAdventurer("Mira Ashwood " + runId, "SCOUT", "A marsh courier.");
      classes = guildService.listClasses();
      var partyService = app.getBean(PartyService.class);
      var partyMember = guildService.registerAdventurer("Tarin Vale " + runId, "FIGHTER", null);
      var formedParty = partyService.create("Lantern Company " + runId, adventurer.id());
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

      var guildQuests = app.getBean(GuildQuestService.class);
      var active =
          guildQuests.post(
              "Active guild quest " + runId,
              "Keep its claim through restart.",
              GuildQuest.Difficulty.EASY,
              90,
              null,
              null,
              null);
      activeGuildQuest = guildQuests.claim(active.id(), party.id());
      activeGuildAttempt = activeGuildQuest.activeAttempt();
      var released =
          guildQuests.post(
              "Released guild quest " + runId,
              "Keep its history through restart.",
              GuildQuest.Difficulty.EASY,
              45,
              null,
              null,
              null);
      var releasedClaim = guildQuests.claim(released.id(), party.id());
      releasedGuildAttempt = releasedClaim.activeAttempt();
      releasedGuildQuest = guildQuests.release(released.id(), releasedGuildAttempt.id());
    }
    try (var app = start()) {
      var guildService = app.getBean(GuildService.class);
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
      var guildQuests = app.getBean(GuildQuestService.class);
      assertThat(guildQuests.read(activeGuildQuest.id())).isEqualTo(activeGuildQuest);
      assertThat(guildQuests.read(releasedGuildQuest.id())).isEqualTo(releasedGuildQuest);
      var attempts = guildQuests.attemptsForParty(party.id());
      assertThat(attempts)
          .extracting(GuildQuestAttempt::id)
          .containsExactly(activeGuildAttempt.id(), releasedGuildAttempt.id());
      assertThat(attempts)
          .extracting(GuildQuestAttempt::status)
          .containsExactly(GuildQuestAttempt.Status.ACTIVE, GuildQuestAttempt.Status.RELEASED);
      assertThat(partyService.activeQuestAttemptCount(party.id())).isEqualTo(1);

      guildQuests.release(activeGuildQuest.id(), activeGuildAttempt.id());
      var sql = new JdbcTemplate(app.getBean(DataSource.class));
      sql.update(
          "DELETE FROM quest_attempts WHERE quest_id IN (?, ?)",
          activeGuildQuest.id(),
          releasedGuildQuest.id());
      sql.update(
          "DELETE FROM quests WHERE id IN (?, ?)", activeGuildQuest.id(), releasedGuildQuest.id());
    }
  }

  private ConfigurableApplicationContext start() {
    return new SpringApplicationBuilder(GuildBoardApplication.class)
        .run("--server.port=0", "--spring.profiles.active=postgres-it");
  }
}
