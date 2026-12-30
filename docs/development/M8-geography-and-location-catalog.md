# M8 · Geography and location catalog

The catalog lets participants browse and maintain continents, regions, and locations. Normal application startup populates Vardheim. The guild has a home in Thornhaven, and the v2 quest board can find available quests by their target location or its parent region. The [geography design](../GEOGRAPHY-DESIGN.md) owns the domain rules, the [world reference](../WORLD-REFERENCE.md) owns the curated data, and the [backlog](../BACKLOG.md#geography-and-location-catalog) tracks GB-211–216.

**Status:** GB-211–215 are implemented on the geography branch. GB-216 remains open until GB-205 delivers v2 quest posting and browsing.

## Baseline and sequence

Kickoff baseline is `13e8fbd` on `feat/create-geography-and-location-catalog`, matching GitHub `main` after the M5 merge. Flyway ends at V10. V8 creates `guilds` and seeds `The Guild Board` with ID `00000000-0000-0000-0000-000000000001`. V9 and V10 add adventurers and party rosters. `GuildController`, `GuildResponse`, and `JpaGuildStore` currently expose the configured guild's ID and name. `QuestController`, `OpenQuestFilter`, and `JpaQuestStore` implement the v1 board. The baseline has no geography schema or v2 quest routes. M6 and M7 are with other contributors. [Baseline verification](../RESUME.md#episode-2-handoff) covers the existing guild and quest capabilities.

| Story | Dependency | Implementation and acceptance |
| --- | --- | --- |
| GB-211 | Phase 1 database | Create the geography capability and continent table. Implement create, list, detail, and descriptive patch. Verify persistence, sorted results, validation, and one winner when two creates race for the same code. |
| GB-212 | GB-211 | Add regions and the continent foreign key. Implement terrain, climate, tags, and combined continent/terrain filtering. Verify missing parents, invalid classifications, and immutable hierarchy. |
| GB-213 | GB-212 | Add locations and the region foreign key. Implement type and region/type filtering. Verify a city and a ruin under the same region, descriptive edits, and rejection of parent/type changes. |
| GB-214 | GB-211–213 | Review the curated content, record stable UUIDs for all 21 entries in the world reference, and seed the catalog in forward Flyway SQL. Verify data parity, upgrade, and restart. |
| GB-215 | GB-201 and GB-214 | Associate the existing guild with Thornhaven in a separate migration. Return its `locationId` and verify the settlement type, the hierarchy, and preservation of the guild identity and rosters. |
| GB-216 | GB-205 and GB-213 | Extend v2 posting, detail, and discovery with an optional `locationId`. Verify both ID filters and their interaction with existing filters and availability. This story can use test catalog fixtures before the curated seed lands. |

Start with GB-211. Merge GB-211–215 when ready, including before M6 and M7 if geography is ready first. If M6 delivers first, take its posting and browse changes as the baseline for GB-216. Deliver GB-216 in a follow-up PR once GB-205 and GB-213 are on `main`. GB-216 can proceed alongside M7. M9 owns v2 editing and template publication. Maps, travel rules, hierarchy moves, and catalog deletion are outside M8.

## Catalog HTTP contract

Use the existing [HTTP API guidelines](../API-GUIDELINES.md). Create returns `201` with the complete resource and a `Location` header pointing to its detail URI. Reads and patches return `200` with the complete resource. Lists return arrays sorted by ascending `code`, including `[]` for no matches. Supplied filters combine with AND.

| Resource base path | Required POST fields | Editable fields on `PATCH /{id}` | GET collection filters |
| --- | --- | --- | --- |
| `/api/v2/continents` | `code`, `name`, `description` | `name`, `description` | None |
| `/api/v2/regions` | `code`, `continentId`, `name`, `description`, `terrain`, `climate` | `name`, `description`, `terrain`, `climate`, `tags` | `continentId`, `terrain` |
| `/api/v2/locations` | `code`, `regionId`, `name`, `description`, `type` | `name`, `description`, `tags` | `regionId`, `type` |

Each base path also supports `GET /{id}`. Outputs include the server-generated UUID, the fields above, and `tags` for regions and locations. Keep `id`, `code`, parent IDs, and location `type` immutable. Use the exact uppercase [classification codes](../GEOGRAPHY-DESIGN.md#domain). Only `CITY`, `TOWN`, and `VILLAGE` qualify as guild homes. A v2 quest can target any location type.

The catalog uses these transport rules. Align future quest filters with GB-205 where the same conventions apply.

- Accept full hyphenated UUIDs, consistent with the existing controllers. Strip surrounding whitespace from names and descriptions, then enforce 1–80 and 1–2,000 characters respectively. Codes accept 1–80 characters matching `[a-z0-9]+(?:-[a-z0-9]+)*` and must be unique within their resource type. Names may repeat.
- On create, omitted `tags` means `[]`. Accept up to ten string values of 1–40 characters after trimming and lowercasing. Apply the code pattern to each tag, reject duplicates after normalization, and return tags sorted ascending. On patch, omitted fields retain their values and `tags: []` clears the tags. Reject null field values, unknown fields, and empty patches. Resending the same valid values preserves the resource ID and values.
- Reject unsupported, repeated, and blank filters. A well-formed filter UUID with no matching rows returns `200` with `[]`. An unknown ID in a detail, patch, or create-time parent reference returns `404`.

| Status and problem code | Cases |
| --- | --- |
| `400 invalid_request` | Malformed JSON or UUID, wrong JSON type, invalid text, unsupported classification or filter, and empty or invalid patch. |
| `404 continent_not_found` | Unknown continent on detail or patch, or as the parent on region creation. |
| `404 region_not_found` | Unknown region on detail or patch, or as the parent on location creation. |
| `404 location_not_found` | Unknown location on detail or patch, or in a v2 quest posting. |
| `409 continent_code_conflict`, `region_code_conflict`, `location_code_conflict` | Duplicate code in the respective resource, including a losing concurrent insert. The original row stays intact. |

Use `application/problem+json` and the existing `code` extension. A failed validation or conflict leaves stored data unchanged.

For a location fixture, resolve the Drowned Vale's UUID from `GET /api/v2/regions`, then substitute it for the illustrative `regionId` in this `POST /api/v2/locations` body.

```json
{
  "code": "reedbank-lookout",
  "regionId": "44dca3f9-19b3-4a53-9493-8422a27122df",
  "name": "Reedbank Lookout",
  "type": "LANDMARK",
  "description": "A timber platform overlooking the ferry channel.",
  "tags": ["river-crossing", "ferries"]
}
```

## Storage and integration

Use `org.javaquestline.guildboard.geography` with plain Java domain values, application operations and a narrow storage port, and separate HTTP and JPA adapters. Wire it at the application boundary and mirror the capability layout in tests. Keep geography independent of guild, party, and quest. Expose a location lookup with ID, type, and parent region through the geography application. Expose a region's location IDs when needed for discovery. See the [package layout](../ARCHITECTURE.md#package-layout) and [Java guidelines](../JAVA-GUIDELINES.md#jpa-and-transactions).

### Catalog and seed

- Use UUID primary keys, per-resource unique code constraints, and required UUID foreign keys from region to continent and location to region. Persist classification codes as strings. Validate the parent before insert. Translate the specific unique-code constraint to `409` even when concurrent requests pass an application-level check. Order lists and apply combined filters in storage.
- Run each descriptive patch as one transaction. Apply only the submitted fields to current data and serialize overlapping updates to the same row so a patch cannot restore an older value for an omitted field.
- Add forward SQL under `app/src/main/resources/db/migration/`. Install parents before children. Assign explicit UUIDs once and insert the world reference's `vardheim`, five regions, and fifteen locations. Record all code-to-ID mappings in the world reference and assert they match the installed rows. Seed only geography in GB-214. Let Flyway apply the seed once during normal startup. Future content corrections use a new migration, preserving local edits and added rows during routine startup.
- Keep catalog schema and seed migrations independent from guild and quest integration. Use the [proposed UTC timestamp naming](../TECHNOLOGY.md#proposed-migration-naming-for-parallel-development) for parallel work. V10 is the observed baseline. No version reservations for M6 or M7 are recorded in the repository or their GitHub issues. Recheck the migration order against `main` and shared DEV at merge time.

### Guild home · GB-215

Add `guilds.location_id` with a foreign key to the catalog. Backfill the configured guild by its existing ID and Thornhaven's stable UUID after the catalog seed. Verify the target resolves to a settlement before completing the migration and make the column required after the backfill. A missing or unsuitable settlement must fail the migration. Preserve the guild name and existing roster links. Update `Guild`, `GuildEntity`, `JpaGuildStore`, and `GuildResponse` and their test fixtures so `GET /api/v2/guild` returns `id`, `name`, and `locationId`. Follow the location detail and region detail to resolve the rest of the hierarchy. The migration is the only home assignment in scope, and immutable location type protects the assignment through catalog edits.

### Quest target and discovery · GB-216

Use the posting and browse entry points from GB-205 and the quest workflow discrimination established there. Add a nullable `location_id` foreign key in quest-owned storage. All pre-existing rows start with an absent relationship. Accept optional `locationId` on `POST /api/v2/quests`. Omission or explicit null leaves the quest unlocated. Validate a supplied UUID through geography before writing. Return the ID in v2 quest responses when set and omit the field when absent. Preserve any submitted `region` label independently, even if it differs from the catalog's region name.

Support `GET /api/v2/quests?locationId={id}` and `GET /api/v2/quests?regionId={id}` independently and together. Derive region membership from the location's parent. Apply the geographic constraints in the existing v2 board query alongside availability, difficulty, and free-text region filters, preserving posting order. Unlocated quests remain eligible for browsing without geography filters. A well-formed unknown filter ID or contradictory filters yield `[]`. Keep the v1 HTTP surface and workflow isolation, with regression checks for legacy region discovery, existing data, and cross-version reads and writes.

When M9 adds v2 editing and template publication, reuse the posting location check. A v2 edit omits `locationId` to retain it and sends null to clear it. The editing operation owns lifecycle and locking. Template publication may supply a target for the new quest and uses the same validation.

## Verification and handoff

From `app/`, run `./mvnw --batch-mode --no-transfer-progress clean verify`. Run `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` using the [disposable PostgreSQL setup](../../README.md#verification-and-database-lifecycle). Reuse the isolated-schema approach in `GuildPostgresIT` and `PartyPostgresIT` for upgrade tests and the application restart pattern in `PostgresRestartIT`.

| Gate | Evidence to collect |
| --- | --- |
| HTTP contract | Exercise create headers and response bodies, sorted lists, detail, successful and repeat patches, tag normalization and clearing, filter intersections, and exact problem codes. Check invalid fields, immutable fields, duplicate codes, malformed IDs, and unknown parents. |
| PostgreSQL catalog | Verify hierarchy constraints, atomic patches, concurrent duplicate creation, and persisted edits. Compare fresh catalog rows with the world reference, checking stable IDs, codes, parents, descriptions, classifications, and tags. Confirm exactly 1 continent, 5 regions and 15 locations before creating fixtures. |
| Upgrades and restarts | Upgrade a seeded V7 schema with quests, attempts, and reports and a V10 schema with guild, adventurer, and party data. After GB-205, also upgrade a schema with existing v2 quests. Check identities, links, history, and existing query results. Restart with independently added catalog rows and an edited seed record, then check that both survive and each curated code still has one row with its original ID. |
| Guild and quest integration | Read the original guild ID and Thornhaven's ID, walk to The Whispering Reach and Vardheim, and demonstrate rejection of a non-settlement at assignment. After GB-205, post The Bell Beneath the Marsh targeting `sunken-sanctuary` in `drowned-vale`. Verify matches by location and region, combinations with other board filters, exclusion when unavailable, unknown location rejection without a write, and discovery of an unlocated quest without ID filters. Run v1 compatibility and cross-version isolation cases. |

Start the app with the ordinary [README commands](../../README.md#local-development) to demonstrate automatic population on a fresh database. Extend the [Bruno collection](../../bruno/guild-board/coverage.md) during implementation with standalone geography operations and repeatable scenarios. Use unique codes for newly created fixtures and resolve curated UUIDs from list responses by code. Update the existing guild request as each integration lands. GB-216 will add the relevant v2 quest requests. Follow the [collection policy](../API-COLLECTIONS.md) and record the executed local scenarios separately from destination CI.

Local verification passed on 2026-12-28. The full Maven run with `-Ppostgres-it clean verify` passed 34 fast tests and 51 PostgreSQL integration tests on PostgreSQL 18.7. It covered the V7 and V10 upgrades, preservation of a roster, rollback when the guild home is a non-settlement, the concurrent duplicate-code conflict, combined filters, and restart behavior. All 21 seed IDs match the world reference. Bruno CLI 4.4.0 passed the `smoke geography` scenarios with 8 requests and 10 tests, and all 12 standalone geography operations returned their expected status. CI for this branch and GB-216 verification remain pending.

## Merge and integration ownership

The repository maintainer merges to `main` in delivery order, subject to the story dependencies above. The proposed split is for the M8 contributor to own the GB-216 PR, including the shared quest adapter and tests, and for the GB-205 contributor to review it. Agree on the filter extension points, absent `locationId` representation, and `location_not_found` mapping before editing the quest path. Ask the GB-205 contributor for their delivery estimate when scheduling the follow-up. [M6 tracking issue](https://github.com/joeltonmatos/the-guild-board/issues/10)
