# Architecture

**Scope:** Application structure and dependency rules. See [RESUME](RESUME.md) for implementation status.

The Guild Board is a modular monolith. One Spring Boot application and one Maven build contain business capabilities with explicit boundaries. The quest board is the first capability. An HTTP client reaches it over loopback. Use the same standalone Maven project in either repository. The runtime needs no external system.

```mermaid
flowchart LR
    Client["HTTP client"] --> Web["Quest HTTP adapter"]
    Web --> Use["Quest use cases"]
    Use --> Domain["Quest rules"]
    Use --> Store["In-memory quest store"]
```

| Responsibility | Design boundary |
| --- | --- |
| Quest domain | Owns the valid quest states and the decision to accept or reject a claim. Keep it plain Java. |
| Quest use cases | Coordinate posting, browsing, reading by ID, and claiming. Depend on domain types and a narrow storage contract for the operations actually needed. |
| Quest HTTP adapter | Validate and map JSON input. Expose the versioned quest contract and map application outcomes to HTTP and keep DTOs at the transport boundary. |
| In-memory quest store | Owns lookup, ordering and atomic per-quest updates. A claim's existence check, state decision and write happen within one storage operation. |
| Spring composition | Wires the implementation using constructor injection. The API and health check run in the same process. |

## Package layout

Use the application root package `org.javaquestline.guildboard`. Keep the Spring Boot entry point there and group business code by capability. These paths describe where each responsibility belongs when implemented.

| Package relative to the root | Owns | Dependency direction |
| --- | --- | --- |
| `quest.domain` | Quest state, behavior, and invariants | Plain Java |
| `quest.application` | Use cases and the storage port they require | Domain and application contracts |
| `quest.adapter.http` | Controllers, HTTP DTOs, validation, and response mapping | Application operations |
| `quest.adapter.storage` | In-memory implementation of the storage port | Application storage contract and domain values |
| Application root | Spring Boot startup and composition | Assembles the required components |

The application coordinates operations through the storage port. The storage adapter implements it, so the application never imports the concrete store. HTTP adapters use application operations and keep HTTP types at the boundary. If more capabilities join the application, they collaborate through explicit application entry points. Each capability owns its rules and data access, and dependencies between capabilities must remain acyclic. Create packages as they gain a responsibility. Organize tests by capability and boundary.

Use the [Java guidelines](JAVA-GUIDELINES.md) for implementation practices and the [HTTP guidelines](API-GUIDELINES.md) for transport conventions.

## Claim flow

1. The HTTP adapter validates the ID and party name.
2. The use case requests an atomic update for that quest. An unknown ID produces the missing-quest outcome.
3. For an existing quest, the domain accepts the transition from `OPEN` to `CLAIMED` or yields the already-claimed outcome. The storage adapter saves only an accepted state change.
4. The HTTP adapter returns `200`, `404` or `409` using the [contract](DOMAIN-DESIGN.md#http-contract).

The in-memory adapter uses immutable quest values in an insertion-ordered map. Synchronized storage operations apply the domain transition before replacing the current value. A single lock preserves order and consistent snapshots; it also serializes unrelated quest operations, which is sufficient for the local exercise. One process guarantees at most one successful claim per quest, including overlapping requests. Browsing is a read of current records and does not reserve a quest.

## Verification and operations

Use fast domain tests for the transition and HTTP tests for mapping, validation and the demo flow. Add a focused storage-boundary test if needed to guard atomic claims. Actuator health verifies startup wiring. It does not prove the quest flows. Keep service logs useful for local debugging and omit request bodies by default. The operating boundary is a single local instance.