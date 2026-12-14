# M1 · Quest board API

**Status:** Implemented and locally verified; independent newcomer verification remains pending. Owns GB-003, GB-004, GB-005, GB-007, and GB-006 from the [backlog](../BACKLOG.md).

## Starting point and outcome

This milestone starts with a verified local starter and Maven Wrapper. At kickoff, record the starting commit and inspect the starter's packages, dependencies, and checks. Deliver an in-memory Spring Boot quest board with the four routes defined in the [quest contract](../DOMAIN-DESIGN.md). Implement the quest capability using the [package layout](../ARCHITECTURE.md#package-layout), the [Java guidelines](../JAVA-GUIDELINES.md), and the [HTTP API guidelines](../API-GUIDELINES.md).

## Ordered work and acceptance

| Order | Story | Work | Verify |
| --- | --- | --- | --- |
| 1 | GB-003 | Define the quest and posting use case. Assign its ID and creation time on the server, save it in the in-memory store, and expose the creation route. | Valid input returns `201`, a detail location, and an open quest. Invalid input returns `400` and creates no record. |
| 2 | GB-004, GB-007 | Expose the open board and quest detail routes. Map unsupported filters, malformed IDs, and missing quests to the contract errors. | The empty board returns `[]`. Open quests appear in posting order. Reading by ID returns an existing quest in either state. |
| 3 | GB-005 | Implement the claim operation. Check the current state and write the claimed state as one atomic operation in the store. | A valid claim returns `200`. A missing quest returns `404`. Invalid input returns `400`. A second claim returns `409`. Overlapping claims yield one success and preserve the winning party. |
| 4 | GB-006 | Run the build and repeat the demo from a clean copy with a participant who did not build the feature. Record the observed results in [RESUME](../RESUME.md). | The participant can reproduce all four routes, the conflict, and the empty open board from the project instructions. |

Review the implemented package dependencies before closing the milestone. Keep quest rules in plain Java, HTTP DTOs in the HTTP adapter, and the concrete in-memory store behind its application port.

Use plain Java tests for the quest transition, a focused check for overlapping claims, and HTTP tests for response codes, validation, and the board flow. Use the [quest contract](../DOMAIN-DESIGN.md#http-contract) for exact fields and error codes.

## Acceptance demo

For the current PostgreSQL-backed app, first load configuration and start the database using the [README](../../README.md#local-development). Then run verification and start the app from `app/`. The evidence below records the earlier in-memory implementation.

```sh
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress spring-boot:run
```

In a second terminal, create a quest and browse the open board.

```sh
api=http://127.0.0.1:8080/api/v1

curl -si -X POST "$api/quests" -H 'Content-Type: application/json' \
  -d '{"title":"The Bell Beneath the Marsh","description":"Find out why the hidden bell rings at dusk."}'
curl -si "$api/quests?status=OPEN"
```

Expect `201` when posting and `200` with the quest in the list. Set `quest_id` to the ID from the response body. Use the same quest for both claims.

```sh
quest_id='<returned quest ID>'

curl -si "$api/quests/$quest_id"
curl -si -X POST "$api/quests/$quest_id/claim" -H 'Content-Type: application/json' \
  -d '{"partyName":"The Lantern Company"}'
curl -si -X POST "$api/quests/$quest_id/claim" -H 'Content-Type: application/json' \
  -d '{"partyName":"The Stonebridge Circle"}'
curl -si "$api/quests/$quest_id"
curl -si "$api/quests?status=OPEN"
```

Expect `200` with `OPEN` on the first read, `200` for the first claim, and `409` for the second claim. The final detail response still shows the Lantern Company. The final open list excludes this quest; it is `[]` if no other open quests exist.

## Acceptance ledger

| Gate | Evidence |
| --- | --- |
| Quest domain and HTTP contract checks | PASS: 18 tests covering transitions, posting clock/ID, order, HTTP validation/error/flow and health. |
| Overlapping claims preserve a single winner | PASS: 16 storage calls released through a latch; exactly one winner, stored party matches, quest leaves open list. |
| Demo from a clean copy | PASS: automated clean-copy build/demo and restart reset. Independent newcomer run pending. |

## Kickoff · 2026-12-08

Starting commit: `b80ed3c89bcbef1c4e669eadbd36504119b28748`; clean working tree. Read project/assistant instructions, README, handoff, roadmap/backlog, domain/API/Java/architecture/technology guides and both plans. Existing starter has one Boot entry point and health HTTP checks. No new dependencies are needed.

Implement immutable quest transitions, plain Java use cases and storage port, an insertion-ordered in-memory adapter with synchronized atomic operations, and HTTP request/response records plus Problem Details mapping. A single store lock is sufficient for this local exercise and keeps posting order and claim updates consistent; unrelated quest operations also serialize. Inject Clock and ID supplier at composition. Verify domain immutability, fixed-time posting, concurrent claims, transport boundaries and complete HTTP flow. Run clean-copy build/demo; independent newcomer/remote checks remain distinct.


## Verification and handoff · 2026-12-08

Ran `./mvnw --batch-mode --no-transfer-progress spotless:apply clean verify` from `app/` with Oracle OpenJDK 25+35-3488: 18 tests, zero failures/errors/skips. HTTP checks cover missing/blank/malformed input, trimmed limits, invalid UUIDs and filters, Location, server IDs/time, read/list/claim flow, repeated claims and Problem Details codes. Domain/use-case checks use fixed data and clock; concurrent storage claims use bounded latch/future waits. Existing Spotless Unsafe and Byte Buddy warnings remain as recorded in the starter plan. No dependencies or build pins changed.

A temporary clean copy including hidden guidance and executable wrapper passed clean verify. Its packaged app over loopback passed: empty board, post, browse, detail, first claim, losing claim, preserved winning detail and empty open list. Restart returned an empty board. This automated demo is separate from the still-pending independent participant run.

Reviewed dependency direction: plain Java domain/application; storage implements the application port; HTTP owns validated request/response records and errors; root composition supplies UTC clock and UUID source. Immutable values and synchronized store operations preserve ordering, snapshots and atomic claims. Strict UUID parsing rejects abbreviated values accepted by UUID.fromString. README uses capability names.

Remote CI, comprehensive destination scanning, IDE and fresh assistant-host checks remain pending. No commit/push performed. Next contribution: an independent participant follows README and demo from a fresh checkout, records setup gaps and captures destination CI results.
