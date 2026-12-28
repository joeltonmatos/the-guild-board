# Architecture

**Scope:** Application structure and dependency rules. See [RESUME](RESUME.md) for implementation status.

The Guild Board is a modular monolith. One Spring Boot application and one Maven build contain business capabilities with explicit boundaries. The quest board is the first capability. An HTTP client reaches it over loopback. Use the same standalone Maven project in either repository. The running app uses PostgreSQL through a JPA storage adapter. Compose owns the local database; Spring Boot runs on the host.

```mermaid
flowchart LR
    Client["HTTP client"] --> Web["Quest HTTP adapter"]
    Web --> Use["Quest use cases"]
    Use --> Domain["Quest rules"]
    Use --> Store["QuestStore port"]
    Store --> Jpa["JPA storage adapter"]
    Jpa --> Db[("PostgreSQL")]
```

| Responsibility | Design boundary |
| --- | --- |
| Quest domain | Owns quest state and attempt transitions, including when an attempt can be released or reported. Keep it plain Java. |
| Quest use cases | Coordinate posting, browsing, reading, editing, claiming, releasing and reporting. Depend on domain types and a narrow storage contract for the operations actually needed. |
| Quest HTTP adapter | Validate and map JSON input. Expose the versioned quest contract and map application outcomes to HTTP and keep DTOs at the transport boundary. |
| Quest storage adapter | Owns persistence mapping, lookup, ordering and atomic per-quest updates. A claim's existence check, state decision and write happen within one storage operation. |
| Spring composition | Wires the implementation using constructor injection. The API and health check run in the same process. |

## Package layout

Use the application root package `org.javaquestline.guildboard`. Keep the Spring Boot entry point there and group business code by capability. The quest paths below illustrate ownership; they are not a common location for other capabilities.

| Package relative to the root | Owns | Dependency direction |
| --- | --- | --- |
| `quest.domain` | Quest state, behavior, and invariants | Plain Java |
| `quest.application` | Use cases and the storage port they require | Domain and application contracts |
| `quest.adapter.http` | Controllers, HTTP DTOs, validation, and response mapping | Application operations |
| `quest.adapter.storage` | JPA entities, transactions, and mapping implementing the storage port; in-memory implementation for fast tests | Application storage contract and domain values |
| Application root | Spring Boot startup and composition | Assembles the required components |

Each capability owns its domain, use cases and adapters, including its persistence entities and mappings. For example, if a guild capability is introduced, it can have `guild.domain`, `guild.application` and `guild.adapter.storage` as those responsibilities become necessary. Create only the packages the capability needs; a capability does not need to copy every quest package. A storage adapter can gain a `jpa` subpackage when multiple implementations or its size make that useful. Organize tests by capability and boundary as well.

A capability's application coordinates operations through its own ports. Its adapters implement those ports; application code does not import concrete adapters. HTTP adapters call application operations and keep HTTP types at the boundary. Capabilities collaborate through explicit application entry points and contracts, with acyclic dependencies. Prefer referencing another capability by its identifier and requesting information through its public application interface when needed. Consider a cross-capability JPA relationship only for a concrete use case after assessing ownership, loading and transaction coupling.

Keep genuinely shared infrastructure or stable concepts in an explicitly named shared location only when multiple capabilities need the same responsibility and ownership is clear. Avoid a catch-all shared package or global domain, entity, repository or service folders that mix unrelated capabilities. A database, framework or similar-looking field alone does not make business code shared. Keep capability-specific rules and persistence mappings with their owner; extract shared code when a real shared need emerges.

Use the [Java guidelines](JAVA-GUIDELINES.md) for implementation practices and the [HTTP guidelines](API-GUIDELINES.md) for transport conventions.

## Registered guild and parties

The [guild quest design](EPISODE-2-DESIGN.md) adds separate ownership in the same application. The table describes the target boundaries.

| Capability | Owns | Collaboration |
| --- | --- | --- |
| `guild` | Guild identity, class catalog, and adventurer registrations | Exposes adventurer and guild identity through narrow application queries. |
| `party` | Roster membership, rank, and active capacity for registered parties | Resolves members through the guild contract. Serializes roster changes with claim admission for a party. |
| `quest` | Posting, board availability, attempts, reports, quest earnings, and posting lifecycle | Uses party application operations for admission and release. Reads geography and template contracts when those features are present. Exposes quest history and earnings by party ID. |
| `geography` | Continent, region, location, and curated geography data | Exposes location and parent-hierarchy queries; does not depend on guild, party or quest. |
| `questtemplate` | Reusable template content, discovery and archival | Exposes active template snapshots to quest posting; does not own quest creation or depend on quest. |

Keep capability dependencies acyclic. Preserve the name-based coordination path for v1. For guild claims, reuse the quest-first lock order, then serialize on registered-party identity. Evaluate deadline, capacity, rank, and roster after the relevant locks. Admission and attempt creation commit together. Releasing or resolving an attempt frees its party slot in the same transaction. The party capability may hold an active reservation by attempt ID to coordinate roster changes and capacity. Durable outcome and gold history remain owned by the quest capability.

Guild stores its home location ID and resolves settlement eligibility through geography. Quest stores its optional target location ID and template ID, referring to the owning modules through application contracts rather than their entities or repositories. Template publication copies suggested fields into the quest; history is never recomputed from template content. Geography and templates can be implemented independently. Coordinate forward Flyway migration numbers against the shared branch before merge; never alter an applied migration. See [geography](GEOGRAPHY-DESIGN.md) and [quest enhancements](QUEST-ENHANCEMENTS-DESIGN.md) for the domain boundaries.

## Claim flow

The v1 claim path starts with a party name.

1. The HTTP adapter validates the ID and party name.
2. The use case requests an atomic update for that quest. An unknown ID produces the missing-quest outcome.
3. For an existing quest, the domain accepts the transition from `OPEN` to `CLAIMED` or yields the already-claimed outcome. The storage adapter saves only an accepted state change.
4. The HTTP adapter returns `200`, `404` or `409` using the [contract](DOMAIN-DESIGN.md#http-contract).

The JPA adapter maps a separate persistence entity to the immutable domain record. Flyway owns schema creation and upgrades; Hibernate validates the result. An internal database sequence preserves posting order even when creation timestamps match or a quest is reopened. The active attempt supplies the quest’s claim state. Ended attempts and their reports remain attached to the original quest. The service uses microsecond UTC timestamps to match PostgreSQL precision.

Claim and release lock the quest row, then the party’s coordination row, in one Read Committed transaction. After waiting for both locks, claim samples the clock, checks the deadline and counts that party’s active attempts before inserting a new attempt. The party lock makes the count reliable when two requests target different quests. Editing and report creation use the quest row lock. A partial unique index enforces one active attempt per quest, and the report key enforces one report per attempt. Transaction completion happens before the HTTP response. Open-in-view is disabled; entity access stays inside the adapter.

The in-memory adapter remains available to explicitly configured fast tests. The running application's composition always requires PostgreSQL and cannot silently fall back.

## Verification and operations

Use fast domain tests for the transition and HTTP tests for mapping, validation and the demo flow. Add a focused storage-boundary test if needed to guard atomic claims. Actuator health verifies startup wiring. It does not prove the quest flows. Keep service logs useful for local debugging and omit request bodies by default. The operating boundary is a single local instance.
