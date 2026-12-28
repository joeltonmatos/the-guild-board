package org.javaquestline.guildboard.party.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles(value = "postgres-it", inheritProfiles = false)
class PartyPostgresIT extends PartyHttpTest {
  @Autowired private DataSource datasource;

  @BeforeEach
  void requireDisposableDatabase() {
    assertThat(
            new JdbcTemplate(datasource).queryForObject("SELECT current_database()", String.class))
        .as("integration tests require a dedicated database ending in _it")
        .endsWith("_it");
  }

  @Test
  void migratesFreshAndV9SchemasWithPartyTables() {
    var freshSchema = schemaName("party_fresh_");
    var upgradeSchema = schemaName("party_upgrade_");
    var sql = new JdbcTemplate(datasource);
    try {
      Flyway.configure().dataSource(datasource).schemas(freshSchema).load().migrate();
      Flyway.configure().dataSource(datasource).schemas(upgradeSchema).target("9").load().migrate();
      var adventurerId = UUID.randomUUID();
      sql.update(
          "INSERT INTO "
              + upgradeSchema
              + ".adventurers (id, guild_id, name, character_class) VALUES (?, ?, 'Mira', 'SCOUT')",
          adventurerId,
          UUID.fromString("00000000-0000-0000-0000-000000000001"));
      Flyway.configure().dataSource(datasource).schemas(upgradeSchema).load().migrate();

      assertThat(
              sql.queryForObject("SELECT to_regclass(?)", String.class, freshSchema + ".parties"))
          .isEqualTo(freshSchema + ".parties");
      assertThat(
              sql.queryForObject(
                  "SELECT to_regclass(?)", String.class, freshSchema + ".party_members"))
          .isEqualTo(freshSchema + ".party_members");
      assertThat(
              sql.queryForObject(
                  "SELECT name FROM " + upgradeSchema + ".adventurers WHERE id = ?",
                  String.class,
                  adventurerId))
          .isEqualTo("Mira");
      assertThat(
              sql.queryForObject(
                  "SELECT to_regclass(?)", String.class, upgradeSchema + ".party_members"))
          .isEqualTo(upgradeSchema + ".party_members");
    } finally {
      sql.execute("DROP SCHEMA IF EXISTS " + freshSchema + " CASCADE");
      sql.execute("DROP SCHEMA IF EXISTS " + upgradeSchema + " CASCADE");
    }
  }

  @Test
  void failedFoundingMembershipRollsBackPartyCreation() throws Exception {
    var founderId = registerAdventurer("Mira Ashwood", "SCOUT");
    var before =
        new JdbcTemplate(datasource).queryForObject("SELECT count(*) FROM parties", Long.class);
    var first = postParty("Lantern Company", founderId);
    assertThat(first.statusCode()).isEqualTo(201);

    problem(postParty("Second Company", founderId), 409, "adventurer_already_in_party");

    var sql = new JdbcTemplate(datasource);
    assertThat(sql.queryForObject("SELECT count(*) FROM parties", Long.class))
        .isEqualTo(before + 1);
    assertThat(
            sql.queryForObject(
                "SELECT count(*) FROM party_members WHERE adventurer_id = ?",
                Long.class,
                UUID.fromString(founderId)))
        .isEqualTo(1);
  }

  @RepeatedTest(3)
  void concurrentMembershipAcrossPartiesLeavesOneWinner() throws Exception {
    var firstParty =
        createParty("First " + UUID.randomUUID(), registerAdventurer("First Founder", "SCOUT"));
    var secondParty =
        createParty("Second " + UUID.randomUUID(), registerAdventurer("Second Founder", "FIGHTER"));
    var contenderId = registerAdventurer("Contested Member", "BARD");
    var firstPartyId = firstParty.get("id").asText();
    var secondPartyId = secondParty.get("id").asText();
    var start = new CountDownLatch(1);

    try (var requests = Executors.newFixedThreadPool(2)) {
      var first = requests.submit(() -> addWhenReleased(firstPartyId, contenderId, start));
      var second = requests.submit(() -> addWhenReleased(secondPartyId, contenderId, start));
      start.countDown();
      var responses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));

      assertThat(responses)
          .extracting(response -> response.statusCode())
          .containsExactlyInAnyOrder(200, 409);
      var conflict =
          responses.stream()
              .filter(response -> response.statusCode() == 409)
              .findFirst()
              .orElseThrow();
      assertThat(body(conflict).get("code").asText()).isEqualTo("adventurer_already_in_party");
      assertThat(
              new JdbcTemplate(datasource)
                  .queryForObject(
                      "SELECT count(*) FROM party_members WHERE adventurer_id = ?",
                      Long.class,
                      UUID.fromString(contenderId)))
          .isEqualTo(1);
    }
  }

  @Test
  void concurrentAdditionsDoNotExceedTheRosterLimit() throws Exception {
    var founderId = registerAdventurer("Founder", "SCOUT");
    var party = createParty("Last Slot Company", founderId);
    var partyId = party.get("id").asText();
    for (int i = 0; i < 3; i++) {
      assertThat(addMember(partyId, registerAdventurer("Member " + i, "SCOUT")).statusCode())
          .isEqualTo(200);
    }
    var firstCandidate = registerAdventurer("First Candidate", "FIGHTER");
    var secondCandidate = registerAdventurer("Second Candidate", "BARD");
    var start = new CountDownLatch(1);

    try (var requests = Executors.newFixedThreadPool(2)) {
      var first = requests.submit(() -> addWhenReleased(partyId, firstCandidate, start));
      var second = requests.submit(() -> addWhenReleased(partyId, secondCandidate, start));
      start.countDown();
      var responses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));

      assertThat(responses)
          .extracting(response -> response.statusCode())
          .containsExactlyInAnyOrder(200, 409);
      var conflict =
          responses.stream()
              .filter(response -> response.statusCode() == 409)
              .findFirst()
              .orElseThrow();
      assertThat(body(conflict).get("code").asText()).isEqualTo("party_roster_full");
      assertThat(
              new JdbcTemplate(datasource)
                  .queryForObject(
                      "SELECT count(*) FROM party_members WHERE party_id = ?",
                      Long.class,
                      UUID.fromString(partyId)))
          .isEqualTo(5);
    }
  }

  private java.net.http.HttpResponse<String> postParty(String name, String founderId)
      throws Exception {
    return post(
        "/api/v2/parties",
        "{\"name\":\"" + name + "\",\"founderAdventurerId\":\"" + founderId + "\"}");
  }

  private java.net.http.HttpResponse<String> addWhenReleased(
      String partyId, String adventurerId, CountDownLatch start) throws Exception {
    if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Race did not start");
    return addMember(partyId, adventurerId);
  }

  private String schemaName(String prefix) {
    return prefix + UUID.randomUUID().toString().replace("-", "");
  }
}
