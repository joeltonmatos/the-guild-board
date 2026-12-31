# Guild Board roadmap

## Phase 1 · Quest board

Phase 1 is implemented through quest availability and editing. The application capabilities below are implemented and have local verification evidence. The [handoff](RESUME.md) tracks follow-up checks, including independent onboarding and destination CI. Each plan records its scope and evidence. `Done` describes delivered implementation; outstanding acceptance checks are not claimed as passed.

| Milestone | Stories | Starting point | Completion | Status |
| --- | --- | --- | --- | --- |
| [M0 · Local starter](development/M0-local-starter.md)                                   | GB-001, GB-002                         | JDK 25 and access to Maven artifacts.              | A clean copy runs the wrapper verification and loopback health check. Assistant discovery and CI have recorded results or pending reasons.                                                             | Done |
| [M1 · Quest board API](development/M1-quest-board-api.md)                               | GB-003, GB-004, GB-005, GB-007, GB-006 | Verified local starter.                            | A participant can post, browse, read, and claim quests through the versioned API. The tests and demo show that a second party cannot take an existing claim.                                           | Done |
| [M2 · PostgreSQL quest storage](development/M2-postgresql-quest-storage.md)             | GB-111, GB-110, GB-006                 | Existing quest HTTP contract and local Java build. | PostgreSQL preserves quests across restarts; the v1 HTTP contract passes and overlapping HTTP claims leave one winner locally and in destination CI, with independent newcomer evidence recorded.      | Done |
| [M3 · Quest attempts and discovery](development/M3-quest-attempts-and-discovery.md)     | GB-102, GB-103, GB-101, GB-104         | PostgreSQL-backed quest API with atomic claims.    | Parties can list and release active claims, facilitators can filter the open board, and ended attempts can carry outcome reports. Verify upgrades, existing API behavior and concurrent writes.        | Done |
| [M4 · Quest availability and editing](development/M4-quest-availability-and-editing.md) | GB-105, GB-106, GB-107, GB-113         | Quest attempts and discovery verified locally.     | Deadlines stop new claims, parties hold up to three active quests, posts can advertise a prize, and posting fields can be edited while no attempt is active. Verify the upgrade and concurrent writes. | Done |

## Episode 2 · Guild quest management

**M5 is merged and verified on `main`; M6 is implemented and locally verified on this branch, with PR #17 open.** M8 geography work is in progress on `main`; outcome resolution and earnings and quest-template/lifecycle capabilities remain planned. The [guild quest design](EPISODE-2-DESIGN.md), [geography design](GEOGRAPHY-DESIGN.md), and [quest enhancement design](QUEST-ENHANCEMENTS-DESIGN.md) describe their respective scopes.

| Milestone | Stories | Starting point | Completion | Status |
| --- | --- | --- | --- | --- |
| [M5 · Guild registry and party rosters](development/M5-guild-registry-and-party-rosters.md) | GB-201, GB-202, GB-203, GB-204 | Phase 1 quest board and database | The guild can register adventurers and form and manage ranked parties. Upgrade checks preserve Phase 1 quests, attempts and reports. | Done |
| [M6 · Qualified quest claims](development/M6-qualified-quest-claims.md) | GB-205, GB-206, GB-207 | GB-201 for posting; GB-203 and GB-204 for claims | Guild quests can be published, discovered and claimed only by eligible registered parties. Release preserves history and frees capacity. PostgreSQL verifies atomic claims and v1 remains isolated. | Done |
| M7 · Outcomes and party earnings | GB-208, GB-209, GB-210 | Qualified claims and release | Resolution ends an attempt, success completes the quest, and the party's quest earnings count promised gold once. A contributor can reproduce the core workflow. | To do |
| [M8 · Geography and location catalog](development/M8-geography-and-location-catalog.md) | GB-211–216 | Phase 1 for catalog and seed. Guild home depends on GB-201 and the seed. Quest location depends on GB-205 and the location catalog. | The original world is automatically populated on a fresh or upgraded database. Continents, regions and locations can be browsed and maintained. The guild has a home settlement and located quests can be discovered by region. | In progress |
| M9 · Quest catalog and lifecycle enhancements | GB-217–223 | Phase 1 for templates; GB-205 for posting from templates, editing and cancellation; GB-206 and GB-208 for final lifecycle verification | Facilitators can maintain reusable templates, post independent quests from them, edit available postings and cancel open quests without losing history. Concurrent claims and closed quests are protected. | To do |

`To do`, `In progress` and `Done` describe delivery status. The backlog's story dependencies determine what is ready; milestone numbers identify delivery objectives, not a mandatory execution sequence. Independent stories in different milestones may proceed concurrently. M5 is merged; M6 implementation and local verification are recorded in the handoff, while its PR checks and independent onboarding remain pending.

Prepare or refresh the owning milestone plan at kickoff against the actual code and schema. Agree on cross-capability contracts before integration and follow the [migration naming proposal](TECHNOLOGY.md#proposed-migration-naming-for-parallel-development) when coordinating parallel schema changes. The [handoff](RESUME.md) records observed evidence and outstanding checks.
