# Current state and handoff

**Current outcome:** M3 quest attempts and discovery is implemented and locally verified for GB-102, GB-103, GB-101 and GB-104. Parties can list active claims and release an attempt, then report the ended attempt even if another party has reclaimed the quest. The open board supports region and difficulty filters.

**Local verification (2026-12-15):** 20 fast tests and 21 PostgreSQL integration tests passed. Verified upgrade from an existing claim, migration of a fresh database, persisted reports after restart, and overlapping claims, releases and reports. See the [quest attempts plan](development/M3-quest-attempts-and-discovery.md#verification-and-handoff) and the [storage baseline evidence](development/M2-postgresql-quest-storage.md#evidence-and-handoff).

**Pending checks:** Destination CI, independent clean-checkout onboarding and demo, IDE/JDK alignment, fresh assistant-host discovery and comprehensive dependency scanning.

**Next contribution:** Walk through the new attempt flow with the POD, record the destination PR checks and select the next challenge from the [backlog](BACKLOG.md).

**Onboarding follow-up:** Have the joining POD member follow the [contribution guide](../CONTRIBUTING.md) from a clean checkout, run both verification paths using a disposable integration database, demonstrate persistence after restart, and record any setup gaps in the storage plan. Capture destination CI and dependency-scan outcomes separately. Verify Java 25 in the terminal and in the IDE if one is used.
