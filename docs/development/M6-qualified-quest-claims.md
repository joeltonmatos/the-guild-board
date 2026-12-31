# M6 · Qualified quest claims

**Status:** GB-205 through GB-207 are implemented and verified locally through migration V12. The complete v2 claim/release/history flow preserves v1 behavior. Destination CI remains separate. Owns GB-205, GB-206, and GB-207 in the [backlog](../BACKLOG.md).

## Scope and starting point

This milestone adds guild quest posting and discovery, qualified claims by registered party ID, release, and party attempt history. The [Episode 2 design](../EPISODE-2-DESIGN.md) owns the business rules. Keep the existing name-based `/api/v1` workflow and its data unchanged; guild quests use `/api/v2` and remain isolated from legacy quests.

The M5 guild, adventurer, party, roster, and rank capabilities are the prerequisite. The schema was through V10 at kickoff; V11 adds the `LEGACY`/`GUILD` workflow marker and publication fields, while V12 adds party/reward snapshots and active party reservations. Existing quest, attempt, and report IDs, posting order, names, and reports are preserved; never infer a registered party from an old party name. Keep GB-208–210 (outcomes and earnings), geography, and quest templates out of this milestone.

## Architecture and coordination decisions

- The quest use case owns and coordinates the guild-quest workflow. It uses narrow party application contracts; it must not import party JPA entities or repositories.
- Keep dependencies acyclic. Party owns roster, rank, membership, and its coordination state; quest owns postings, attempts, and attempt history.
- A claim or release coordinates atomically in one transaction. Acquire the quest lock first, then the stable party identity lock. Re-evaluate the deadline, roster, rank, and active-attempt capacity after acquiring the required locks.
- A successful claim snapshots the party ID, the party name at claim time, and the quest's offered gold. Release ends that same attempt and frees one party slot. A failed operation leaves both capabilities unchanged.
- While any guild attempt is active for a party, adding or removing roster members conflicts. A rank change may still be made and affects later claims only.

## HTTP contract

Use JSON, strict UUIDs, camel-case field names, UTC instants in responses, and Spring Problem Details with a stable `code` extension. Invalid transport input returns `400 invalid_request`; unknown resources return `404`; eligibility and lifecycle conflicts return `409` with the codes below. Every failed write leaves quest, attempt, capacity, and roster state unchanged.

### Quest resource

`GuildQuestResponse` contains `id`, `issuerGuildId`, `title`, `description`, `difficulty`, `rewardGold`, `createdAt`, and `status`. It includes `region`, `claimDeadline`, and `prize` only when present. While claimed, it also includes `activeAttemptId`, `claimedByPartyId`, and `claimedByPartyName`; those fields are omitted when there is no active attempt. Quest status is `OPEN` or `CLAIMED`. Expiration does not change `OPEN` on detail; it only prevents new claims and removes the quest from the available board.

| Method and path | Request and success | Expected failures |
| --- | --- | --- |
| `POST /api/v2/quests` | `title`, `description`, `difficulty`, and `rewardGold`; optional `region`, `claimDeadline`, and `prize`. Return `201` with `GuildQuestResponse` and `Location: /api/v2/quests/{id}`. The issuer is the configured guild; clients cannot supply it. | `400 invalid_request` for malformed JSON, missing/invalid fields, unsupported difficulty, negative/non-integer gold, or an invalid deadline. |
| `GET /api/v2/quests` | Return `200` with available guild quests in publication order; an empty board is `[]`. Optional `region` and `difficulty` filters combine with AND. | `400 invalid_request` for a blank/overlong region or unsupported difficulty. |
| `GET /api/v2/quests/{id}` | Return `200` with the quest whether open, claimed, or expired. | `400 invalid_request` for a malformed UUID; `404 quest_not_found` for an unknown ID or a legacy v1 quest. |
| `POST /api/v2/quests/{id}/claim` | JSON body `{"partyId":"<uuid>"}`. Return `200` with `GuildQuestResponse` showing the active attempt and party snapshot. | `400 invalid_request` for malformed IDs/body; `404 quest_not_found` or `404 party_not_found`; `409 quest_already_claimed`, `409 quest_expired`, `409 party_not_eligible`, `409 party_rank_insufficient`, or `409 party_quest_limit_reached`. |
| `POST /api/v2/quests/{id}/attempts/{attemptId}/release` | Return `200` with the quest reopened and no active-attempt fields. The attempt remains in history as `RELEASED`. | `400 invalid_request` for malformed UUIDs; `404 quest_not_found` or `404 quest_attempt_not_found` for an unknown or unrelated attempt; `409 quest_attempt_ended` for a repeated release. |
| `GET /api/v2/parties/{id}/quest-attempts` | Return `200` with the party's attempts in chronological order, oldest first; an empty history is `[]`. | `400 invalid_request` for a malformed UUID; `404 party_not_found` for an unknown party. |

`QuestAttemptResponse` contains `id`, `questId`, `partyId`, `partyName`, `promisedGold`, `startedAt`, and `status`; include `endedAt` only after release. Attempt status is `ACTIVE` or `RELEASED` in M6. Do not add outcome, report, completion, or earnings fields; those belong to M7.

### Validation and business rules

