# M5 · Guild registry and party rosters

**Status:** Planned. Owns GB-201, GB-202, GB-203, and GB-204 in the [backlog](../BACKLOG.md).

## Baseline and outcome

Planning baseline `9e09cce`. The Phase 1 app contains the quest capability, a name-based claim contract, and Flyway migrations through V7. The reviewed controller, storage adapter, and migrations store party names on attempts and already preserve attempts and reports. The [availability and editing evidence](M4-quest-availability-and-editing.md#verification-and-handoff) records local baseline checks. At kickoff, confirm the branch revision and inspect the migrations, Spring composition, HTTP tests, and Bruno inventory.

Deliver one guild, the class catalog, adventurer registration, and ranked party rosters using PostgreSQL. The [Episode 2 design](../EPISODE-2-DESIGN.md) owns the domain rules. This milestone covers the registry and roster operations only.

## Ordered work and acceptance

| Order | Story | Work | Evidence |
| --- | --- | --- | --- |
| 1 | GB-201 | Add a forward Flyway migration for one seeded guild with a stable UUID and display name. Expose guild and class catalog reads. Keep the class catalog as application data with stable codes. | Read the same guild and all 16 codes after a fresh start and an upgrade. Read a seeded Phase 1 quest, attempt, and report through the existing API. |
| 2 | GB-202 | Add adventurer registration and lookup. Store the guild ID, generated adventurer ID, display name, class code, and optional description. Validate the request at the HTTP boundary. | Create and read an adventurer. A duplicate display name has a distinct ID. An unknown class or blank name returns `400` without saving a row. |
| 3 | GB-203 | Add parties, founding membership, and roster changes. Use a single transaction to create a party and assign its founding member. Enforce exclusive membership in PostgreSQL and serialize changes within a roster. Map expected conflicts to documented problem codes. | Form a party with one member. Add up to five and reject a sixth. Repeated addition to the same roster is stable. Removing the last member conflicts. Concurrent additions of one adventurer to two parties leave one membership. |
| 4 | GB-204 | Read a party with its roster and rank. Start parties at Bronze and provide a rank replacement operation. | Read a party, set Silver, read it after restart, and repeat the same update. An invalid rank leaves Silver intact. |

## HTTP contract for this milestone

Use [API guidelines](../API-GUIDELINES.md) and JSON DTOs at the HTTP boundary. Trim strings. Require names of 1–80 characters and allow an optional adventurer description of up to 500 characters. Normalize a blank description to absent. IDs are UUIDs. A malformed ID returns `400 invalid_request`. An unknown, well-formed Guild Board resource returns `404` with the code listed below.

| Method and path | Request and successful response | Business failures |
| --- | --- | --- |
| `GET /api/v2/guild` | `200` with `id` and `name`. | |
| `GET /api/v2/adventurer-classes` | `200` with a stable array of `code`, `name`, and `specialty` from the [catalog](../EPISODE-2-DESIGN.md#class-catalog). | |
| `POST /api/v2/adventurers` | `name`, `characterClass`, optional `description`. Return `201` with the adventurer and its detail URI in `Location`. | `400 invalid_request` for unsupported class or invalid fields. |
| `GET /api/v2/adventurers/{id}` | `200` with `id`, `guildId`, `name`, `characterClass`, and `description` when present. | `404 adventurer_not_found`. |
| `POST /api/v2/parties` | `name` and `founderAdventurerId`. Return `201` with the party and its detail URI in `Location`. | `404 adventurer_not_found` or `409 adventurer_already_in_party`. |
| `GET /api/v2/parties/{id}` | `200` with `id`, `guildId`, `name`, `rank`, and `members` ordered by join sequence. Each member includes the adventurer's ID, name, and class. | `404 party_not_found`. |
| `POST /api/v2/parties/{id}/members` | `adventurerId`. Return `200` with the updated roster. An existing member returns the current roster. | `404 party_not_found`, `404 adventurer_not_found`, `409 adventurer_already_in_party`, or `409 party_roster_full`. |
| `DELETE /api/v2/parties/{id}/members/{adventurerId}` | `204` when membership is removed. | `404 party_not_found`, `404 party_member_not_found`, or `409 party_requires_member`. |
| `PUT /api/v2/parties/{id}/rank` | `rank` is `BRONZE`, `SILVER`, or `GOLD`. Return `200` with the updated party. | `404 party_not_found` or `400 invalid_request`. |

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
- In the implementation PR, add the standalone requests and a registry-to-party scenario to the maintained Bruno collection. Follow the [API collection policy](../API-COLLECTIONS.md). Keep the existing quest scenarios usable.
- Record local results and destination CI separately in [RESUME](../RESUME.md).

| Acceptance gate | Current evidence |
| --- | --- |
| Guild identity, catalog, and adventurer contract | Planned |
| Party roster, rank, and concurrency checks | Planned |
| PostgreSQL upgrade, restart, and Phase 1 regression checks | Planned |
| Bruno and destination CI | Planned |
