# Backlog

## Phase 1 · Starter and quest API

| ID | Story | Dependencies | Acceptance example | Done |
| --- | --- | --- | --- | --- |
| GB-001 | Run the Spring Boot starter from a clean copy. | None | Java 25 and the wrapper select the documented versions. `clean verify` passes with formatting and a health test. Running the process exposes loopback health with `UP`. The plan records resolved versions, warning review and advisory evidence. | Yes |
| GB-002 | Pair and verify from the project directory. | GB-001 | A participant can follow local guidance and run the same check from a copied folder. Assistant discovery and CI each have a result or a pending reason. The copied project files use neutral identifiers and local paths. | No |
| GB-003 | Post a quest. | GB-001 | Valid input returns `201` with a detail location, generated ID, server creation time, and an `OPEN` quest. A blank title returns `400` without creating a quest. | Yes |
| GB-004 | Browse open quests. | GB-003 | An empty board returns `[]`. A newly posted quest appears in the open list. An unsupported filter returns `400`. | Yes |
| GB-005 | Claim a quest. | GB-003 and GB-004 | First claim returns `200` and removes the quest from the open list. An unknown UUID returns `404`. An invalid request returns `400`. A second claim returns `409` and preserves the first party. | Yes |
| GB-007 | Read a quest by ID. | GB-003 | The detail route returns the current quest whether it is open or claimed. A malformed ID returns `400`. An unknown valid ID returns `404`. | Yes |
| GB-006 | Run the baseline demo as a newcomer. | GB-002, GB-003, GB-004, GB-005, GB-007 | A second participant follows the README from a fresh copy, runs the suite, and demonstrates post, browse, detail, claim, and conflict. | No |

The [domain guide](DOMAIN-DESIGN.md#http-contract) owns field rules, HTTP mappings and worked examples. Keep the active plan's implementation work tied to these IDs.

## Phase 1 · Quest storage and extensions

See the [roadmap](ROADMAP.md) for milestone assignments.

| ID | Idea | Skill to practise | Done |
| --- | --- | --- | --- |
| GB-101 | Filter open quests by region or estimated difficulty (`EASY`, `MODERATE`, `HARD`). Difficulty describes the expected challenge. | Query validation and combinable filters | Yes |
| GB-102 | List claimed quests for a party. | Read contracts and entity relationships | Yes |
| GB-103 | Release a claim so another party can take it. Represent each playthrough as a distinct attempt with a party, a start, and an end. Keep at most one active attempt per quest. | State transitions and historical records | Yes |
| GB-104 | Record how a quest attempt ended. A report can record `SUCCESS`, `PARTIAL_SUCCESS`, or `FAILURE`, a short account, and the time it was recorded. The Lantern Company can succeed at silencing the bell and still record a character death in its account. | Workflow and outcome modeling | Yes |
| GB-105 | Add deadlines that stop claims once a quest has expired. | Clock injection and boundary tests | Yes |
| GB-106 | Limit a party to three active quests. Releasing a claim frees a slot. | Invariants across records | Yes |
| GB-107 | Let a quest advertise an optional prize description. | Optional quest metadata | Yes |
| GB-110 | Exercise and diagnose concurrent HTTP claims with a repeatable scenario. | Concurrency verification of the baseline's existing one-winner rule | Yes |
| GB-111 | Store quests in PostgreSQL. Verify the same HTTP contract, data surviving a restart, and one winner under concurrent claims. | Persistence, migrations, and transactions | Yes |
| GB-113 | Edit the title, description, region, difficulty, claim deadline or prize of a quest with no active attempt. | Partial updates and state rules | Yes |

## Episode 2 · Guild quest management

The [Episode 2 design](EPISODE-2-DESIGN.md) owns the proposed rules and HTTP surface. Stories are sequenced by the roadmap; completed local acceptance is marked Done.

| ID | Story | Dependencies | Acceptance example | Done |
| --- | --- | --- | --- | --- |
| GB-201 | Read the configured guild and its class catalog. | Phase 1 database | A fresh database and an upgraded database expose the same guild identity and 16 classes. Existing quest, attempt, and report data remains accessible. | Yes |
| GB-202 | Register and view an adventurer. | GB-201 | Register a Scout with a name and optional description. The profile uses a generated ID. An unknown class returns `400`. | Yes |
| GB-203 | Form a party and manage its roster. | GB-202 | Create a Bronze party with one adventurer. Add and remove members. A sixth member or an adventurer already in another party is rejected. Two parties racing for the same adventurer leave one membership. | Yes |
| GB-204 | View a party and set its rank. | GB-203 | Read the roster with stable adventurer IDs and change the party's rank to Silver. An unsupported value returns `400`. | Yes |
| GB-205 | Post and browse quests offered by the guild. | GB-201 | A guild quest has an issuer, difficulty, and numeric gold offer. The board lists available quests in posting order and can filter by region or difficulty. Each API version lists only its own quests and returns `404` for a cross-version detail request. | No |
| GB-206 | Claim a guild quest with a qualified party. | GB-203, GB-204, GB-205 | A one-person party is denied. An eligible Bronze party can claim Easy and is denied Moderate. The fourth active claim is rejected. A race for the same quest leaves one winner. Cross-version writes return `404`. In particular, a valid name-based v1 claim against an open v2 quest leaves it open with no attempt. | No |
| GB-207 | Release a guild claim and read a party's attempts. | GB-206 | Release frees one slot and leaves the attempt in history. A later claim receives a different ID. Roster changes conflict until the party releases or resolves its last active attempt. | No |
| GB-208 | Resolve an active guild attempt with an outcome. | GB-206, GB-207 | Success completes the quest, ends the attempt, and frees the party slot atomically. After restart, the quest stays off the open board and rejects another claim. Failure retains its report and permits another claim if the quest is still available. A repeated result preserves the first outcome. | No |
| GB-209 | Read a party's quest results and gold earned. | GB-208 | A successful 80-gold attempt adds 80. A retry, release, or failure adds zero. An older name-based report contributes no registered-party earnings. | No |
| GB-210 | Reproduce the Episode 2 workflow from a clean copy. | GB-205 through GB-209 | A contributor forms a party, observes a rejected claim, qualifies, claims, resolves, and reads the resulting stats. The verification also exercises a seeded Phase 1 database and the original contract. | No |
