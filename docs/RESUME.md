# Current state and handoff

**Phase 1 outcome:** The quest board is implemented through M4, with quest availability and editing locally verified for GB-105, GB-106, GB-107 and GB-113. Open quests can have a claim deadline and advertised prize. A party can hold three active attempts, and posting fields can be edited while no attempt is active.

**Current guild API:** `GET /api/v2/guild` returns the configured guild, `GET /api/v2/adventurer-classes` returns the stable 16-class catalog, and the API supports registering adventurers, ranked parties, guild quests, qualified party claims, release and party attempt history. The geography catalog provides continents, regions and locations, with the configured guild located in Thornhaven. Guild claims use stable party IDs; v1 remains name-based and isolated.

**Local verification (2026-12-31, GB-205–GB-207):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 66 regular tests and 63 PostgreSQL integration tests on the disposable `guild_board_m6_it` database (Compose project `guild-board-m6-it`, port 55433). Coverage includes V11/V12 mappings, V10 upgrade, v1 preservation, concurrent same-quest and last-party-slot claims, release after deadline, history, roster lock/unlock and persistence after restart.

**Bruno verification (2026-12-31):** Bruno CLI 4.4.0 passed 91 scenario requests and 115 tests against the local PostgreSQL app on port 18086. The six new standalone M6 requests passed: publication/list/detail/claim/release returned `201/200/200/200/200`, and party history returned `200`. Remote environments and destination CI were not called.

**Local verification (2026-12-15):** 23 fast tests, 28 PostgreSQL integration tests, and 45 Bruno scenario requests with 69 tests passed. Coverage includes upgrade and restart, expiration while waiting for a lock, the final capacity slot under contention, release, and edits competing with claims. See the [availability and editing evidence](development/M4-quest-availability-and-editing.md#verification-and-handoff).

**Earlier local verification (2026-12-22):** `./mvnw --batch-mode --no-transfer-progress clean verify` passed with 25 tests; the two focused guild HTTP contract tests also passed. PostgreSQL integration tests were not run at that point because `.env.postgres-it` had not yet been configured. They require a disposable database ending in `_it` and delete quest data in that database.

**Local verification (2026-12-23, GB-201):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 25 fast tests and 32 PostgreSQL integration tests. The disposable database verified fresh-schema migration, the V7 upgrade with existing quest/attempt/report data preserved, restart, and Phase 1 regression. The integration configuration was aligned to `guild_board_it`; the database was added without deleting the existing volume.

**Local verification (2026-12-23, GB-202):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 27 fast tests and 35 PostgreSQL integration tests. Migration V9, V7 upgrade preservation, invalid requests without database writes, and persistence across restart passed. Bruno CLI 4.4.0 passed 54 scenario requests and 78 checks; all four v2 registry standalone requests also returned expected statuses (200, 200, 201, 200).

**Local verification (2026-12-23, GB-203):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 31 fast tests and 45 PostgreSQL integration tests. Migration V10, fresh schema and V9 upgrade, atomic party/founder creation, restart persistence, unique membership and final-slot races passed. Bruno CLI 4.4.0 passed 66 scenario requests and 90 checks; the three standalone party requests returned 201, 200 and 204. The tests use the disposable `guild_board_it` database.

**Local verification (2026-12-23, GB-204):** `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` passed with 34 fast tests and 48 PostgreSQL integration tests. Ordered party reads, invalid-rank non-mutation, same-rank idempotency, and rank persistence after application restart passed. Bruno CLI 4.4.0 passed 70 scenario requests and 94 checks; standalone party reads and rank replacement returned `200`, and a follow-up read confirmed `SILVER`.

**M5-only scope check (2026-12-23):** After removing the out-of-scope guild-quest implementation, `./mvnw --batch-mode --no-transfer-progress clean verify` passed with 34 tests and formatting. PostgreSQL and Bruno were not rerun for this cleanup; the previous M5 acceptance results remain the recorded evidence.

**Pending checks:** Independent clean-checkout onboarding and demo, IDE/JDK alignment, fresh assistant-host discovery and comprehensive dependency scanning.

**Delivery handoff:** M5 and M6 implementation and local verification are complete. Destination CI, independent clean-checkout onboarding and the other pending checks below remain separate. Use the [business overview](OVERVIEW.md#how-the-quest-board-works) for current behavior and the [M6 contract](development/M6-qualified-quest-claims.md) for v2 routes and error codes.

**Onboarding follow-up:** Have the joining POD member follow the [contribution guide](../CONTRIBUTING.md) from a clean checkout, run both verification paths using a disposable integration database, demonstrate persistence after restart, and record any setup gaps in the storage plan. Capture destination CI and dependency-scan outcomes separately. Verify Java 25 in the terminal and in the IDE if one is used.

## Episode 2 handoff

M5 is merged into `main` at `13e8fbd`. The `verify` and `postgres` GitHub Actions jobs passed for that merge commit. The [M5 plan](development/M5-guild-registry-and-party-rosters.md) records local acceptance for GB-201–204. [GitHub Actions run](https://github.com/joeltonmatos/the-guild-board/actions/runs/52297244318)

M6 (GB-205–207) is implemented and locally verified on `feat/m6-qualified-quest-claims`; PR [#17](https://github.com/joeltonmatos/the-guild-board/pull/17) is open against `main`. The [M6 plan](development/M6-qualified-quest-claims.md) records its contract and verification. Outcomes and earnings (GB-208–210) remain outside M6 and are not implemented.

GB-211–215, the geography catalog, Vardheim seed and Thornhaven guild home, are included in `main` at `5c68cc1`. Their recorded local verification passed 34 fast tests, 51 PostgreSQL integration tests, and Bruno smoke/geography scenarios with 8 requests and 10 tests. The five Flyway migrations use UTC timestamps. See the [M8 development plan](development/M8-geography-and-location-catalog.md). GB-216 (quest location) remains open; its quest-posting prerequisite is implemented in M6 on the open PR but is not yet merged into `main`.

The [roadmap](ROADMAP.md) records milestone status, and the [backlog](BACKLOG.md) defines prerequisites. The [world reference](WORLD-REFERENCE.md) supplies curated geography data. Destination CI for M6 and the other pending checks above remain separate from local verification.
