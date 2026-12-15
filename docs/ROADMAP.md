# Guild Board roadmap

## Phase 1 · Quest board

Phase 1 is implemented through quest availability and editing. The application capabilities below are implemented and have local verification evidence. The [handoff](RESUME.md) tracks follow-up checks, including independent onboarding and destination CI. Each plan records its scope and evidence.

| Milestone                                                                               | Stories                                | Starting point                                     | Completion                                                                                                                                                                                             |
|-----------------------------------------------------------------------------------------|----------------------------------------|----------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [M0 · Local starter](development/M0-local-starter.md)                                   | GB-001, GB-002                         | JDK 25 and access to Maven artifacts.              | A clean copy runs the wrapper verification and loopback health check. Assistant discovery and CI have recorded results or pending reasons.                                                             |
| [M1 · Quest board API](development/M1-quest-board-api.md)                               | GB-003, GB-004, GB-005, GB-007, GB-006 | Verified local starter.                            | A participant can post, browse, read, and claim quests through the versioned API. The tests and demo show that a second party cannot take an existing claim.                                           |
| [M2 · PostgreSQL quest storage](development/M2-postgresql-quest-storage.md)             | GB-111, GB-110, GB-006                 | Existing quest HTTP contract and local Java build. | PostgreSQL preserves quests across restarts; the v1 HTTP contract passes and overlapping HTTP claims leave one winner locally and in destination CI, with independent newcomer evidence recorded.      |
| [M3 · Quest attempts and discovery](development/M3-quest-attempts-and-discovery.md)     | GB-102, GB-103, GB-101, GB-104         | PostgreSQL-backed quest API with atomic claims.    | Parties can list and release active claims, facilitators can filter the open board, and ended attempts can carry outcome reports. Verify upgrades, existing API behavior and concurrent writes.        |
| [M4 · Quest availability and editing](development/M4-quest-availability-and-editing.md) | GB-105, GB-106, GB-107, GB-113         | Quest attempts and discovery verified locally.     | Deadlines stop new claims, parties hold up to three active quests, posts can advertise a prize, and posting fields can be edited while no attempt is active. Verify the upgrade and concurrent writes. |

## Episode 2 · Guild quest management

**Planned.** A facilitator posts a quest on behalf of a guild. Adventurers form a ranked party, qualify for a claim, and record the expedition's outcome. Delivery starts from the PostgreSQL-backed Phase 1 application. See the [Episode 2 design](EPISODE-2-DESIGN.md) for scope, rules, and the end-to-end demo.

| Milestone | Stories | Starting point | Completion |
| --- | --- | --- | --- |
| [M5 · Guild registry and party rosters](development/M5-guild-registry-and-party-rosters.md) | GB-201, GB-202, GB-203, GB-204 | Phase 1 quest board and database | The guild can register adventurers and form and manage ranked parties. PostgreSQL upgrade checks preserve Phase 1 quests, attempts, and reports. |
| M6 · Qualified quest claims | GB-205, GB-206, GB-207 | Guild registry and parties | A guild quest can be posted with difficulty and gold. An eligible party can claim and release it by stable identity. Ineligible or competing requests leave the existing state intact. |
| M7 · Outcomes and party earnings | GB-208, GB-209, GB-210 | Qualified claims | An outcome resolves an attempt, success completes the quest, and the party's quest earnings count the promised gold once. A contributor can reproduce the full workflow. |

Prepare each milestone's implementation plan at kickoff against the actual code and schema. The [handoff](RESUME.md) records the active plan and observed evidence.
