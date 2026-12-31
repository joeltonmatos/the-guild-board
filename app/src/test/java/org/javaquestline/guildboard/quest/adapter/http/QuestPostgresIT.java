package org.javaquestline.guildboard.quest.adapter.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.*;
import java.sql.Connection;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sql.DataSource;
import org.javaquestline.guildboard.quest.application.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles(value = "postgres-it", inheritProfiles = false)
class QuestPostgresIT extends QuestHttpTest {
  @Autowired DataSource datasource;
  @Autowired QuestStore store;
  @Autowired QuestService service;
  @org.springframework.boot.test.web.server.LocalServerPort int serverPort;

  @BeforeEach
  void emptyDedicatedDatabase() {
    var sql = new JdbcTemplate(datasource);
    assertThat(sql.queryForObject("SELECT current_database()", String.class))
        .as("integration tests require a dedicated database ending in _it")
        .endsWith("_it");
    sql.execute(
        "TRUNCATE party_quest_reservations, quest_attempt_reports, quest_attempts, quests, quest_party_claim_locks RESTART IDENTITY");
  }

  @Test
  void ordersEqualTimestampsAndRoundTripsMicrosecondTime() {
    assertThat(service.browseOpen()).isEmpty();
    var clock =
        Clock.tick(
            Clock.fixed(Instant.parse("2026-12-14T12:00:00.123456789Z"), ZoneOffset.UTC),
            Duration.ofNanos(1000));
    var posting = new QuestService(store, clock, UUID::randomUUID);
    var first = posting.post("First", "Posted first.");
    var second = posting.post("Second", "Posted second.");
    assertThat(first.createdAt()).isEqualTo(Instant.parse("2026-12-14T12:00:00.123456Z"));
    assertThat(store.findById(first.id())).contains(first);
    assertThat(service.browseOpen()).containsExactly(first, second);
  }

  @Test
  void databaseRejectsTwoActiveAttemptsForOneQuest() {
    var quest = service.post("Constrained quest", "Retain a valid state.");
    var claimed = service.claim(quest.id(), "Lantern Company");
    var sql = new JdbcTemplate(datasource);
    assertThatThrownBy(
            () ->
                sql.update(
                    "INSERT INTO quest_attempts (id, quest_id, party_name) VALUES (?, ?, ?)",
                    UUID.randomUUID(),
                    quest.id(),
                    "Another party"))
        .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    assertThat(store.findById(quest.id())).contains(claimed);
  }

