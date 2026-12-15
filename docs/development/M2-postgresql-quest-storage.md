# M2 · PostgreSQL quest storage

**Status:** Implemented and locally verified; destination CI, independent newcomer verification and comprehensive scanning remain pending. JPA/Hibernate selected with the POD on 2026-12-14, replacing the proposed JDBC adapter. Owns GB-111 and the GB-110 concurrent HTTP claim scenario from the [backlog](../BACKLOG.md).

## Starting point and outcome

Implementation baseline: `9c6c577` (2026-12-14). Reviewed `QuestConfiguration`, `QuestService`, `QuestStore`, `InMemoryQuestStore`, the existing HTTP tests, and the [M1 verification evidence](M1-quest-board-api.md#verification-and-handoff--2026-12-08). At kickoff, `QuestConfiguration` wired the in-memory store. The local baseline has verified post, browse, detail, claim, and overlapping claims at the storage boundary.

Run PostgreSQL in Docker Compose and keep Spring Boot on the host through the Maven Wrapper or IntelliJ. Use Colima's Docker runtime on macOS. The Compose file should also work with Docker in CI. Prerequisites are JDK 25, the project wrapper, Docker CLI with Compose, and access to the selected container image and Maven artifacts. Confirm and record the exact PostgreSQL image tag, dependency versions, and runtime versions at implementation kickoff. [Technology guide](../TECHNOLOGY.md) · [Colima Docker runtime](https://colima.run/docs/runtimes/)

The running application uses PostgreSQL and preserves the [v1 HTTP contract](../DOMAIN-DESIGN.md#http-contract). Recheck GB-003, GB-004, GB-005, and GB-007 and reuse the GB-006 walkthrough for the new setup. The first database starts empty. Existing in-memory data is process-local and has no migration path in this milestone. Containerizing Spring Boot, production deployment, and additional quest features are outside scope.

## Ordered work and acceptance

| Order | Stories | Work | Verify |
| --- | --- | --- | --- |
| 1 | GB-111 | Add root `compose.yaml` with a pinned official PostgreSQL image, a named data volume mounted for that image, `pg_isready` health check, and configurable host port published on `127.0.0.1`. Supply local configuration through a documented example and keep local overrides out of version control. | A fresh copy starts a healthy database. Recreating the container without deleting the volume retains its data. |
| 2 | GB-111, GB-003, GB-007 | Add Spring Data JPA/Hibernate, the PostgreSQL driver, and the Flyway starter with PostgreSQL support. Add the first migration and wire a JPA `QuestStore` in `QuestConfiguration`. Implement posting and lookup as the first pairing slice. | Startup migrates a fresh database. A `201` response points to a detail route that returns the same quest, including `createdAt`, before and after restart. Startup with an unreachable database fails visibly. |
| 3 | GB-111, GB-004 | Implement the open board query with an explicit posting order. | An empty database returns `[]`. Two open quests with the same timestamp appear in posting order. Claimed quests are excluded and unsupported filters still return `400`. |
| 4 | GB-111, GB-005, GB-110 | Implement the atomic claim and exercise it with overlapping requests through the running HTTP server. | Two contenders receive one `200` and one `409`. The detail route identifies the winner and the quest leaves the open board. Unknown IDs, invalid inputs, and repeated claims retain their documented responses. |
| 5 | GB-111, GB-006 | Run the PostgreSQL acceptance suite locally and in destination CI. Update the README, architecture, technology guide, and domain guide to reflect the implemented setup and persistence behavior. Repeat the demo from a clean copy with an independent participant. | Record build, HTTP, restart, concurrency, and newcomer evidence. Report destination CI and local verification separately. |

## Storage design

- Keep `Quest`, `QuestService`, and the `QuestStore` contract in their current layers. Put persistence entities, mapping and transaction handling in `quest.adapter.storage`; keep domain records free of persistence annotations. Flyway owns schema changes; Hibernate validates them with open-in-view disabled. Keep the in-memory store available to fast tests. Configure test wiring explicitly so a missing database in the running app cannot silently select in-memory storage. [Architecture](../ARCHITECTURE.md) · [Java guidelines](../JAVA-GUIDELINES.md)
- Use a UUID primary key, an explicit posting sequence for `ORDER BY`, `timestamptz` for `createdAt`, and constraints for valid status and claiming-party combinations. Keep the posting sequence internal to the database adapter. Since PostgreSQL stores timestamps at microsecond precision, supply a microsecond UTC clock at composition so the `201` payload and later reads agree. Verify this round trip with a clock input that would otherwise produce nanoseconds. [PostgreSQL date and time types](https://www.postgresql.org/docs/current/datatype-datetime.html#DATATYPE-DATETIME-TABLE)
- Use a single transaction at Read Committed isolation for `claim`. Select the row by ID using JPA `PESSIMISTIC_WRITE` (`FOR UPDATE`), call `Quest.claim(partyName)`, and persist the resulting state before committing. A missing row follows the existing `404` mapping. A contender waiting on the lock then sees the committed claim and follows the existing `409` mapping. Keep the lock and update on the same transaction and test the path with independent HTTP requests. [PostgreSQL row locks](https://www.postgresql.org/docs/current/explicit-locking.html#LOCKING-ROWS)

## Verification commands

The [README](../../README.md#local-development) owns executable setup, Colima context selection, environment loading and lifecycle commands. The [technology guide](../TECHNOLOGY.md#colima-and-docker-compose-on-macos) owns installation and runtime troubleshooting. Use the README's dedicated integration database ending in `_it`, separate Compose project and port; the suite truncates quests and rejects a database name without that suffix.

From `app/`, with Java 25 selected:

```sh
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify
```

The first command needs no database. The second requires the isolated database's datasource variables and fails when the database is unavailable. GitHub Actions defines separate verification jobs for both paths.

## Acceptance scenarios

- **Contract regression.** Run the [HTTP acceptance flow](M1-quest-board-api.md#acceptance-demo) against PostgreSQL. Assert `201` and `Location`, generated ID and server time, open-list order, detail in both states, and the existing `400`, `404`, and `409` Problem Details codes. Verify rejected writes leave the stored state intact, including a repeat claim by the same party.
- **Concurrent HTTP claims.** Post a fresh quest and release two clients with different party names together using a bounded start gate. In the isolated integration database, hold a row lock from a test connection and use bounded waits for both requests to reach the lock before releasing it. Assert one `200` and one `409` with `quest_already_claimed`, then compare the winning response to a fresh detail read and check that the open board excludes the quest. Make this scenario repeatable without fixture reuse.
- **Restart and migration.** Post two quests and claim one. Record both IDs and responses. Stop Spring Boot, then run `docker compose down` and `docker compose up -d --wait db` from the same Compose project. Restart Spring Boot and verify both detail responses and the open board. Confirm Flyway accepts the migrated schema and there is no duplicate data. Reserve `docker compose down --volumes` for intentional deletion of the local database. [Docker volume lifecycle](https://docs.docker.com/engine/storage/volumes/)
- **Newcomer walkthrough.** From a fresh copy, have a participant follow the updated README to start PostgreSQL, run verification, and demo post, browse, detail, claim, conflict, and restart persistence. Capture any setup gaps and record the outcome separately from automated results.

## Evidence and handoff

Local verification on 2026-12-14:

| Gate | Status |
| --- | --- |
| Fast build | PASS: 18 tests, no failures or skips, with explicitly selected in-memory HTTP wiring and no datasource. |
| PostgreSQL suite | PASS: 16 integration tests, no failures or skips, in addition to the 18 fast tests. Inherits all HTTP contract checks, plus equal-timestamp posting order, microsecond round trip, database constraints, application restart, and three deterministic concurrent HTTP claim rounds. |
| Fresh migration and schema validation | PASS: Compose started a new PostgreSQL volume, Flyway applied the initial migration, and Hibernate validated the mapping. Subsequent application startups accepted migration version 1 without reapplying it. |
| HTTP and container restart | PASS: posted two quests and claimed one over HTTP; stopped the app, ran Compose down/up without deleting the volume, and restarted the packaged app. Both detail payloads, timestamps, winner and open-list membership persisted without duplication. |
| Unreachable database | PASS: packaged app against an unused local port exited nonzero with connection refused; no in-memory fallback. |
| Build model and dependencies | PASS: resolved effective POM and dependency tree. Boot 4.1.3, Hibernate 7.4.15.Final, Flyway core/PostgreSQL module 12.4.0, PostgreSQL JDBC 42.7.14, Surefire/Failsafe 3.5.6. PostgreSQL image `postgres:18.7`. |
| Runtime | Temurin 25.0.5.1+2-LTS, Maven 3.10.2 via Wrapper 3.3.4, Colima 0.8.1, Docker CLI 28.3.2, Compose 2.38.2. Verification used a temporary JDK 25; the host terminal initially selected Java 17. |
| Destination CI | Configured separate fast and PostgreSQL jobs; remote execution remains pending. |
| Independent onboarding and host checks | Pending: newcomer clean-checkout demo, IDE/JDK alignment and fresh assistant-host discovery. Local scripted verification does not close these gates. |
| Comprehensive dependency scanning | Pending. Limited official-source review described below does not establish complete transitive, plugin or container vulnerability coverage. |

The local PostgreSQL suite used a separate Compose project on port 55432 and a disposable `guild_board_it` database. Automated restart coverage lives in `PostgresRestartIT`; HTTP contract, ordering, constraints and bounded lock-wait coverage live in `QuestPostgresIT`. The latter verifies both HTTP transactions are waiting on a held row lock before release, then asserts one `200`, one `409`, the winning detail and removal from the open board.

The adapter uses `EntityManager` directly, with no extra repository abstraction. JPA entities stay separate from the domain, Flyway owns SQL schema changes, Hibernate validates it, and open-in-view is disabled. The domain, service and storage port retain their existing responsibilities. The running composition uses a microsecond UTC clock.

Build warnings reviewed: Spotless's existing library uses deprecated `Unsafe`; Boot's test support dynamically attaches the Byte Buddy agent. Both checks pass on the selected JDK; revisit when upgrading the formatter/test tools or when a JDK removes those capabilities. Maven plugin-prefix metadata requests to Flyway's contributed repositories returned HTTP 401, while required artifacts resolved and verification/effective-POM/dependency-tree goals succeeded. Local Compose execution used the installed `docker-compose` binary because Docker CLI plugin discovery was not configured; the technology guide documents registering that plugin for the standard `docker compose` commands. This is nonblocking for the verified build; investigate if dependency resolution fails or the repository behavior changes.

Limited advisory review checked the [Spring advisories index](https://spring.io/security/), [pgJDBC security notices](https://jdbc.postgresql.org/security/), and [PostgreSQL 18.7 release notes](https://www.postgresql.org/docs/release/18.7/). JDBC 42.7.14 includes the fixes listed for CVE-2026-107314 and CVE-2026-107315. Comprehensive scanning and full Spring/Hibernate/Flyway transitive advisory matching remain open; no clean-security claim is made from the build alone.

Next pairing objective: have the joining participant follow the README from a clean checkout, run both verification paths, demo persisted quests, and record setup gaps. Then capture the destination CI results and complete dependency scanning before closing all milestone gates.
