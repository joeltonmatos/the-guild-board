# Geography and location catalog

## Purpose and scope

The catalog gives the guild and its quests a coherent setting. Participants can register, read, browse and maintain continents, regions and locations independently of the party workflow. A curated original dataset provides consistent examples for each clean database; its content is defined in the [Vardheim world reference](WORLD-REFERENCE.md). Guild and quest integration uses location IDs. The [roadmap](ROADMAP.md) and [backlog](BACKLOG.md#geography-and-location-catalog) track the work.

There is no map editor, distance or travel simulation, kingdom hierarchy, creature catalog, procedural generation, deletion, or multi-guild administration in this capability.

## Domain

```mermaid
erDiagram
    CONTINENT ||--o{ REGION : contains
    REGION ||--o{ LOCATION : contains
    LOCATION o|--o{ GUILD : hosts
    LOCATION o|--o{ QUEST : situates
```

Each region has exactly one continent and each location exactly one region. A location is a named place, including both settlements and non-settlements. No separate city or kingdom entity is needed. A configured guild has one home settlement once its integration is delivered; a guild quest may have no target location. Guild and quest do not duplicate region or continent IDs. All identifiers are server-generated UUIDs for user creation and stable, preassigned UUIDs for curated seed records.

| Entity | Fields |
| --- | --- |
| Continent | `id`, `code`, `name`, `description` |
| Region | `id`, `code`, `continentId`, `name`, `description`, `terrain`, `climate`, `tags` |
| Location | `id`, `code`, `regionId`, `name`, `type`, `description`, `tags` |

Codes are globally unique within each resource type, immutable lowercase hyphenated identifiers of 1–80 characters. Names can repeat and are 1–80 characters after trimming. Descriptions are 1–2,000 characters. Tags are optional distinct lowercase hyphenated labels (up to ten, each up to 40 characters); normalize and order them consistently. Parent IDs and codes are immutable in this scope; edits affect descriptive information and classification. Validate parent existence before creation; use foreign keys and uniqueness constraints as a backstop. Never translate a legacy region name into a location ID automatically.

| Classification | Stable codes |
| --- | --- |
| Terrain | PLAINS, FOREST, MOUNTAINS, TUNDRA, WETLANDS, DESERT, COASTLANDS, HIGHLANDS |
| Climate | COLD, TEMPERATE, ARID, TROPICAL |
| Location type | CITY, TOWN, VILLAGE, FORTRESS, RUINS, CAVE, WILDERNESS, LANDMARK |

CITY, TOWN and VILLAGE are valid guild settlements. Treat location type as immutable for this delivery to protect the settlement invariant. Terrain and climate are descriptive, not automatic quest difficulty or encounter rules.

## HTTP surface

Use the [API guidelines](API-GUIDELINES.md), plain Java domain rules, and separate HTTP DTOs. Creation returns 201 with Location; reads and partial edits return 200. An unknown ID or parent returns 404; malformed IDs, invalid classification, invalid fields or an empty patch return 400; duplicate codes return 409. The [catalog HTTP contract](development/M8-geography-and-location-catalog.md#catalog-http-contract) specifies field and filter validation and problem codes.

| Resource | Create | List | Detail and descriptive edit |
| --- | --- | --- | --- |
| Continents | POST /api/v2/continents | GET /api/v2/continents | GET, PATCH /api/v2/continents/{id} |
| Regions | POST /api/v2/regions | GET /api/v2/regions?continentId={id}&terrain={code} | GET, PATCH /api/v2/regions/{id} |
| Locations | POST /api/v2/locations | GET /api/v2/locations?regionId={id}&type={code} | GET, PATCH /api/v2/locations/{id} |

Filters are optional and combine with AND; results sort by code, with an empty array for no matches. Only listed filters are supported in this scope. Detail returns the entity's parent ID; a caller can follow the hierarchy using the detail endpoints. Exact transport limits and errors follow the owning plan. Example creation (the ID is illustrative):

```json
{
  "code": "hollow-watch",
  "regionId": "44dca3f9-19b3-4a53-9493-8422a27122df",
  "name": "Hollow Watch",
  "type": "FORTRESS",
  "description": "A wind-cut signal fort overlooking a disused ridge road.",
  "tags": ["watchtower", "old-road"]
}
```

## Integration and compatibility

- Geography owns its persistence entities, domain, use cases and storage port. It exposes narrow application queries for location existence, settlement classification and parent region. No guild or quest repository is imported.
- After the configured guild is present and the catalog seeded, a forward migration associates that existing guild ID with Thornhaven by its stable location ID. The guild's name and identity are preserved. Its detail adds `locationId`; callers derive region and continent from geography. No change to roster or eligibility rules is required.
- For v2 quest posting and discovery, add optional `locationId`, validated against geography. A located quest can be filtered by locationId or regionId (derived from the location's parent); both filters combine with existing board availability rules. A quest without a location is still valid. Keep the existing free-text region label and filter for compatibility with core postings, describing it as a label, not the authoritative geography relationship. Do not infer or overwrite labels from locations. The edit integration uses the same location validation and supports clearing an optional location.
- v1 continues to use the existing region label and original API contract. Never expose v2 quests through v1, or attach catalog IDs to legacy records based on guessed names.

## Curated data and repeatable onboarding

Use the [world reference](WORLD-REFERENCE.md) as the reviewed seed specification. The population story owns review, data verification, implementation of versioned Flyway SQL and setup instructions. Seed the continent, its regions and locations in parent-first order. Assign and document stable UUIDs for every curated code during implementation; use explicit codes and IDs, not locale-dependent generated names. Use the project migration directory; choose the next version after inspecting other branches and the shared schema. Do not call a remote service, require manual SQL, overwrite an edited catalog on every startup or reset any database.

Flyway runs once per migration on normal startup. A fresh database and a Phase 1 upgrade should contain the same initial catalog identities; repeat startup must not duplicate them or discard local additions. Future corrections are new reviewed migrations, never edits to applied SQL. Preserve all quest and party rows. The guild association is a separate integration migration and must not block geography population.

## Verification

Use the existing Maven fast and PostgreSQL integration suites, isolated databases, and maintained Bruno requests and scenarios. Verify invalid input, unknown parents, duplicate codes, stable ordering, persistence and referential constraints. A fresh checkout using the ordinary README startup commands must expose the agreed seed counts without manual population. Compare the initial rows with the world reference and verify a second startup, a seeded legacy database upgrade and preservation of an independently created record. After integration verify guild settlement, location/region filtering and v1 regressions. Record actual results in the owning plan and handoff.
