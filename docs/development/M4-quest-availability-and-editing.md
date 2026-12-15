# M4 · Quest availability and editing

**Status:** Implemented and locally verified on 2026-12-15. Destination CI remains pending. Owns GB-105, GB-106, GB-107 and GB-113 from the [backlog](../BACKLOG.md). The [domain guide](../DOMAIN-DESIGN.md#http-contract) describes the delivered API.

## Starting point and outcome

Planning baseline: `fede76ae9475f59d471bfa25ef2b9ad5082d05f6`. Implementation started at `8e2619297dcf9c380eb84cb5cae16977a863bce1`. Reviewed the quest domain, service, JPA storage adapter, Flyway migrations and the [quest attempts evidence](M3-quest-attempts-and-discovery.md#verification-and-handoff). An active attempt owns the claim. Claims and releases already acquire a row lock on their quest, and PostgreSQL enforces one active attempt per quest. There is an index for active-party lookup. A quest currently carries a title, description, and optional region and difficulty.

Facilitators can set a claim deadline and advertise a prize. Parties can hold up to three active quests. Facilitators can correct posting fields while no attempt is active. Start from the integrated quest-attempt baseline on JDK 25 and use the [disposable PostgreSQL integration database](../../README.md#verification-and-database-lifecycle). Keep the rules and adapters in the quest capability. The milestone covers a prize description on a quest, with no payment, distribution, or reward ledger. Party names remain descriptive labels under the existing matching rules.

## Ordered work and acceptance

| Order | Story | Implementation slice | Acceptance example |
| --- | --- | --- | --- |
| 1 | GB-105 · Claim deadlines | Add an optional claim deadline to posting, detail, and availability checks. Use the existing clock and enforce the deadline inside the locked claim operation. | A quest can be claimed before the deadline. At or after it, the open board omits that quest and a new claim returns `409 quest_expired`. Existing attempts still support release and reporting. |
| 2 | GB-106 · Three active quests per party | Check the active-attempt count under a database lock for the exact trimmed party name. Coordinate claim and release with this lock. | Three active claims succeed, a fourth gets `409 party_quest_limit_reached`, and releasing one frees a slot. Starting with two active claims, two simultaneous requests on different quests produce one success and one limit conflict. |
| 3 | GB-107 · Advertise a prize | Add an optional text prize to quest creation, persistence, and responses. | A posted quest with `"prize": "40 gold pieces"` shows that value on detail and applicable lists after restart. A quest posted without a prize still works. Claiming, releasing or reporting leaves the advertised prize intact. |
| 4 | GB-113 · Edit an open quest | Add a partial edit for title, description, region, difficulty, claim deadline and prize. Apply edits atomically with claims. | Editing the region changes which filter finds the quest without changing its posting order. Clearing the deadline makes an expired, unclaimed quest available again. Editing an actively claimed quest returns `409 quest_not_editable`. |

## Rules and HTTP examples

### Claim deadline

- Add optional `claimDeadline` to `POST /api/v1/quests` and quest responses. Accept an ISO 8601 timestamp with a time zone and return a UTC instant. Use the same microsecond precision as other stored timestamps and validate after normalization. A supplied deadline on create or edit must be strictly later than the decision time. An invalid timestamp or a supplied deadline at or before that time returns `400 invalid_request`.
- A quest is available when it has no active attempt and either has no deadline or the current time is strictly before the deadline. The existing open-board query retains its posting order and filters while applying that eligibility rule. Use one clock sample per browse. The detail route still shows an expired quest and its deadline. `OPEN` continues to mean that the quest has no active attempt.
- Keep the existing `quest_already_claimed` response while an attempt is active. For an unclaimed quest, check the deadline before the party limit. At or after the deadline, a claim returns `409 quest_expired` and creates no attempt. Expiration does not close an existing attempt. Release and reporting remain available. Releasing after expiry leaves the quest unavailable for a new claim until the deadline is extended or cleared.

### Party capacity

- Count attempts where `endedAt` is absent for the same trimmed and case-sensitive `partyName` already used by claim and party lookup. The count includes active claims whose deadlines elapsed. A released attempt stops counting immediately on commit. Reports belong to ended attempts and do not affect capacity.
- A party with three or more active attempts cannot take another quest. Return `409 party_quest_limit_reached` with no state change. Keep existing claims if an upgraded database already has a party above the limit. That party can release claims as usual and can claim again once its count is below three. A different party has its own independent limit.

### Prize and edits

- Use optional `prize` text of 1–200 characters after trimming. Display the supplied label with the quest in create, detail, browse and claim responses. Treat it as a description, so a phrase such as `40 gold pieces and a silver key` requires no amount, unit, or payout model. Omit `prize` and `claimDeadline` from responses when absent, following the existing optional field convention.
- Add `PATCH /api/v1/quests/{id}` with a JSON object. Return `200` with the updated quest. An omitted field retains its value. An explicit `null` clears an optional field. Reject `null` or blank values for title and description, invalid field values, an empty object and unknown or read-only fields with `400 invalid_request`. Apply all changes or none. An unknown valid UUID returns `404 quest_not_found`.
- Editing is available whenever the quest has no active attempt, including before the first claim, after release and after expiry. Validate a deadline only when the patch sets a new value. A patch can extend or clear an expired deadline, and a patch to another field can leave the expired deadline in place. An active attempt blocks edits with `409 quest_not_editable`. A repeated valid patch produces the same field values and creates no history record.

| Editable field | Why it belongs in this operation |
| --- | --- |
| `title`, `description` | Correct or clarify the posting. Keep the current required-field rules and limits. |
| `region`, `difficulty` | Fix how the board categorizes a quest. Keep the current region limit and difficulty values. |
| `claimDeadline` | Extend availability or clear a deadline. |
| `prize` | Update or clear the advertised prize. |

Quest ID, creation time, posting order, claim state, attempts and reports are read-only through this route. An edit changes the current posting, while existing attempts and reports retain their stored data.

Example create and subsequent edit:

```json
{"title":"The Bell Beneath the Marsh","description":"Find out why the hidden bell rings at dusk.","region":"Marsh","difficulty":"HARD","claimDeadline":"2030-03-15T18:00:00Z","prize":"40 gold pieces"}
```

```http
PATCH /api/v1/quests/{id}
Content-Type: application/json

{"difficulty":"MODERATE","claimDeadline":null,"prize":"40 gold pieces and a silver key"}
```

## Persistence and concurrency

1. Add forward Flyway migrations for nullable `claim_deadline` (`timestamptz`) and `prize`, plus storage for a lock row keyed by party display name. Existing rows receive no synthetic deadline or prize. Keep existing quest and attempt IDs, posting order and report data. Validate the migration on a seeded baseline database and a fresh database.
2. Use a transaction at the existing Read Committed isolation for claim and release. Acquire the quest row lock first, then acquire the party row lock before changing capacity. Create a missing party lock row with an atomic insert that tolerates conflicts, then lock that row. Keep the row for reuse. This row coordinates writes and does not introduce a party account. After acquiring the locks, count the party’s active attempts and persist a new attempt in the same transaction. Keep the existing per-quest uniqueness constraint. Apply the same lock order on release, using the active attempt’s stored party name.
3. Make the injected clock available at the claim decision inside the transaction. Sample it after waiting for the relevant locks and use it for both the deadline check and attempt start. This rejects requests that arrive before the deadline but gain the locks at or after it. Take the quest row lock for an edit, read the latest posting and active attempt, then validate and apply the patch in that transaction. In a claim-versus-edit race, an edit that commits first is visible to the claim. A claim that commits first blocks the edit.
4. Keep validation and partial-field presence handling at the HTTP boundary, with typed commands and domain rules for eligibility. Pass the browse time into the storage query and mirror capacity and deadline behavior in the in-memory test adapter. Extend the existing PostgreSQL adapter and keep JPA entities private. The existing active-party index supports the count query.

## Verification and handoff

- Use a fixed clock for before, exactly at, and after-deadline cases. Verify the previous API still works when the optional fields are absent. Check filtered board order, expired quest detail and release followed by report after expiry. Verify invalid deadlines, prizes and patches leave stored state intact.
- Exercise the database upgrade and persistence after restart. Test capacity with different parties, release and reclaim, and existing parties already over the limit. Use bounded concurrent PostgreSQL tests for the final capacity slot and claim versus edit. Include a test that holds a lock until the deadline so a queued claim cannot use an earlier clock sample. Verify unrelated parties can still make progress.
- Update the accepted domain contract and HTTP checks as each slice lands. Update the standalone Bruno posting and browse documentation and add one standalone PATCH request. Extend the scenario coverage for expiry, the fourth-claim conflict and rejected edits. Run the existing and new named test folders separately from the manual endpoints. [API collection policy](../API-COLLECTIONS.md)

From `app/`, run the fast suite and then the PostgreSQL suite with the dedicated integration datasource configured as described in the README.

```sh
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify
```

From `bruno/guild-board/`, select the scenario folders explicitly. Run writes against the disposable local database.

```sh
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run smoke quests validation availability --env local --bail
```

| Gate | Evidence |
| --- | --- |
| Java and local HTTP checks | PASS. 23 fast tests on Temurin 25.0.5.1, including exact deadline boundaries, partial edits, and claim limit error responses. |
| PostgreSQL migration, restart and concurrency | PASS. 28 integration tests against PostgreSQL 18.7 through Colima Compose. Verified a fresh migration, upgrade from seeded databases with claims and reports, persistence after restart, legacy parties above the cap, the final capacity slot race, edit versus claim, and expiration while waiting for the quest lock. |
| Bruno | PASS. CLI 4.4.0 ran 45 scenario requests and 69 tests against local PostgreSQL. All ten standalone operations also passed, including PATCH with a supplied quest ID. The scenarios include a fourth claim rejection, a released slot, expiration and editing. |
| Destination CI | Pending. Record the PR result separately from local verification. |

**Next pairing objective:** Run the updated availability workflow with the POD and record the destination PR checks and any onboarding gaps.
