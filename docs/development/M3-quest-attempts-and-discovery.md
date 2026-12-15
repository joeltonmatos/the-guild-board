# M3 · Quest attempts and discovery

**Status:** Implemented and locally verified on 2026-12-15. Destination CI remains pending. Owns GB-102, GB-103, GB-101 and GB-104 from the [backlog](../BACKLOG.md). The [domain guide](../DOMAIN-DESIGN.md#http-contract) describes the delivered API.

## Starting point and outcome

Planning baseline: `6d500a2686de98e9afa9c1bb2e9365027519a251`. Reviewed the quest domain record, service and storage port, controller and routes, JPA storage adapter and initial Flyway migration, and the [PostgreSQL milestone evidence](M2-postgresql-quest-storage.md#evidence-and-handoff). The database currently stores the active party on the quest. It has no attempt ID, claim timestamp or history. The open board sorts by posting order. The current browse route accepts `status=OPEN` or an omitted status.

A party can find its active claims. It can release a claim so another party can take the quest while the previous attempt remains available for reporting. Facilitators can narrow the open board by region and estimated difficulty. Participants can record a structured outcome and a short account for a completed attempt.

Start from the integrated PostgreSQL baseline. Use JDK 25 and the [local database and disposable test setup](../../README.md#verification-and-database-lifecycle). Keep the work in the quest capability, including attempt rules, query use cases and storage adapters. Keep JPA mappings private to the storage adapter and mirror the behaviors in the in-memory test store. Separate party or guild registries, authentication, timelines, reputation, metadata editing, and deployment work are outside this milestone.

## Ordered work and acceptance

| Order | Story | Implementation slice | Acceptance example |
| --- | --- | --- | --- |
| 1 | GB-102 · List claimed quests for a party | Add a party-specific read using existing claim data. Keep the result in posting order and leave the open-board route's status behavior intact. | The Lantern Company sees only its active claims. An unknown party gets `200 []`. A blank or overlong party name gets `400`. The query leaves quest state unchanged. |
| 2 | GB-103 · Release a claim and preserve the attempt | Introduce attempt IDs and history, migrate existing active claims, and update claim, party listing and release together. | Releasing the Lantern Company's attempt puts the quest back in its original posting order and removes it from the party's active claims. The Stonebridge Circle can take it under a new attempt ID. Retrying the old release leaves the new claim intact. |
| 3 | GB-101 · Filter the open board | Add optional region and estimated difficulty when posting, and apply either or both filters to open quests. | `region=marsh&difficulty=HARD` returns only matching open quests in posting order. Each filter works alone. A blank region or an unknown difficulty gives `400`. Older quests remain on the unfiltered board. |
| 4 | GB-104 · Record an attempt report | Store one report per ended attempt and provide a detail route to retrieve it. Keep ending an attempt and reporting on it as separate operations under this lifecycle. | Record `SUCCESS` and an account mentioning a character death for the Lantern Company's ended attempt. Read the result after restart. A second report gets `409`, and the Stonebridge Circle's active claim is unaffected. |

## API and lifecycle

Keep the existing `/api/v1/quests` write, browse, claim and detail routes. Preserve current success codes, existing fields and unfiltered browse behavior. A claim against an active claim still returns `409 quest_already_claimed`, including when the same party tries again. Release allows a later claim for the same quest. The domain guide now describes the one-active-attempt rule.

### Party claims and attempts

- Add `GET /api/v1/quests/claimed?partyName=The%20Lantern%20Company`. Return the existing quest response shape in original posting order. Trim the display name, limit it to 80 characters, and match it exactly after trimming, including case. A party name is descriptive data. A missing, blank or overlong value returns `400 invalid_request`.
- A successful claim creates an attempt with a UUID, party name and server-assigned UTC `startedAt`. Add an optional `activeAttemptId` to claim and quest responses so callers can address the specific attempt. After release, the original quest keeps its ID, creation time and posting order. It returns to `OPEN` with `claimedBy: null` and no active attempt ID.
- Add `POST /api/v1/quests/{questId}/attempts/{attemptId}/release`. Release the specified active attempt, set its server-assigned UTC `endedAt`, and return the updated quest with `200`. Use `400 invalid_request` for malformed IDs, `404 quest_not_found` for an unknown quest, and `404 quest_attempt_not_found` for an unknown attempt or one belonging to another quest. A repeated release or a request to release an older attempt returns `409 quest_attempt_ended` and leaves current state intact.

### Open-board filters

- Add optional `region` and `difficulty` to `POST /api/v1/quests`. Existing posting bodies remain valid. Use a trimmed region label of 1–80 characters, exact matching ignoring case, and difficulty values `EASY`, `MODERATE` and `HARD`. Reject blank region and invalid difficulty when supplied. Expose supplied values as optional response fields.
- Add both query parameters to the open-board route. Combine them with AND when both are present. Quests without a value never match a filter for that field. The route continues to exclude claimed quests and preserve posting order. Region is a label at this stage. A region registry is outside scope.

### Attempt reports

- Add `POST /api/v1/quests/{questId}/attempts/{attemptId}/report` with a body such as `{"outcome":"SUCCESS","account":"Silenced the bell. A character died during the escape."}`. Require one of `SUCCESS`, `PARTIAL_SUCCESS`, or `FAILURE` and a trimmed account of 1–1,000 characters. The server supplies a UTC `recordedAt`. Return `201` with `Location` pointing to the same path. `GET` at that path returns the persisted report with `200`.
- An attempt must have ended before it can be reported. A release ends the attempt and reopens the quest. Recording a report leaves the quest and any newer attempt unchanged. A report on an active attempt returns `409 quest_attempt_active`. A duplicate report returns `409 quest_report_exists`. Use the same ID validation and ownership errors as release. Return `404 quest_report_not_found` when a known attempt has no report. Invalid bodies return `400 invalid_request` and rejected writes leave stored state intact.
- Release and reporting are separate operations in this milestone. A `SUCCESS` report describes the attempt and leaves the quest eligible for another claim.

## Persistence and concurrency

1. Add new Flyway migrations and keep the applied initial migration intact. Introduce an attempt table keyed by attempt UUID and linked to quest UUID, with party, `started_at` and `ended_at`. Backfill one active attempt per already claimed quest. The original claim time is unavailable, so allow an unknown start time for migrated attempts and always require a server-supplied start in the new claim path. Leave existing open quests without an attempt. Verify this upgrade against seeded data from the current schema and a fresh database.
2. Treat the active attempt as the source for `CLAIMED` and `claimedBy` once the attempt migration lands. Switch claim, browse, detail, release and party listing together. Keep the original quest posting sequence for ordering. Remove the old claim columns and related constraint or indexes only after the new mapping and backfill replace them in the same planned rollout. Recreate or replace any affected query indexes based on the new read paths.
3. Enforce at most one active attempt per quest with a PostgreSQL partial unique index covering attempts with `ended_at IS NULL`. Use the quest row lock in one transaction for claim and release, and use the same lock order for report writes. Enforce one report per attempt with a unique key and foreign key. Validate attempt ownership and eligibility within the write transaction. Map competing requests to the documented outcomes and preserve microsecond UTC precision.
4. Store region and difficulty as nullable quest metadata. Leave existing rows without invented defaults. Keep outcome, account and recorded time with the report. Use domain values at the application boundary and map to JPA entities in the storage adapter.

## Verification and handoff

- Add plain Java tests for release and report eligibility, state transitions, and duplicate or stale writes. Extend HTTP tests for the new routes, optional fields, query combinations, status codes, `Location` and Problem Details. Keep existing post, browse, detail and claim regressions running.
- Against real PostgreSQL, cover fresh migration and upgrade from seeded baseline data, active-party lookup, original posting order across release, attempt and report durability after restart, and database constraints. Exercise competing claims and release-versus-claim requests with controlled ordering. Assert a stale release cannot end a newer attempt and competing report writes keep one report.
- Demonstrate posting a `HARD` quest in `marsh`, filtering it, claiming it as the Lantern Company, listing and releasing that attempt, then claiming it as the Stonebridge Circle. Report the earlier attempt and read the result without changing the newer claim. Update the domain guide and affected executable examples alongside implementation using the [API collection policy](../API-COLLECTIONS.md).

From `app/`, run the fast suite, then run the integration suite with the dedicated disposable database configured as described in the README.

```sh
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify
```

| Gate | Evidence |
| --- | --- |
| Local fast suite and demo | PASS. 20 fast tests verified the contract and domain transitions. Bruno CLI 4.4.0 passed all 31 requests and 55 tests against the isolated PostgreSQL database, including filtering, claim, release, reclaim and report. |
| PostgreSQL upgrade, restart and concurrency | PASS. 21 integration tests on PostgreSQL 18.7 in isolated Colima Compose using Temurin 25.0.5.1. Applied all migrations to a fresh database and upgraded an isolated schema seeded with a baseline claim. Verified attempt and report persistence after application restart, one winner for concurrent claims and reports, and safe release against a competing or newer claim. |
| Destination CI | Pending. Record the PR checks separately from local results. |
| Independent onboarding and host checks | Existing follow-ups are tracked in [RESUME](../RESUME.md). |

**Next pairing objective:** Walk through the new flow with the POD and capture the destination PR checks. Pick the next feature from the backlog after that verification.
