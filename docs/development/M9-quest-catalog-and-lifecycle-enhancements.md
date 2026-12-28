# M9 · Quest catalog and lifecycle enhancements

**Status:** GB-217–219 are implemented on the quest catalog branch. GB-220–223 remain open. The [quest enhancement design](../QUEST-ENHANCEMENTS-DESIGN.md) defines template behavior, publication, editing, and cancellation. The [guild quest design](../EPISODE-2-DESIGN.md) owns posting, claims, resolution, and earnings.

## Baseline and delivery order

At planning, GitHub `main` is `13e8fbd` with the v1 quest workflow and the M5 guild and party registry. The checked-out geography branch is `86147df` with GB-211–215 and migrations through `V20261228191255`. The base `main` schema ends at V10. The geography branch has the catalog and guild home, and GB-216 remains the story that adds quest target locations. Neither inspected branch has the GB-205 v2 quest routes or a template catalog. The existing `QuestController`, `QuestEdit`, and `JpaQuestStore` show how v1 handles partial updates, posting order, and quest-row locking. Use them as references when reviewing the eventual GB-205–208 code and retain the [v1 contract](../DOMAIN-DESIGN.md#http-contract). [Geography pull request](https://github.com/joeltonmatos/the-guild-board/pull/15)

| Story | Prerequisites | Implementation and acceptance |
| --- | --- | --- |
| GB-217 | Phase 1 database | Add the independent `questtemplate` capability and migration. Create and read templates with server-generated IDs and UTC timestamps. Reject invalid input and confirm readback after restart. |
| GB-218 | GB-217 | Browse active templates using optional category, difficulty, and tag filters. Combine them with AND and sort by `createdAt`, then `id`. Return `[]` for no matches. |
| GB-219 | GB-217 | Patch active templates and archive them. Archived templates remain readable by ID, disappear from discovery, and reject subsequent edits or archival. GB-218 and GB-219 can proceed in parallel after GB-217. |
| GB-220 | GB-205, GB-217, GB-219 | Publish using the standard v2 posting operation. Copy an active template's suggestions, apply overrides, and store provenance. Verify two independent postings and reject an archived template without creating a quest. |
| GB-221 | GB-205 | Add a partial update for open, unclaimed v2 quests. Reuse v2 posting validation and keep history and posting order. Add `locationId` support when GB-216 lands. |
| GB-222 | GB-205 | Cancel open, unclaimed v2 quests and persist the cancellation. Verify detail and board behavior after restart and preserve prior attempts and reports. |
| GB-223 | GB-206, GB-208, GB-220–222 | Verify races, terminal states, and the gold captured at claim through the registered-party lifecycle. Exercise the public earnings summary when GB-209 is available. |

The catalog migration is independent of quest tables. GB-220–222 can follow GB-205 in delivery order. Review their shared quest files with the contributors implementing GB-206 and GB-208 so all write paths use the same transaction rules. GB-216 gates only the location fields in publication and editing. [Story dependencies](../BACKLOG.md#quest-catalog-and-lifecycle-enhancements)

## Template catalog contract

| Request | Successful response |
| --- | --- |
| `POST /api/v2/quest-templates` | `201` with the resource and a `Location` header pointing to its detail URI. |
| `GET /api/v2/quest-templates/{id}` | `200` with the resource, including archived templates. |
| `GET /api/v2/quest-templates?category=ESCORT&difficulty=EASY&tag=medicine` | `200` with matching active templates in creation order, with ID breaking ties. `difficulty` matches `defaultDifficulty`. |
| `PATCH /api/v2/quest-templates/{id}` | `200` with the updated active template. |
| `POST /api/v2/quest-templates/{id}/archive` | `200` with the archived template. The request takes no payload. |

Require `name`, `description`, `category`, `suggestedTitle`, `suggestedDescription`, `defaultDifficulty`, and `defaultRewardGold` on create. These fields are editable along with `tags`. Return them with `id`, `active`, `createdAt`, and `updatedAt`. Generate the UUID and set both timestamps at creation. Use UTC and preserve timestamp precision on readback. Template names may repeat. Use the [template field limits and category codes](../QUEST-ENHANCEMENTS-DESIGN.md#quest-template), and share the difficulty and whole-gold range with v2 direct posting. Zero is valid. Use the agreed range of `0–2,147,483,647` whole gold per template or v2 posting. GB-209's aggregate must accommodate the sum of multiple payouts.

```json
{
  "name": "Medicine convoy",
  "description": "A starting point for escort assignments along river roads.",
  "category": "ESCORT",
  "suggestedTitle": "Escort a medicine convoy",
  "suggestedDescription": "Accompany the healers' cart to the next settlement.",
  "defaultDifficulty": "EASY",
  "defaultRewardGold": 80,
  "tags": ["medicine", "trade-roads"]
}
```

The template catalog follows the geography API conventions where applicable. Trim descriptive strings before checking length. A template defaults to `tags: []`. Trim and lowercase tags, reject duplicates after normalization, and return tags in ascending order. Accept up to ten tags of 1–40 characters matching `[a-z0-9]+(?:-[a-z0-9]+)*`. For patches, omitted fields retain their values and `tags: []` clears the list. Reject explicit nulls, empty patches, unknown fields, and attempts to set server-managed fields. Reject malformed UUIDs and unsupported, repeated, or blank filters. Normalize the single `tag` filter by the same label rules.

Keep editing and archival within `questtemplate`. Use plain Java domain values and use cases, an adapter-owned database mapping, and separate HTTP DTOs. Persist classification strings, timestamps, active state, and tags with a forward migration. The template table needs no guild or party foreign key. Give edits and archival one transaction at the storage boundary and read the current template under its row lock. An edit that changes values or an archive updates `updatedAt`. Archive sets `active` to `false` permanently. An identical valid edit may return the current representation without changing timestamps. Keep the [package dependencies](../ARCHITECTURE.md#package-layout) acyclic.

## Guild quest integration contract

| Request | Successful response |
| --- | --- |
| `POST /api/v2/quests/from-template` | `201` and the new quest's detail URI in `Location`. |
| `PATCH /api/v2/quests/{id}` | `200` with the updated v2 posting. |
| `POST /api/v2/quests/{id}/cancel` | `200` with the retained quest in `CANCELLED` state. The request takes no payload. |

Use the [HTTP API guidelines](../API-GUIDELINES.md) and the approved GB-205 DTO and validation. From-template publication requires `templateId` and accepts overrides for `title`, `description`, `difficulty`, and `rewardGold`. Omit an override to copy the template value. Reject explicit null for those four required posting values. Optional posting fields follow direct post semantics, including `claimDeadline`, `prize`, `region`, and, after GB-216, `locationId`. Clients cannot supply the issuer, ID, posting order, or status. The proposed v2 response field `templateId` is read-only provenance and is omitted for direct postings.

```json
{
  "templateId": "63cb744b-e803-494c-abb1-4af5745b3679",
  "title": "Escort the Thornhaven medicine cart",
  "rewardGold": 90,
  "region": "River valley"
}
```

Publication uses a narrow template application contract to obtain the four suggested values from an active template. Keep the template row locked from reading the snapshot until the quest insert commits in the same database transaction. The template adapter owns its lock and the quest application invokes the standard v2 posting operation. Archive and template edit use the same row lock. If archive wins, publication fails with no quest insert. If publication wins, later archival and editing leave that quest's copied values intact. Keep the optional source ID on the quest with a foreign key to the template; current quests receive no backfill. Repeat successful publication creates a new ID and posting order each time.

Quest patch fields are `title`, `description`, `difficulty`, `rewardGold`, `claimDeadline`, `prize`, and `region`. Once GB-216 lands, accept `locationId` under the same validation used for posting. An omitted field retains its value. Null clears only `claimDeadline`, `prize`, `region`, and `locationId` when supported. Validate a supplied deadline using the standard posting rule and measure it against the clock after acquiring the write lock. Preserve the independent `region` label when `locationId` changes. Requests that fail validation leave the quest and all attempts unchanged.

### Lifecycle and concurrency

| Quest state at the time of the write | Edit or cancel |
| --- | --- |
| `OPEN` with no active attempt, including expired postings | Allowed. Editing can set a new valid deadline. Cancellation persists a server-generated UTC timestamp. |
| `CLAIMED` | Conflict. The active attempt and party slot remain intact. |
| `COMPLETED` or `CANCELLED` | Conflict. Preserve the terminal state, timestamp, attempts, and reports. |
| Missing quest or a quest in the other API version | `404` under the GB-205 workflow contract. |

Build on the quest row lock used by v2 claim and keep the quest-first lock order. Recheck the workflow, state, and active attempt under the lock. Read and write the state inside one transaction. A claim that wins blocks edit and cancellation. A cancellation that wins blocks subsequent claims. An edit that wins lets a later claim evaluate the updated difficulty and deadline and capture the updated gold if the party still qualifies. A second cancel preserves the first cancellation timestamp. A proposed v2 read field is `cancelledAt`, present on cancelled quests. Derive it and `CANCELLED` from the persisted state used by detail, board, claim, and edit. Cancellation leaves history intact and excludes the quest from the available board. Earlier attempts retain the gold captured at their own claim time.

### Problem Details

Use `application/problem+json` and the `code` extension. Validate transport before opening the write transaction. For a valid request, resolve identity and workflow before checking state. Run state-dependent posting checks under the same write transaction. The catalog codes below are implemented. The v2 quest codes remain proposed until GB-205/206 establishes the shared behavior.

| Status and code | Case |
| --- | --- |
| `400 invalid_request` | Invalid payload, UUID, filters, classification, field value, or patch. |
| `404 quest_template_not_found` | Unknown template in detail, edit, archive, or publication. |
| `404 quest_not_found` | Unknown quest or quest from another workflow for v2 detail or mutation. |
| `404 location_not_found` | Unknown location where the request supports `locationId`. |
| `409 quest_template_archived` | Edit, archive, or publication against an archived template. |
| `409 quest_not_open` | Edit or cancellation against claimed, completed, or cancelled v2 quests. Claim against a cancelled quest uses the corresponding GB-206 conflict. |

## Storage roll-forward

Keep the template catalog migration separate from quest changes for provenance and cancellation. Allocate UTC timestamp versions using the [parallel migration naming proposal](../TECHNOLOGY.md#proposed-migration-naming-for-parallel-development). Inspect `main` and shared DEV before merging, and coordinate with the M6, M7, and M8 contributors. Add nullable quest metadata applicable to v2 and preserve legacy IDs, posting order, region labels, attempt identifiers, and reports. Respect the GB-205 workflow discriminator on every v2 read and mutation. Reuse the established v1 routes, response shape, and error behavior. Follow the [JPA and transaction guidelines](../JAVA-GUIDELINES.md#jpa-and-transactions).

## Verification and handoff

From `app/`, run `./mvnw --batch-mode --no-transfer-progress clean verify`. Run `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify` with the [disposable PostgreSQL setup](../../README.md#verification-and-database-lifecycle). Report local application results and destination CI separately. Integration coverage for GB-220–223 remains pending.

| Gate | Evidence to collect |
| --- | --- |
| Catalog HTTP and persistence | Check boundaries, omitted and null values, combined filters, equal creation timestamps, archived detail versus discovery, and exact Problem Details. Verify that edit and archive persist after restart. Run fresh and upgraded schemas before adding quest integration. |
| Publication | Publish a template twice with and without overrides and verify distinct IDs. Edit and archive the source and re-read both quests. Check direct posting and unknown, archived, and invalid requests. Race publication with archival against PostgreSQL and assert the committed result is consistent with who won the template lock. |
| Open-board lifecycle | Edit and cancel open and expired quests. Check that claimed and completed quests conflict, cancelled quests remain readable but absent from discovery after restart, repeated cancellation keeps its timestamp, and historical reports remain readable. |
| Claims and earnings | Race claim with edit and claim with cancellation through independent HTTP requests. Assert legal committed state and capacity in each case. Release an attempt, edit gold, reclaim, and resolve successfully. Verify both attempts retain their own promised amounts and only the successful attempt pays. Repeat resolution to confirm there is no second payout. |
| Upgrade and version isolation | Upgrade a seeded v1 schema with quests, attempts, and reports and a v2 schema with registered-party history once available. Check v1 response and filter parity, cross-version read/write `404`s, posting order, row identity, and untouched history. |

During implementation, add a standalone Bruno request per operation and scenarios for template maintenance, publication, and quest lifecycle. Keep generated IDs in runtime variables and keep write scenarios out of smoke. Run the affected scenarios with the repository's pinned Bruno CLI against the isolated local app, including the existing v1 suite. Record exact commands and results in the [collection coverage guide](../../bruno/guild-board/coverage.md) using the [collection policy](../API-COLLECTIONS.md).

Local verification on 2026-12-28 passed 34 fast tests and 54 integration tests using `-Ppostgres-it clean verify` on PostgreSQL 18.7. Tests covered the full gold range, filter intersection, restart persistence, v1 regression, and a concurrent archive with one winner. Bruno CLI 4.4.0 passed the smoke and template scenarios with 11 requests and 13 tests. All five standalone template operations returned their documented status. Destination CI is pending.

## Shared quest integration ownership

The M9 contributor owns GB-220–222 and will review the shared quest code with the GB-205/206 and GB-208 contributors. Keep the existing v1 routes and contract. The new publication, editing, and cancellation operations use v2. Align the location fields with GB-216 when that story lands. The current M9 branch is based on the geography branch, and the template schema has no geography or registered-party dependency.
