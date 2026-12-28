# Current state and handoff

**Phase 1 outcome:** The quest board is implemented through M4, with quest availability and editing locally verified for GB-105, GB-106, GB-107 and GB-113. Open quests can have a claim deadline and advertised prize. A party can hold three active attempts, and posting fields can be edited while no attempt is active.

**Current guild API:** `GET /api/v2/guild` returns the configured guild, `GET /api/v2/adventurer-classes` returns the stable 16-class catalog, and the API supports registering and reading adventurers. It also supports forming and managing parties, including ordered roster reads and rank changes. Guild quest posting and claims remain planned work.

**Local verification (2026-12-15):** 23 fast tests, 28 PostgreSQL integration tests, and 45 Bruno scenario requests with 69 tests passed. Coverage includes upgrade and restart, expiration while waiting for a lock, the final capacity slot under contention, release, and edits competing with claims. See the [availability and editing evidence](development/M4-quest-availability-and-editing.md#verification-and-handoff).

**Earlier local verification (2026-12-22):** `./mvnw --batch-mode --no-transfer-progress clean verify` passed with 25 tests; the two focused guild HTTP contract tests also passed. PostgreSQL integration tests were not run at that point because `.env.postgres-it` had not yet been configured. They require a disposable database ending in `_it` and delete quest data in that database.

**Local verification (2026-12-23, GB-201):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 25 fast tests and 32 PostgreSQL integration tests. The disposable database verified fresh-schema migration, the V7 upgrade with existing quest/attempt/report data preserved, restart, and Phase 1 regression. The integration configuration was aligned to `guild_board_it`; the database was added without deleting the existing volume.

**Local verification (2026-12-23, GB-202):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 27 fast tests and 35 PostgreSQL integration tests. Migration V9, V7 upgrade preservation, invalid requests without database writes, and persistence across restart passed. Bruno CLI 4.4.0 passed 54 scenario requests and 78 checks; all four v2 registry standalone requests also returned expected statuses (200, 200, 201, 200).

**Local verification (2026-12-23, GB-203):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 31 fast tests and 45 PostgreSQL integration tests. Migration V10, fresh schema and V9 upgrade, atomic party/founder creation, restart persistence, unique membership and final-slot races passed. Bruno CLI 4.4.0 passed 66 scenario requests and 90 checks; the three standalone party requests returned 201, 200 and 204. The tests use the disposable `guild_board_it` database.

**Local verification (2026-12-23, GB-204):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 34 fast tests and 48 PostgreSQL integration tests. Ordered party reads, invalid-rank non-mutation, same-rank idempotency, and rank persistence after application restart passed. Bruno CLI 4.4.0 passed 70 scenario requests and 94 checks; standalone party reads and rank replacement returned `200`, and a follow-up read confirmed `SILVER`. Destination CI remains pending.

**M5-only scope check (2026-12-23):** After removing the out-of-scope guild-quest implementation, `./mvnw --batch-mode --no-transfer-progress clean verify` passed with 34 tests and formatting. PostgreSQL and Bruno were not rerun for this cleanup; the previous M5 acceptance results remain the recorded evidence.

**Pending checks:** Destination CI, independent clean-checkout onboarding and demo, IDE/JDK alignment, fresh assistant-host discovery and comprehensive dependency scanning.

**Delivery handoff:** The first quest-board delivery is complete through availability and editing. Run the availability workflow with the POD and record destination PR checks. Use the [business overview](OVERVIEW.md#how-the-quest-board-works) for the current quest flow.

**Onboarding follow-up:** Have the joining POD member follow the [contribution guide](../CONTRIBUTING.md) from a clean checkout, run both verification paths using a disposable integration database, demonstrate persistence after restart, and record any setup gaps in the storage plan. Capture destination CI and dependency-scan outcomes separately. Verify Java 25 in the terminal and in the IDE if one is used.

## Episode 2 handoff

**Status:** M5 completed locally. [M5 guild registry and party rosters](development/M5-guild-registry-and-party-rosters.md) records GB-201 through GB-204 and their verification. Guild quest posting and qualified claims remain planned for M6; start that milestone only when it is in scope. Destination CI and the other pending checks above remain separate from local verification.

Independent planned work is available in [geography](GEOGRAPHY-DESIGN.md) (GB-211 onward) and [quest catalog enhancements](QUEST-ENHANCEMENTS-DESIGN.md) (GB-217 onward). The [roadmap](ROADMAP.md) records milestone status and the [backlog](BACKLOG.md) defines prerequisites. Coordinate overlapping contracts and database migrations before starting a story. The [world reference](WORLD-REFERENCE.md) supplies the curated geography data. No implementation or verification results for these new capabilities are recorded yet; Phase 1 and M5 evidence and pending checks above remain applicable.
