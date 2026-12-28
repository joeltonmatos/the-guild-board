# M5 · Guild registry and party rosters

**Status:** Merged into `main` with local acceptance and GitHub verification complete. Owns GB-201–204 in the [backlog](../BACKLOG.md).

## Baseline and outcome

Implementation baseline `f99cdd9` on `feat/m5-guild-rosters`, tracking `origin/feat/m5-guild-rosters`. The Phase 1 app contains the quest capability, a name-based claim contract, and Flyway migrations through V7. The reviewed controller, storage adapter, and migrations store party names on attempts and already preserve attempts and reports. The [availability and editing evidence](M4-quest-availability-and-editing.md#verification-and-handoff) records local baseline checks. The kickoff review covered the migrations, Spring composition, HTTP tests, API contract, backlog, and Bruno inventory; the pre-existing untracked `skills/` directory is preserved.

**GB-201 decisions:** Seed the single configured guild with ID `00000000-0000-0000-0000-000000000001` and display name `The Guild Board`. Return the 16 class entries in the order of the four specialty groups and the class order shown in the [catalog](../EPISODE-2-DESIGN.md#class-catalog); display names and specialty labels follow that table. These values make clean-database and upgrade checks deterministic.

Deliver one guild, the class catalog, adventurer registration, and ranked party rosters using PostgreSQL. The [Episode 2 design](../EPISODE-2-DESIGN.md) owns the domain rules. This milestone covers the registry and roster operations only.

**Current slice:** GB-204 is locally complete. GB-201 and GB-202 provide the configured guild, ordered class catalog, and adventurer registration and lookup. GB-203 adds Bronze party formation, founding membership, and roster changes with idempotent additions and exclusive membership. GB-204 adds party reads and rank replacement. The next story is GB-205 under M6.

## Ordered work and acceptance

| Order | Story | Work | Evidence |
| --- | --- | --- | --- |
| 1 | GB-201 | Add a forward Flyway migration for one seeded guild with the stable identity above. Expose guild and class catalog reads. Keep the class catalog as application data with stable codes and the documented order. | Passed locally: the configured identity and all 16 ordered classes are available after a fresh migration and V7 upgrade; legacy quest, attempt and report data are preserved. |
| 2 | GB-202 | Add adventurer registration and lookup. Store the guild ID, generated adventurer ID, display name, class code, and optional description. Validate the request at the HTTP boundary. | Passed locally: creation and lookup, duplicate names with distinct IDs, invalid class and blank name returning `400` without saving, malformed UUID and unknown UUID errors, migration, and restart persistence. |
| 3 | GB-203 | Add parties, founding membership, and roster changes. Use a single transaction to create a party and assign its founding member. Enforce exclusive membership in PostgreSQL and serialize changes within a roster. Map expected conflicts to documented problem codes. | Passed locally: creation and founding membership roll back together on conflict; add up to five, reject a sixth, repeated addition, member removal, missing-member and last-member errors; PostgreSQL races preserve one membership per adventurer and never exceed five members. |
| 4 | GB-204 | Read a party with its roster and rank. Start parties at Bronze and provide a rank replacement operation. | Passed locally: reads return roster members in join order; setting Silver survives restart; repeating the same update preserves the party; missing parties and malformed IDs map correctly; null or unsupported ranks return `400` without changing the rank. |

## HTTP contract for this milestone

Use [API guidelines](../API-GUIDELINES.md) and JSON DTOs at the HTTP boundary. Trim strings. Require adventurer and party names of 1–80 characters and allow an optional adventurer description of up to 500 characters. Normalize a blank description to absent. IDs are UUIDs. A malformed ID returns `400 invalid_request`. An unknown, well-formed Guild Board resource returns `404` with the code listed below. A rank update accepts only `BRONZE`, `SILVER`, or `GOLD`; an absent, null, or unsupported rank returns `400 invalid_request` without changing the party.

| Method and path | Request and successful response | Business failures |
| --- | --- | --- |
| `GET /api/v2/guild` | `200` with `id` and `name`. | |
| `GET /api/v2/adventurer-classes` | `200` with a stable array of `code`, `name`, and `specialty` from the [catalog](../EPISODE-2-DESIGN.md#class-catalog). | |
| `POST /api/v2/adventurers` | `name`, `characterClass`, optional `description`. Return `201` with `id`, `guildId`, `name`, `characterClass`, and `description` when present; include the detail URI in `Location`. | `400 invalid_request` for unsupported class or invalid fields. |
| `GET /api/v2/adventurers/{id}` | `200` with `id`, `guildId`, `name`, `characterClass`, and `description` when present. | `404 adventurer_not_found`. |
| `POST /api/v2/parties` | `name` and `founderAdventurerId`. Return `201` with the party and its detail URI in `Location`. | `404 adventurer_not_found` or `409 adventurer_already_in_party`. |
| `GET /api/v2/parties/{id}` | `200` with `id`, `guildId`, `name`, `rank`, and `members` ordered by join sequence. Each member includes the adventurer's ID, name, and class. | `404 party_not_found`. |
| `POST /api/v2/parties/{id}/members` | `adventurerId`. Return `200` with the updated roster. An existing member returns the current roster. | `404 party_not_found`, `404 adventurer_not_found`, `409 adventurer_already_in_party`, or `409 party_roster_full`. |
| `DELETE /api/v2/parties/{id}/members/{adventurerId}` | `204` when membership is removed. | `404 party_not_found`, `404 party_member_not_found`, or `409 party_requires_member`. |
| `PUT /api/v2/parties/{id}/rank` | `rank` is `BRONZE`, `SILVER`, or `GOLD`. Return `200` with the updated party. | `404 party_not_found` or `400 invalid_request`. |

For GB-202, `characterClass` must exactly match a code in the stable catalog. Every successful registration creates a new UUID; duplicate names are allowed and do not replace existing adventurers. A missing or blank description is omitted from the response.

Example requests to try in order, using the ID returned by registration as `founderAdventurerId`.

```json
{"name":"Mira Ashwood","characterClass":"SCOUT","description":"A courier who knows the marsh paths."}
```

```json
{"name":"The Lantern Company","founderAdventurerId":"d405dc69-dafa-491f-a295-0a20afcb5a99"}
```

## Code and data boundaries

Use the [architecture](../ARCHITECTURE.md#package-layout) and [Java guidelines](../JAVA-GUIDELINES.md). Start with `guild` for guild identity and adventurer registration and `party` for ranks and rosters. The party use case resolves an adventurer through a guild application contract. Store cross-capability identifiers explicitly. Keep JPA mappings in their owning adapters.

Keep a unique membership for each adventurer. Use the party row to serialize size checks and roster writes. Preserve the same transaction for creating a party and adding its founder. Confirm a losing membership race rolls back the complete write. If two additions compete for the final slot, the committed roster still contains at most five.

## Verification and handoff

- Run fast domain and HTTP checks with `./mvnw --batch-mode --no-transfer-progress clean verify` from `app/`.
- Run the PostgreSQL suite with `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` against the [disposable integration database](../../README.md#verification-and-database-lifecycle). Exercise clean creation, seeded Phase 1 upgrade, restart, and both roster races.
- Keep standalone requests and workflows for implemented M5 operations in the maintained Bruno collection. Follow the [API collection policy](../API-COLLECTIONS.md). The party workflow covers formation, roster changes, ordered reads, rank replacement, repeated updates and error cases.
- Record local results and destination CI separately in [RESUME](../RESUME.md).

| Acceptance gate | Current evidence |
| --- | --- |
| Guild identity and class catalog | Implemented; fast HTTP assertions pass for the stable identity and all 16 ordered classes. PostgreSQL fresh-schema and V7 upgrade checks pass, preserving legacy quest, attempt, and report data. |
| Adventurer registration contract | Passed locally: fast and PostgreSQL HTTP tests cover creation, readback, duplicate names, limits, validation errors and no-save failures. Restart verification preserves the registered adventurer. |
| Party formation, roster, and concurrency checks | Passed locally: HTTP and PostgreSQL tests cover atomic founding membership, the five-member limit, idempotency, removal constraints, exclusive membership races, the final-slot race, ordered reads, rank replacement, invalid ranks and restart persistence. |
| PostgreSQL upgrade, restart, and Phase 1 regression checks | Passed locally on 2026-12-23 with `-Ppostgres-it clean verify`; all 48 PostgreSQL integration tests and 34 fast tests passed against the disposable database. The 10 migrations validated, fresh-schema and V9 upgrade checks passed, rank and registry state survived restart, and legacy quest regression passed. |
| M5-only scope after cleanup | `clean verify` passed on 2026-12-23 with 34 tests and formatting. PostgreSQL and Bruno were not rerun during the cleanup; the earlier M5 acceptance results above remain the recorded evidence. |
| Bruno | Bruno CLI 4.4.0 passed 70 scenario requests and 94 checks. The two GB-204 standalone party requests returned `200`. A follow-up read confirmed the updated `SILVER` rank. |
| GitHub verification | The `verify` and `postgres` jobs passed on merge commit `13e8fbd`. [GitHub Actions run](https://github.com/joeltonmatos/the-guild-board/actions/runs/52297244318) |