  @Test
  void upgradesAnExistingClaimWithoutInventingItsStartTime() {
    var schema = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
    var sql = new JdbcTemplate(datasource);
    try {
      org.flywaydb.core.Flyway.configure()
          .dataSource(datasource)
          .schemas(schema)
          .target("1")
          .load()
          .migrate();
      var id = UUID.randomUUID();
      sql.update(
          "INSERT INTO "
              + schema
              + ".quests (id, title, description, created_at, status, claimed_by) VALUES (?, 'Bell', 'Ring it', now(), 'CLAIMED', 'Lantern Company')",
          id);
      org.flywaydb.core.Flyway.configure().dataSource(datasource).schemas(schema).load().migrate();
      assertThat(
              sql.queryForObject(
                  "SELECT workflow FROM " + schema + ".quests WHERE id = ?", String.class, id))
          .isEqualTo("LEGACY");
      var attempt =
          sql.queryForMap(
              "SELECT id, party_name, started_at, ended_at FROM "
                  + schema
                  + ".quest_attempts WHERE quest_id = ?",
              id);
      assertThat(attempt.get("id")).isInstanceOf(UUID.class);
      assertThat(attempt.get("party_name")).isEqualTo("Lantern Company");
      assertThat(attempt.get("started_at")).isNull();
      assertThat(attempt.get("ended_at")).isNull();
    } finally {
      sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }

  @Test
  void upgradesVersionTenQuestRowsAsLegacyGuildBoardRecords() {
    var schema = "upgrade_v10_" + UUID.randomUUID().toString().replace("-", "");
    var sql = new JdbcTemplate(datasource);
    try {
      org.flywaydb.core.Flyway.configure()
          .dataSource(datasource)
          .schemas(schema)
          .target("10")
          .load()
          .migrate();
      var id = UUID.randomUUID();
      sql.update(
          "INSERT INTO "
              + schema
              + ".quests (id, title, description, created_at) VALUES (?, 'Old quest', 'Keep its data', now())",
          id);

      org.flywaydb.core.Flyway.configure().dataSource(datasource).schemas(schema).load().migrate();

      assertThat(
              sql.queryForObject(
                  "SELECT workflow FROM " + schema + ".quests WHERE id = ?", String.class, id))
          .isEqualTo("LEGACY");
      assertThat(
              sql.queryForObject(
                  "SELECT issuer_guild_id FROM " + schema + ".quests WHERE id = ?", UUID.class, id))
          .isNull();
      assertThat(
              sql.queryForObject(
                  "SELECT reward_gold FROM " + schema + ".quests WHERE id = ?", Integer.class, id))
          .isNull();
      assertThat(
              sql.queryForObject(
                  "SELECT title FROM " + schema + ".quests WHERE id = ?", String.class, id))
          .isEqualTo("Old quest");
    } finally {
      sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }

  @RepeatedTest(3)
  void overlappingHttpClaimsWaitForTheRowAndKeepOneWinner() throws Exception {
    var quest = service.post("Contested quest", "Two parties arrive together.");
    var sql = new JdbcTemplate(datasource);
    try (var lock = datasource.getConnection();
        var clients = Executors.newFixedThreadPool(2);
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
      lock.setAutoCommit(false);
      try {
        holdQuest(lock, quest.id());
        var start = new CountDownLatch(1);
        var first = clients.submit(() -> claim(http, quest.id(), "Lantern Company", start));
        var second = clients.submit(() -> claim(http, quest.id(), "Stonebridge Circle", start));
        start.countDown();
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        int waiting = 0;
        while (System.nanoTime() < deadline) {
          waiting =
              sql.queryForObject(
                  "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database() AND wait_event_type = 'Lock' AND query ILIKE '%quests%'",
                  Integer.class);
          if (waiting >= 2) break;
          Thread.sleep(25);
        }
        assertThat(waiting)
            .as("both independent HTTP transactions reached the held row lock")
            .isGreaterThanOrEqualTo(2);
        lock.commit();
        var responses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        assertThat(responses)
            .extracting(HttpResponse::statusCode)
            .containsExactlyInAnyOrder(200, 409);
        var winner =
            responses.stream().filter(r -> r.statusCode() == 200).findFirst().orElseThrow();
        var loser = responses.stream().filter(r -> r.statusCode() == 409).findFirst().orElseThrow();
        assertThat(loser.body()).contains("quest_already_claimed");
        var detail =
            http.send(
                HttpRequest.newBuilder(URI.create(base() + "/" + quest.id()))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(detail.statusCode()).isEqualTo(200);
        assertThat(detail.body()).isEqualTo(winner.body());
        assertThat(service.browseOpen()).isEmpty();
      } finally {
        lock.rollback();
      }
    }
  }

  @Test
  void overlappingReleaseAndClaimKeepConsistentAttemptState() throws Exception {
    var id = service.post("Changing hands", "Release and claim at the same time.").id();
    var first = service.claim(id, "Lantern Company").activeAttempt();
    var results =
        race(
            () -> service.release(id, first.id()),
            () -> {
              try {
                return service.claim(id, "Stonebridge Circle");
              } catch (org.javaquestline.guildboard.quest.domain.QuestAlreadyClaimed exception) {
                return null;
              }
            });
    assertThat(results.getFirst().activeAttempt()).isNull();
    var current = service.read(id);
    if (results.getLast() == null) {
      assertThat(current.activeAttempt()).isNull();
    } else {
      assertThat(current).isEqualTo(results.getLast());
      assertThat(current.activeAttempt().id()).isNotEqualTo(first.id());
    }
    assertThatThrownBy(() -> service.release(id, first.id()))
        .isInstanceOf(org.javaquestline.guildboard.quest.domain.QuestHistoryException.class);
    assertThat(service.read(id)).isEqualTo(current);
  }

  @Test
  void overlappingReportsKeepOneResult() throws Exception {
    var id = service.post("One report", "Competing accounts.").id();
    var attempt = service.claim(id, "Lantern Company").activeAttempt().id();
    service.release(id, attempt);
    var statuses =
        race(
            () -> submitReport(id, attempt, "First account"),
            () -> submitReport(id, attempt, "Second account"));
    assertThat(statuses).containsExactlyInAnyOrder(201, 409);
    var saved = service.readReport(id, attempt);
    assertThat(saved.account()).isIn("First account", "Second account");
  }

  @Test
  void simultaneousClaimsForTwoQuestsCompeteForOnePartySlot() throws Exception {
    var party = "Race Party";
    for (int i = 0; i < 2; i++) service.claim(service.post("Held quest", "Use a slot").id(), party);
    var a = service.post("Candidate A", "One slot left").id();
    var b = service.post("Candidate B", "One slot left").id();
    var input = "{\"partyName\":\"Race Party\"}";
    var results =
        race(
            () -> send("POST", "/" + a + "/claim", input),
            () -> send("POST", "/" + b + "/claim", input));
    assertThat(results).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(200, 409);
    assertThat(results.stream().filter(r -> r.statusCode() == 409).findFirst().orElseThrow().body())
        .contains("party_quest_limit_reached");
    assertThat(service.browseClaimed(party)).hasSize(3);
    var other = service.read(a).activeAttempt() == null ? a : b;
    assertThat(service.claim(other, "Independent Party").claimedBy())
        .isEqualTo("Independent Party");
  }

  @Test
  void editAndClaimSerializeOnTheQuestRow() throws Exception {
    var id = service.post("Before", "Editable until claimed").id();
    var results =
        race(
            () -> send("PATCH", "/" + id, "{\"title\":\"After\"}"),
            () -> send("POST", "/" + id + "/claim", "{\"partyName\":\"Race Editors\"}"));
    assertThat(results.getLast().statusCode()).isEqualTo(200);
    assertThat(results.getFirst().statusCode()).isIn(200, 409);
    if (results.getFirst().statusCode() == 200) {
      assertThat(results.getLast().body()).contains("After");
      assertThat(service.read(id).title()).isEqualTo("After");
    } else {
      assertThat(results.getFirst().body()).contains("quest_not_editable");
      assertThat(service.read(id).title()).isEqualTo("Before");
    }
  }

  @Test
  void aClaimWaitingForItsLockUsesTheDeadlineAtTheDecision() throws Exception {
    var before = Instant.parse("2026-12-14T12:00:00Z");
    var deadline = before.plusSeconds(1);
    var time = new java.util.concurrent.atomic.AtomicReference<>(before);
    var clock =
        new Clock() {
          @Override
          public ZoneId getZone() {
            return ZoneOffset.UTC;
          }

          @Override
          public Clock withZone(ZoneId zone) {
            return Clock.fixed(time.get(), zone);
          }

          @Override
          public Instant instant() {
            return time.get();
          }
        };
    var timed = new QuestService(store, clock, UUID::randomUUID);
    var id = timed.post("Closing", "Claim before the bell", null, null, deadline, null).id();
    var sql = new JdbcTemplate(datasource);
    try (var executor = Executors.newVirtualThreadPerTaskExecutor();
        var lock = datasource.getConnection()) {
      lock.setAutoCommit(false);
      try {
        holdQuest(lock, id);
        var claim =
            executor.submit(
                () ->
                    org.assertj.core.api.Assertions.catchThrowable(
                        () -> timed.claim(id, "Waiting Party")));
        var limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (sql.queryForObject(
                "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database() AND wait_event_type = 'Lock' AND query ILIKE '%quests%'",
                Integer.class)
            == 0) {
          if (System.nanoTime() >= limit)
            throw new TimeoutException("Claim did not reach the quest lock");
          Thread.sleep(25);
        }
        time.set(deadline);
        lock.commit();
        assertThat(claim.get(5, TimeUnit.SECONDS))
            .isInstanceOfSatisfying(
                org.javaquestline.guildboard.quest.domain.QuestAvailabilityException.class,
                e ->
                    assertThat(e.reason())
                        .isEqualTo(
                            org.javaquestline.guildboard.quest.domain.QuestAvailabilityException
                                .Reason.EXPIRED));
        assertThat(timed.browseOpen()).isEmpty();
        assertThat(timed.read(id).activeAttempt()).isNull();
        assertThat(send("PATCH", "/" + id, "{\"claimDeadline\":null}").statusCode()).isEqualTo(200);
        assertThat(timed.browseOpen())
            .extracting(org.javaquestline.guildboard.quest.domain.Quest::id)
            .containsExactly(id);
      } finally {
        lock.rollback();
      }
    }
  }

  @Test
  void legacyPartiesAboveCapacityKeepTheirClaimsUntilTheyReleaseThem() {
    var party = "Legacy Party";
    var sql = new JdbcTemplate(datasource);
    var held = new ArrayList<org.javaquestline.guildboard.quest.domain.Quest>();
    for (int i = 0; i < 4; i++) {
      var quest = service.post("Legacy quest", "Claimed before the limit");
      sql.update(
          "INSERT INTO quest_attempts (id, quest_id, party_name) VALUES (?, ?, ?)",
          UUID.randomUUID(),
          quest.id(),
          party);
      held.add(service.read(quest.id()));
    }
    var candidate = service.post("Candidate", "Wait for a free slot");
    assertThat(service.browseClaimed(party)).containsExactlyElementsOf(held);
    for (int i = 0; i < 2; i++) {
      assertThatThrownBy(() -> service.claim(candidate.id(), party))
          .isInstanceOfSatisfying(
              org.javaquestline.guildboard.quest.domain.QuestAvailabilityException.class,
              e ->
                  assertThat(e.reason())
                      .isEqualTo(
                          org.javaquestline.guildboard.quest.domain.QuestAvailabilityException
                              .Reason.PARTY_LIMIT));
      var quest = held.get(i);
      service.release(quest.id(), quest.activeAttempt().id());
    }
    assertThat(service.claim(candidate.id(), party).claimedBy()).isEqualTo(party);
    assertThat(service.browseClaimed(party)).hasSize(3);
  }

  @Test
  void upgradesAnM3QuestAndItsAttemptReportWithOptionalFieldsAbsent() {
    var schema = "m4_upgrade_" + UUID.randomUUID().toString().replace("-", "");
    var sql = new JdbcTemplate(datasource);
    try {
      org.flywaydb.core.Flyway.configure()
          .dataSource(datasource)
          .schemas(schema)
          .target("4")
          .load()
          .migrate();
      var id = UUID.randomUUID();
      var attempt = UUID.randomUUID();
      sql.update(
          "INSERT INTO "
              + schema
              + ".quests (id, title, description, created_at, region, difficulty) VALUES (?, 'Bell', 'Ring it', now(), 'Marsh', 'HARD')",
          id);
      sql.update(
          "INSERT INTO "
              + schema
              + ".quest_attempts (id, quest_id, party_name, started_at, ended_at) VALUES (?, ?, 'Mapmakers', now(), now())",
          attempt,
          id);
      sql.update(
          "INSERT INTO "
              + schema
              + ".quest_attempt_reports (attempt_id, outcome, account, recorded_at) VALUES (?, 'SUCCESS', 'Rang the bell', now())",
          attempt);
      org.flywaydb.core.Flyway.configure().dataSource(datasource).schemas(schema).load().migrate();
      var posting =
          sql.queryForMap(
              "SELECT claim_deadline, prize, region, difficulty FROM "
                  + schema
                  + ".quests WHERE id = ?",
              id);
      assertThat(posting.get("claim_deadline")).isNull();
      assertThat(posting.get("prize")).isNull();
      assertThat(posting.get("region")).isEqualTo("Marsh");
      assertThat(posting.get("difficulty")).isEqualTo("HARD");
      assertThat(
              sql.queryForObject(
                  "SELECT account FROM " + schema + ".quest_attempt_reports WHERE attempt_id = ?",
                  String.class,
                  attempt))
          .isEqualTo("Rang the bell");
    } finally {
      sql.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
    }
  }

  private int submitReport(UUID id, UUID attempt, String account) throws Exception {
    try (var http = HttpClient.newHttpClient()) {
      var request =
          HttpRequest.newBuilder(URI.create(base() + "/" + id + "/attempts/" + attempt + "/report"))
              .timeout(Duration.ofSeconds(10))
              .header("Content-Type", "application/json")
              .POST(
                  HttpRequest.BodyPublishers.ofString(
                      "{\"outcome\":\"SUCCESS\",\"account\":\"" + account + "\"}"))
              .build();
      var response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() == 409) assertThat(response.body()).contains("quest_report_exists");
      return response.statusCode();
    }
  }

  private <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
    var ready = new CountDownLatch(2);
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      var a = executor.submit(() -> startTogether(first, ready));
      var b = executor.submit(() -> startTogether(second, ready));
      return Arrays.asList(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
    }
  }

  private <T> T startTogether(Callable<T> action, CountDownLatch ready) throws Exception {
    ready.countDown();
    if (!ready.await(5, TimeUnit.SECONDS)) throw new TimeoutException("Race did not start");
    return action.call();
  }

  private void holdQuest(Connection connection, UUID id) throws Exception {
    try (var statement =
        connection.prepareStatement("SELECT id FROM quests WHERE id = ? FOR UPDATE")) {
      statement.setObject(1, id);
      statement.setQueryTimeout(5);
      try (var rows = statement.executeQuery()) {
        assertThat(rows.next()).isTrue();
      }
    }
  }

  private HttpResponse<String> claim(HttpClient client, UUID id, String party, CountDownLatch gate)
      throws Exception {
    if (!gate.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start gate timed out");
    return client.send(
        HttpRequest.newBuilder(URI.create(base() + "/" + id + "/claim"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"partyName\":\"" + party + "\"}"))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private String base() {
    return "http://127.0.0.1:" + serverPort + "/api/v1/quests";
  }
}
