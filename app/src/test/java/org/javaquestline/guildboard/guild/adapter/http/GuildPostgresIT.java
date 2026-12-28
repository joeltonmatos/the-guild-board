package org.javaquestline.guildboard.guild.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles(value = "postgres-it", inheritProfiles = false)
class GuildPostgresIT extends GuildHttpTest {
  @Autowired private DataSource datasource;

  @BeforeEach
  void requireDisposableDatabase() {
    assertThat(
            new JdbcTemplate(datasource).queryForObject("SELECT current_database()", String.class))
        .as("integration tests require a dedicated database ending in _it")
        .endsWith("_it");
  }

  @Test
  void migratesAFreshSchemaWithTheConfiguredGuild() {
    var schema = "guild_fresh_" + UUID.randomUUID().toString().replace("-", "");
    var sql = new JdbcTemplate(datasource);
    try {
      Flyway.configure().dataSource(datasource).schemas(schema).load().migrate();

      assertThat(
              sql.queryForObject(
                  "SELECT name FROM " + schema + ".guilds WHERE id = ?",
                  String.class,
                  UUID.fromString("00000000-0000-0000-0000-000000000001")))
          .isEqualTo("The Guild Board");
      assertThat(sql.queryForObject("SELECT to_regclass(?)", String.class, schema + ".adventurers"))
          .isEqualTo(schema + ".adventurers");
      assertThat(sql.queryForObject("SELECT count(*) FROM " + schema + ".continents", Long.class))
          .isEqualTo(1L);
      assertThat(sql.queryForObject("SELECT count(*) FROM " + schema + ".regions", Long.class))
          .isEqualTo(5L);
      assertThat(sql.queryForObject("SELECT count(*) FROM " + schema + ".locations", Long.class))
          .isEqualTo(15L);
      sql.update(
          "UPDATE " + schema + ".continents SET name = 'Edited Vardheim' WHERE code = 'vardheim'");
      Flyway.configure().dataSource(datasource).schemas(schema).load().migrate();
      assertThat(
              sql.queryForObject(
                  "SELECT name FROM " + schema + ".continents WHERE code = 'vardheim'",
                  String.class))
          .isEqualTo("Edited Vardheim");
    } finally {
      sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }

  @Test
  void invalidAdventurerRegistrationDoesNotSaveARow() throws Exception {
    var sql = new JdbcTemplate(datasource);
    for (var invalidRequest :
        new String[] {
          "{\"name\":\" \",\"characterClass\":\"SCOUT\"}",
          "{\"name\":\"Mira\",\"characterClass\":\"UNKNOWN\"}"
        }) {
      var before = sql.queryForObject("SELECT count(*) FROM adventurers", Long.class);
      problem(post("/api/v2/adventurers", invalidRequest), 400, "invalid_request");
      assertThat(sql.queryForObject("SELECT count(*) FROM adventurers", Long.class))
          .isEqualTo(before);
    }
  }

  @Test
  void upgradesV7WithoutChangingQuestAttemptOrReportData() {
    var schema = "guild_upgrade_" + UUID.randomUUID().toString().replace("-", "");
    var sql = new JdbcTemplate(datasource);
    var questId = UUID.randomUUID();
    var attemptId = UUID.randomUUID();
    var startedAt = Timestamp.from(Instant.parse("2026-12-01T10:00:00Z"));
    var endedAt = Timestamp.from(Instant.parse("2026-12-01T11:00:00Z"));
    try {
      Flyway.configure().dataSource(datasource).schemas(schema).target("7").load().migrate();
      sql.update(
          "INSERT INTO "
              + schema
              + ".quests (id, title, description, created_at) VALUES (?, 'Legacy bell', 'Keep the old quest.', ?)",
          questId,
          startedAt);
      sql.update(
          "INSERT INTO "
              + schema
              + ".quest_attempts (id, quest_id, party_name, started_at, ended_at) VALUES (?, ?, 'Lantern Company', ?, ?)",
          attemptId,
          questId,
          startedAt,
          endedAt);
      sql.update(
          "INSERT INTO "
              + schema
              + ".quest_attempt_reports (attempt_id, outcome, account, recorded_at) VALUES (?, 'SUCCESS', 'The bell was silenced.', ?)",
          attemptId,
          endedAt);

      Flyway.configure().dataSource(datasource).schemas(schema).load().migrate();

      assertThat(
              sql.queryForObject(
                  "SELECT name FROM " + schema + ".guilds WHERE id = ?",
                  String.class,
                  UUID.fromString("00000000-0000-0000-0000-000000000001")))
          .isEqualTo("The Guild Board");
      assertThat(
              sql.queryForObject(
                  "SELECT title FROM " + schema + ".quests WHERE id = ?", String.class, questId))
          .isEqualTo("Legacy bell");
      assertThat(
              sql.queryForObject(
                  "SELECT party_name FROM " + schema + ".quest_attempts WHERE id = ?",
                  String.class,
                  attemptId))
          .isEqualTo("Lantern Company");
      assertThat(
              sql.queryForObject(
                  "SELECT account FROM " + schema + ".quest_attempt_reports WHERE attempt_id = ?",
                  String.class,
                  attemptId))
          .isEqualTo("The bell was silenced.");
    } finally {
      sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }
}
