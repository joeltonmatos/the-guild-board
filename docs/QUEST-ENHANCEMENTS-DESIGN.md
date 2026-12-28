# Quest catalog and lifecycle enhancements

## Purpose

Facilitators need reusable quest ideas and the ability to maintain the guild board when circumstances change. Templates are independent catalog entries. Published quests own their state, identity, and historical attempts. Editing and cancellation extend the registered-party workflow in the [guild quest design](EPISODE-2-DESIGN.md). The [development plan](development/M9-quest-catalog-and-lifecycle-enhancements.md) specifies the implementation sequence and verification. The [backlog](BACKLOG.md#quest-catalog-and-lifecycle-enhancements) defines story dependencies.

Preserve all Phase 1 behavior, including its existing PATCH route, legacy region labels, and separate outcome reporting semantics. No AI generation, recurring quest scheduler, permissions, template engine, inventory, or physical deletion is in scope.

## Quest template

The `questtemplate` capability owns independent templates, their maintenance and active discovery. No guild or party ID is required to create or maintain a template in this single-guild exercise. A template cannot be claimed and does not carry an attempt, a deadline, a fixed location or earnings.

| Field | Rule |
| --- | --- |
| id | Generated UUID |
| name | Required display name, 1–80 characters; duplicates allowed |
| description | Purpose of the template, 1–1,000 characters |
| category | Required stable category code |
| suggestedTitle | Required default quest title, 1–120 characters |
| suggestedDescription | Required default quest description, 1–1,000 characters |
| defaultDifficulty | EASY, MODERATE or HARD |
| defaultRewardGold | Whole gold from 0 to 2,147,483,647, shared with direct v2 posting |
| tags | Optional distinct lowercase hyphenated labels, up to ten of 40 characters |
| active | Server-controlled; true at creation |
| createdAt, updatedAt | Server-controlled UTC instants |

| Category | Example template |
| --- | --- |
| EXPLORATION | Survey the forgotten road |
| INVESTIGATION | Trace the missing courier |
| HUNTING | Track a predator threatening livestock |
| RESCUE | Find lost travelers |
| ESCORT | Accompany a supply convoy |
| DELIVERY | Deliver medicine to an isolated village |
| DEFENSE | Protect the harvest store |
| RECOVERY | Retrieve a lost survey instrument |
| DIPLOMACY | Negotiate a passage agreement |
| CRAFTING | Obtain rare materials for a local artisan |

Examples are illustrative, not required seed rows. Keep data original and system-agnostic. A template's descriptions are literal text, not executable interpolation. Maintain active templates by partial edit; archival is terminal in this scope. Archived templates remain readable by ID; default discovery includes active templates only. A repeated archive returns a conflict and changes nothing.

## HTTP surface

Use the [HTTP guidelines](API-GUIDELINES.md), including Problem Details and stable error codes agreed in the implementation plan.

| Operation | Expected behavior |
| --- | --- |
| POST /api/v2/quest-templates | 201 with created resource and Location |
| GET /api/v2/quest-templates?category={code}&difficulty={code}&tag={label} | 200 with active templates ordered by creation and ID; filters are optional and AND-combined |
| GET /api/v2/quest-templates/{id} | 200 with the resource, including archived entries |
| PATCH /api/v2/quest-templates/{id} | 200 with updated active template; omit fields to retain them |
| POST /api/v2/quest-templates/{id}/archive | 200 with archived template |
| POST /api/v2/quests/from-template | 201 with an independent guild quest; standard posting rules apply |
| PATCH /api/v2/quests/{id} | 200 with updated open guild quest |
| POST /api/v2/quests/{id}/cancel | 200 with terminal CANCELLED quest |

Invalid input returns 400, unknown resources 404 and disallowed transitions 409. Do not allow clients to patch IDs, timestamps, archive flags, quest state, workflow or historical fields. Editing archived templates conflicts. The [development plan](development/M9-quest-catalog-and-lifecycle-enhancements.md#problem-details) records validation precedence and problem codes.

### Publish from template

Example request (ID illustrative):

```json
{
  "templateId": "63cb744b-e803-494c-abb1-4af5745b3679",
  "title": "Escort the Thornhaven medicine cart",
  "rewardGold": 90
}
```

The quest application reads an active template snapshot through a narrow public template application contract. Copy the suggested title, description, difficulty and gold into the new quest, applying supplied overrides and standard direct posting validation. Optional posting metadata can be supplied, including claim deadline, prize, region label and target location once integrated. The existing quest service assigns guild issuer, generated quest ID, posting order and time. Store the source template ID as optional read-only provenance; direct posts have no template ID. No ongoing data binding or projection from mutable template content is permitted. A template edit must not change any existing quest; repeated successful publication deliberately creates distinct quests. A publication that observes an already archived template conflicts. Concurrent archival/publication must have a defined serialization point for the snapshot and no partial quest write.

## Guild quest editing and cancellation

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> CLAIMED: Claim
    CLAIMED --> OPEN: Release or failure
    CLAIMED --> COMPLETED: Success
    OPEN --> CANCELLED: Cancel
```

Only OPEN postings with no active attempt are editable or cancellable (including expired OPEN postings). Editing changes title, description, difficulty, rewardGold, claimDeadline, prize and region label; after geography integration, optional locationId is also editable. Omitted fields retain their values; null clears only optional fields. Reject empty patches, unknown or immutable fields and invalid values; maintain posting order, identity, issuer, source template and prior attempts/reports. A newly set deadline must satisfy the existing posting rules. Changing gold never changes amounts captured by older attempts.

Cancellation stores terminal CANCELLED state durably, with a server-generated cancellation time; no deletion or new attempt is permitted. The posting remains readable by ID but is excluded from the available board even after restart. Repeated cancellation, cancellation of CLAIMED or COMPLETED quests, and editing or claiming a CANCELLED quest return conflicts without state changes. Expiration does not cancel automatically. Release and resolution remain valid only for the attempt allowed by the core contract. Preserve prior reports and earnings.

Quest owns the cancellation and edit operations. Use the same quest-row lock order as core claims, and perform eligibility checks and writes atomically inside the storage operation. If a claim wins, editing and cancellation conflict; if cancellation wins, the subsequent claim conflicts; if editing wins, a later claim evaluates the updated posting and captures its updated gold. No operation may create an invalid terminal state or lose previous history.

## Verification and ownership

Templates can be implemented and verified without guild registry or party code. Integration invokes the quest posting operation and does not duplicate it. Quest depends on the template application contract, never on its persistence adapter. Catalog queries, archival and edits require fast tests and real PostgreSQL persistence coverage; post from the same template twice, change it and confirm both independent snapshots. Verify archived publication fails with no new quest. Demonstrate direct posting remains valid. Exercise the cancellation/edit matrices and concurrent claims against PostgreSQL, including completed and released/reclaimed attempts, preserved earnings, upgrade and restart, and v1 regressions. Update maintained Bruno operations and scenario coverage with actual results. Coordinate Flyway and shared quest files with the contributors implementing claims and outcomes; use the story prerequisites rather than waiting for an entire milestone.