- Trim supplied strings. `title` is required and 1–120 characters, `description` is required and 1–1,000 characters, `region` is optional and 1–80 characters, and `prize` is optional and 1–200 characters. Omitted or `null` optional fields are absent; supplied blank text is rejected with `400 invalid_request`, matching the current quest API conventions.
- `difficulty` is exactly `EASY`, `MODERATE`, or `HARD`. `rewardGold` is a whole, non-negative 32-bit integer (`0` through `2,147,483,647`); zero means unpaid. No payout or gold balance is implemented in M6.
- `claimDeadline` is optional ISO 8601 with an offset, stored at PostgreSQL microsecond precision, and returned as UTC. A supplied deadline must be strictly in the future at posting time. At claim time, compare against a clock sample taken after the required locks are acquired.
- The board contains only guild quests with no active attempt and no elapsed deadline. It is ordered by persisted publication order. Region filtering follows the existing v1 semantics: trimmed, case-insensitive whole-label match; difficulty is an exact enum match. Detail can still return an expired quest.
- A claim requires an existing party from the same configured guild, two to five current members, an allowed rank, an open guild quest before its deadline, and fewer than three active attempts for that party. `BRONZE` allows `EASY`; `SILVER` allows `EASY` and `MODERATE`; `GOLD` allows all three difficulties.
- For a request with valid syntax, resolve the quest/workflow first (`quest_not_found` for a v1 quest), then the party (`party_not_found`). Once coordinated, check an already-active quest, deadline, guild/roster eligibility, rank, then party capacity. These checks occur before creating an attempt.
- Releasing an active attempt remains valid after its quest deadline. It ends the attempt and frees capacity; the quest is still absent from the available board if its deadline has elapsed. Releasing an ended attempt never changes a later attempt.
- Any roster add/remove while a party has at least one active guild attempt returns `409 party_roster_locked`. Removing a member or changing rank must not bypass claim coordination. Repeated roster changes after all attempts end follow the existing M5 contract.
- A v1 operation against a guild quest, or a v2 detail/write against a legacy quest, returns `404` and does not mutate either workflow. v1 list and claimed-quest reads remain v1-only.

## Ordered learning and delivery slices

Implement the slices below in order, keeping each change focused and running its relevant checks. For this guided implementation, the pairing partner explained the concepts, decisions, changed files, and observed results in Portuguese; the final handoff walks through the complete flow for follow-up questions.

| Story | Suggested progression | Acceptance evidence |
| --- | --- | --- |
| GB-205 | Domain, application service, in-memory/JPA stores, `POST`, list/detail reads, filters, and V11 are implemented. | Posting validation, `201`/`Location`, persistence, list/detail ordering and filters, V10 upgrade, and v1/v2 isolation passed focused HTTP/PostgreSQL checks; Bruno passed 78 requests/102 tests. |
| GB-206 | Domain rules and the narrow party application contract are implemented. `POST /api/v2/quests/{id}/claim` coordinates quest-then-party locks and persists attempt plus reservation in one transaction. | One-person/wrong-rank/expired/capacity cases fail without mutation; valid claims snapshot party identity and gold; PostgreSQL tests prove one winner per race, no partial write, capacity three, and roster lock. `QuestPostgresIT` verifies V10 upgrade and v1 regression. |
| GB-207 | Release and party history are implemented; the transaction ends an attempt, deletes its active reservation, and permits roster changes after the last active attempt. | Repeat release returns `409` without mutation; history retains `RELEASED` attempts chronologically; reclaim receives a new ID; roster changes block while claimed and work after release. HTTP, PostgreSQL, restart, v1 regression and Bruno checks passed. |

GB-205 through GB-207 are complete locally. Outcome resolution, earnings, geography, and templates remain outside this plan.

## Verification and handoff

- Begin with focused domain/service tests and corresponding HTTP tests. Check statuses, `Location`, response fields, stable problem codes, and absence of mutation on failures.
- For migration and persistence, use only the disposable `postgres-it` database. Verify a fresh schema, upgrade from V10, restart persistence, and legacy v1 quest/attempt/report behavior.
- For atomic claims, use PostgreSQL concurrency tests with independent requests: two parties for one quest, and two quests competing for a party's last slot. Verify one winner, no partial attempt, no capacity overflow, and no roster mutation while a claim is active.
- Update standalone requests, Bruno scenarios, and `coverage.md` when each HTTP behavior is implemented, following [API collection policy](../API-COLLECTIONS.md) and the [Bruno skill](../../.github/skills/bruno-collections/SKILL.md). Preserve the existing v1 workflows.
- Record actual local commands/results separately from destination CI. Update [RESUME](../RESUME.md) when implementation evidence exists; do not report planned checks as passed.

| Acceptance gate | Evidence |
| --- | --- |
| Contract reviewed and agreed | Approved by the user on 2026-12-28; implementation follows the agreed v1/v2 isolation and M6 scope. |
| GB-205 posting, reads, migration, and v1 isolation | Verified locally: focused HTTP/PostgreSQL checks, V10 upgrade, and Bruno collection. |
| GB-206 eligibility, atomic claim, and PostgreSQL races | Verified locally: same-quest and last-party-slot races each left one winner; capacity stayed at three and v1 data remained isolated. |
| GB-207 release, history, and roster coordination | Verified locally: repeat-safe release, party history, roster lock/unlock, a new attempt ID after reclaim, and restart persistence. |
| Full M6 local verification | `./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify`: 66 regular and 63 PostgreSQL tests passed. Bruno CLI 4.4.0: 91 requests/115 checks; six new M6 standalone requests passed (five publication/claim/release, one party history). |
| Destination CI and independent onboarding | Pending; report host CI and clean-checkout onboarding separately from these local results. |