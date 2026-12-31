# Episode 2 · Guild quest management

**Status:** M5 registry/roster operations and M6 guild-quest posting, qualified claims, release and history are implemented and locally verified. Outcome resolution and earnings remain planned, as do the independently deliverable geography and quest catalog/lifecycle capabilities. The [roadmap](ROADMAP.md#episode-2--guild-quest-management) assigns the work, and the [Phase 1 contract](DOMAIN-DESIGN.md) describes the existing v1 quest API.

## Outcome

A facilitator offers a quest on behalf of one guild. The current workflow publishes and discovers guild quests, qualifies registered parties, records claims, releases attempts, and preserves party history. Outcome resolution and gold earnings extend this workflow later. The [geography catalog](GEOGRAPHY-DESIGN.md) and [quest catalog and lifecycle enhancements](QUEST-ENHANCEMENTS-DESIGN.md) are additional capabilities of the same episode, with independently deliverable catalog stories. The episode exercises domain relationships, eligibility, and reliable writes in the existing Java and PostgreSQL application. A facilitator is a role in the exercise. Login, issuer permissions, multiple guilds, automatic promotion, individual class abilities, spending, and other income are outside this episode.

## Domain and ownership

| Concept | Meaning and ownership |
| --- | --- |
| Guild | One configured guild with a stable ID and display name. It registers adventurers and is the issuer of guild quests. The service supplies the issuer on posting. |
| Adventurer | A guild registration with a generated ID, required name, one class, and optional short description. Names may repeat. |
| Party | A registered group with a generated ID, name, guild, rank, and roster. Membership references an adventurer by ID. |
| Quest | The guild's posting with a generated ID, title, description, difficulty, and a whole-gold offer (`rewardGold`, zero for unpaid). It can carry a region label, deadline, and descriptive prize. The geography integration adds an optional target location by ID; see its design for compatible filtering. The posting owns availability. |
| Quest Attempt | A particular party's claim. Record the party ID, the name at claim time, start and end times, and promised gold at claim time. V2 M6 keeps released attempts in history; v1 reports remain in their legacy workflow. |
| Party quest statistics | A planned view over that party's guild attempts. It can return active, successful, failed, and released counts plus `questGoldEarned`, the sum of promised gold on successful attempts. |

### Class catalog

Classes describe adventurers and give the roster variety. Each adventurer picks one. A party may have several adventurers of the same class. The groups are for browsing the catalog.

| Specialty | Classes |
| --- | --- |
| Combat | Fighter (`FIGHTER`), Guardian (`GUARDIAN`), Duelist (`DUELIST`), Archer (`ARCHER`) |
| Exploration | Scout (`SCOUT`), Hunter (`HUNTER`), Rogue (`ROGUE`), Beastkeeper (`BEASTKEEPER`) |
| Magic and craft | Mage (`MAGE`), Elementalist (`ELEMENTALIST`), Enchanter (`ENCHANTER`), Alchemist (`ALCHEMIST`) |
| Party support | Healer (`HEALER`), Bard (`BARD`), Tactician (`TACTICIAN`), Smith (`SMITH`) |

### Roster and eligibility

- An adventurer can belong to one party at a time. Create a party with a founding member. A party may have one to five members and needs two to claim a quest. Reject removing its last member. Duplicate additions to the same roster leave it unchanged.
- The guild starts parties at Bronze and sets rank manually. Bronze allows Easy, Silver allows Easy and Moderate, and Gold allows all three difficulties. Rank changes affect subsequent claims. The rank belongs to the party.
- A party can hold up to three active attempts. A quest can have one active attempt. A claim requires an open quest before its deadline, a registered party in the same guild, a roster of two to five, sufficient rank, and an available slot. Evaluate eligibility and write the attempt as one operation.
- A party's roster stays fixed while it holds any active attempt. Release or resolution frees one slot. A deadline prevents new claims and leaves active attempts valid until they end.

### Quest and attempt lifecycle

Posting, discovery, claiming and release are implemented. The outcome rows below describe the later resolution behavior; v2 M6 does not resolve attempts or calculate earnings.

| Action | Quest | Attempt and earnings |
| --- | --- | --- |
| Post | `OPEN` | Starts with an empty attempt history. |
| Claim | `CLAIMED` | Start an active attempt and capture the promised gold. |
| Release | `OPEN` | End as `RELEASED`. Record no earnings. |
| Resolve as success | `COMPLETED` | End as `SUCCEEDED` and count the promised gold once. |
| Resolve as failure | `OPEN` | End as `FAILED` and keep the report. Record no earnings. |

The quest enhancement design extends the lifecycle with explicit cancellation of open guild quests and defines editing. Those operations and the outcome extension remain separate from the current claim/release workflow.

After release or failure, the quest appears on the available board only when its deadline still allows claims. Success must persist completion, end the attempt, and free the party's slot in one transaction. A failed write leaves all three unchanged. A completed quest stays available by ID and remains off the open board after restart. A terminal attempt stays in history. Releasing or resolving it again returns a conflict and preserves the original result. Success is the only paying outcome in this episode. Phase 1 keeps its existing report outcomes, including partial success.

## HTTP boundary and upgrade

The guild workflow uses `/api/v2` because claim identity and the meaning of an outcome change. Phase 1 clients keep their existing `/api/v1` paths and behavior. Each quest belongs to one workflow. Existing records and quests posted through v1 are Phase 1 records. Quests posted through v2 are guild records. Each version lists and acts on quests in its own workflow, and a detail or write request for a quest in the other workflow returns `404`. That keeps name-based claims from bypassing v2 rules. See [decisions](DECISIONS.md).

Add forward migrations that preserve existing quest IDs, posting order, attempt IDs, names, and reports. Default existing quests to the legacy workflow when adding the workflow discriminator. A display name from v1 never assigns an old attempt to a registered party. Legacy claims remain actionable through v1, and legacy prize text remains a label. The v2 quest carries its own numeric gold amount. This gives the release an upgrade path without guessing which older party names refer to a new roster.

| Flow | Implemented and planned operations |
| --- | --- |
| Guild and registration | Current: `GET /api/v2/guild`, `GET /api/v2/adventurer-classes`, `POST /api/v2/adventurers`, `GET /api/v2/adventurers/{id}` |
| Party roster and rank | Current: `POST /api/v2/parties`, `GET /api/v2/parties/{id}`, `POST /api/v2/parties/{id}/members`, `DELETE /api/v2/parties/{id}/members/{adventurerId}`, `PUT /api/v2/parties/{id}/rank` |
| Guild quests | Current: `POST /api/v2/quests`, `GET /api/v2/quests`, `GET /api/v2/quests/{id}`, `POST /api/v2/quests/{id}/claim` with `partyId`, `POST /api/v2/quests/{id}/attempts/{attemptId}/release`, and `GET /api/v2/parties/{id}/quest-attempts` |
| Outcome and earnings | Planned: `POST /api/v2/quests/{id}/attempts/{attemptId}/resolve`, `GET /api/v2/parties/{id}/quest-stats` |

Return attempt IDs, quest IDs, timestamps, active/released status and the party snapshot in party history. Use [HTTP conventions](API-GUIDELINES.md); the accepted v2 payloads and error codes are recorded in the [qualified quest claim contract](development/M6-qualified-quest-claims.md). For claims, distinguish an unknown resource from an ineligible roster or rank, an expired quest, or exhausted party capacity. The Phase 1 quest edit route remains available in v1. The [quest enhancement design](QUEST-ENHANCEMENTS-DESIGN.md) owns v2 editing, cancellation and template publication. The core workflow does not require the template or geography catalogs.

## Acceptance demo

1. Read the guild and register Mira Ashwood as a Scout. Form the Bronze Lantern Company with Mira and post **The Bell Beneath the Marsh** as Easy for 80 gold.
2. Claim with the party ID. The one-person roster is rejected. Add a second adventurer and claim successfully. A separate Moderate quest remains outside the party's rank.
3. Resolve the Easy attempt as successful. Read a completed quest, one successful attempt, and 80 quest gold earned. Repeat resolution and confirm the conflict leaves the total at 80. Restart the app and confirm the quest still appears as completed by ID, stays off the open board, and rejects a new claim.
4. Upgrade a seeded v1 database and read its original claim and report. On an open v2 quest, try a valid name-based v1 claim and expect `404`. Read the v2 quest to confirm it is still open and has no active attempt. Check that each version lists only its own quests and rejects detail and write requests for the other workflow.
