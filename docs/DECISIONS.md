# Decisions

| Decision | Options and rationale | Consequence |
| --- | --- | --- |
| **D01 · Project owns its build and instructions** | Keep project guidance and the build in one transferable folder. The folder carries all project guidance and build configuration. | Copy the complete folder with hidden files. Root-only assistant or CI configuration must be integrated at the destination if it is needed. See [transfer](AI-PAIRING.md#transfer-and-discovery). |
| **D02 · One Spring Boot web process with memory storage** | A CLI would skip HTTP practice. A durable store would add operational prerequisites before the first REST exercise. Use a single Spring Boot process and memory storage so the first team can focus on the API and tests. | Initial API baseline only; superseded for running storage by D06. Fast tests retain the in-memory adapter. |
| **D03 · Use the exercise's product name in the folder** | Preserve the name participants see on the POD and keep a single portable folder slug. An internal character codename would introduce another name with no contributor-facing purpose. | The folder is `the-guild-board`. Java Questline is the POD name. |
| **D04 · Hold the business implementation for the POD** | Define the baseline and give participants a working local starter. The POD implements the quest API. | Starter health and build checks have their own acceptance. The first release is complete only after the quest contract and newcomer demo pass. |
| **D05 · Version the quest HTTP contract** | Put the quest resource under `/api/v1` so callers can bind to a named contract. | Keep compatible additions within v1. Use a new version for breaking changes. |
| **D06 · Persist quests through a separate JPA adapter** | The POD selected JPA/Hibernate for relational mapping. Preserve the plain Java domain and storage port; put entities and transaction handling in the adapter. | PostgreSQL runs through Compose, with Colima as the macOS default. Flyway owns schema changes, Hibernate validates them, and claims hold a pessimistic row lock. |

## Episode 2

| Decision | Rationale | Consequence |
| --- | --- | --- |
| **D07 · One guild and registered party identity** | A stable ID supports exclusive membership and a party's history even when names coincide. One guild keeps issuer modeling small. | The guild is seeded. Parties own roster and rank. Claims and party stats refer to IDs. |
| **D08 · Version the registered-party workflow** | Requiring a party ID and completing a quest through resolution change accepted Phase 1 behavior. | v1 serves legacy quests and v2 serves guild quests. Both share one application and database. A migration preserves original records and never infers identity from names. |
| **D09 · Count gold from successful attempts** | The advertised prize can describe items as well as gold. A numeric offer gives the app a reliable basis for earnings. | Capture the gold offer on a v2 claim. Resolve a success once and sum successful attempts for earnings. A treasury and other income are outside the episode. |
| **D10 · Separate geographical catalog and stable identifiers** | A location has one parent region, a region has one continent; a settlement is a location type. This avoids redundant geographical fields and lets the catalog be delivered independently. | Guild and quest refer to stable location IDs; the original v1 region label is preserved. Seed the curated catalog with forward migrations. |
| **D11 · Reusable templates are not quests** | A reusable suggestion must not acquire claim state or change historical postings. | The template capability exposes a snapshot; quest posting copies the values and keeps optional provenance. Archiving prevents new publication only. |
| **D12 · Cancellation is terminal for guild quests** | Deleting a posting would discard history and permit accidental reuse. | Retain a cancelled posting and attempts. Use the same transaction coordination as claim and reject changes to closed or claimed quests. |

See the [Episode 2 design](EPISODE-2-DESIGN.md), [geography design](GEOGRAPHY-DESIGN.md), and [quest enhancement design](QUEST-ENHANCEMENTS-DESIGN.md) for the rules and scope.

See [technology](TECHNOLOGY.md) for tooling and [roadmap](ROADMAP.md) for milestone scope.
