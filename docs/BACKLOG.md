# Backlog

## Baseline stories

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

## Ideas for exploration

See the [roadmap](ROADMAP.md) for ideas selected for a milestone.

| ID | Idea | Skill to practise | Done |
| --- | --- | --- | --- |
| GB-101 | Filter open quests by region or estimated difficulty (`EASY`, `MODERATE`, `HARD`). Difficulty describes the expected challenge. | Query validation and combinable filters | Yes |
| GB-102 | List claimed quests for a party. | Read contracts and entity relationships | Yes |
| GB-103 | Release a claim so another party can take it. Represent each playthrough as a distinct attempt with a party, a start, and an end. Keep at most one active attempt per quest. | State transitions and historical records | Yes |
| GB-104 | Record how a quest attempt ended. A report can record `SUCCESS`, `PARTIAL_SUCCESS`, or `FAILURE`, a short account, and the time it was recorded. The Lantern Company can succeed at silencing the bell and still record a character death in its account. | Workflow and outcome modeling | Yes |
| GB-105 | Add deadlines that stop claims once a quest has expired. | Clock injection and boundary tests | No |
| GB-106 | Limit the number of active quests a party can hold. | Invariants across records | No |
| GB-107 | Award reputation once for each completed quest. | Idempotency | No |
| GB-108 | Require parties to complete prerequisite quests. | Dependency rules and test fixtures | No |
| GB-109 | Show a quest's timeline. | History and read models | No |
| GB-110 | Exercise and diagnose concurrent HTTP claims with a repeatable scenario. | Concurrency verification of the baseline's existing one-winner rule | Yes |
| GB-111 | Store quests in PostgreSQL. Verify the same HTTP contract, data surviving a restart, and one winner under concurrent claims. | Persistence, migrations, and transactions | Yes |
| GB-112 | Generate a quest draft with a title and description. A facilitator reviews the draft and publishes it through the ordinary quest validation. | AI-assisted authoring and human review | No |
| GB-113 | Edit the title or description of an open quest. | Partial updates and state rules | No |
