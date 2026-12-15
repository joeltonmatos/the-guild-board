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
    sql.execute("TRUNCATE quest_attempt_reports, quest_attempts, quests RESTART IDENTITY");
  }

  @Test
  void ordersEqualTimestampsAndRoundTripsMicrosecondTime() {
    assertThat(store.findOpen()).isEmpty();
    var clock =
        Clock.tick(
            Clock.fixed(Instant.parse("2026-12-14T12:00:00.123456789Z"), ZoneOffset.UTC),
            Duration.ofNanos(1000));
    var posting = new QuestService(store, clock, UUID::randomUUID);
    var first = posting.post("First", "Posted first.");
    var second = posting.post("Second", "Posted second.");
    assertThat(first.createdAt()).isEqualTo(Instant.parse("2026-12-14T12:00:00.123456Z"));
    assertThat(store.findById(first.id())).contains(first);
    assertThat(store.findOpen()).containsExactly(first, second);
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
        assertThat(store.findOpen()).isEmpty();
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
