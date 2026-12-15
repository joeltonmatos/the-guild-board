# Roadmap to the first release

Each plan defines its scope, work, and completion checks.

| Milestone | Stories | Starting point | Completion |
| --- | --- | --- | --- |
| [M0 · Local starter](development/M0-local-starter.md) | GB-001, GB-002 | JDK 25 and access to Maven artifacts. | A clean copy runs the wrapper verification and loopback health check. Assistant discovery and CI have recorded results or pending reasons. |
| [M1 · Quest board API](development/M1-quest-board-api.md) | GB-003, GB-004, GB-005, GB-007, GB-006 | Verified local starter. | A participant can post, browse, read, and claim quests through the versioned API. The tests and demo show that a second party cannot take an existing claim. |
| [M2 · PostgreSQL quest storage](development/M2-postgresql-quest-storage.md) | GB-111, GB-110, GB-006 | Existing quest HTTP contract and local Java build. | PostgreSQL preserves quests across restarts; the v1 HTTP contract passes and overlapping HTTP claims leave one winner locally and in destination CI, with independent newcomer evidence recorded. |
| [M3 · Quest attempts and discovery](development/M3-quest-attempts-and-discovery.md) | GB-102, GB-103, GB-101, GB-104 | PostgreSQL-backed quest API with atomic claims. | Parties can list and release active claims, facilitators can filter the open board, and ended attempts can carry outcome reports. Verify upgrades, existing API behavior and concurrent writes. |

See [RESUME](RESUME.md) for current status and verification evidence.
