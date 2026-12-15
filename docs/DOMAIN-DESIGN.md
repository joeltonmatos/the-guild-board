# Quest domain and HTTP contract

This guide defines the quest board behavior and HTTP contract. See the [quest API plan](development/M1-quest-board-api.md) and the [quest attempts plan](development/M3-quest-attempts-and-discovery.md) for implementation work.

## Quest and claim rules

- A **quest** is a posting with a server-generated UUID, title, short description, creation time, status, and claiming party. The server assigns `createdAt` as a UTC instant when it accepts the posting.
- A new quest is `OPEN` with `claimedBy: null`. The first successful claim changes it to `CLAIMED` and records the party display name. A party name is descriptive data.
- A quest can have at most one active attempt. While it is active, a subsequent claim, including one from the same party, conflicts and preserves the active claim. Release ends the specified attempt and reopens the same quest in its original posting order. The next claim gets a new attempt ID.
- The open board lists only open quests in posting order. Reading by ID returns an existing quest in either state. The party list includes only active claims with the exact trimmed party name and uses posting order. Reads leave quest state untouched.
- Region is an optional label. Estimated difficulty is optional and uses `EASY`, `MODERATE`, or `HARD`. Open-board filters combine with AND. The region match ignores case and requires the whole trimmed label. A quest with no value for a filtered field is excluded.
- A report describes an ended attempt. A participant can record `SUCCESS`, `PARTIAL_SUCCESS`, or `FAILURE`, an account, and the server-assigned recording time. A report leaves the quest and any later attempt intact.
- A newly initialized database starts with an empty board. Quest data persists in PostgreSQL across application and database-container restarts while its data volume is retained. Process-local data from the earlier in-memory implementation is not migrated.

## HTTP contract

The first contract uses `/api/v1`. Compatible additions stay in v1. A new major version is reserved for changes that break the published contract.

Use JSON. Trim and require input strings. The limits after trimming are 120 characters for the title, 1,000 for the description, 80 for the party name and region, and 1,000 for the report account. Optional region and difficulty fields are omitted from responses when absent. Active claims expose `activeAttemptId`.

| Request | Success | Expected failures |
| --- | --- | --- |
| `POST /api/v1/quests` with `title`, `description`, and optional `region` and `difficulty` | `201` with the created quest in state `OPEN` and a `Location` header pointing to its detail route. | `400` for malformed JSON, missing or blank fields, or a value over its limit. |
| `GET /api/v1/quests?status=OPEN` | `200` with a JSON array in posting order. Omit `status` to use `OPEN`. Optional `region` and `difficulty` filters narrow the board. An empty result returns `[]`. | `400` for an explicitly supplied status value other than `OPEN`, a blank or overlong region, or an invalid difficulty. |
| `GET /api/v1/quests/{id}` | `200` with the quest in its current state. | `400` for an invalid UUID or `404` for an unknown well-formed ID. |
| `POST /api/v1/quests/{id}/claim` with `partyName` | `200` with the quest in state `CLAIMED` and the claiming party. | `400` for an invalid UUID or invalid body, `404` for an unknown well-formed ID, or `409` for an already-claimed quest. |
| `GET /api/v1/quests/claimed?partyName=The%20Lantern%20Company` | `200` with the party’s currently claimed quests or `[]` for no matches. Party matching is case sensitive. | `400` for a missing, blank, or overlong name. |
| `POST /api/v1/quests/{id}/attempts/{attemptId}/release` | `200` with the reopened quest. Use the `activeAttemptId` from the claim or a quest read. | `400` for malformed IDs, `404` for an unknown quest or an unknown or unrelated attempt, or `409 quest_attempt_ended` when that attempt already ended. |
| `POST /api/v1/quests/{id}/attempts/{attemptId}/report` with `outcome` and `account` | `201` with `questId`, `attemptId`, `outcome`, `account`, `recordedAt` and a `Location` header pointing to the report. | `400` for malformed IDs or invalid body, `404` for an unknown quest or an unknown or unrelated attempt, `409 quest_attempt_active` for an active attempt, or `409 quest_report_exists` for a duplicate. |
| `GET /api/v1/quests/{id}/attempts/{attemptId}/report` | `200` with the recorded report. | `400` for malformed IDs and `404` for an unknown quest, attempt, or report. |

Use Spring Problem Details and the stable `code` extension. Use `invalid_request` for `400`, `quest_not_found` for `404`, `quest_attempt_not_found` for a missing or unrelated attempt, and `quest_report_not_found` for a missing report. Use `quest_already_claimed` and the operation-specific codes above for `409`. An error leaves quest state unchanged.

### Example posting

```json
{"title":"The Bell Beneath the Marsh","description":"Find out why the hidden bell rings at dusk."}
```

### Example response

```json
{
  "id": "7b40f553-a7e6-4bde-b254-1b767e25d941",
  "title": "The Bell Beneath the Marsh",
  "description": "Find out why the hidden bell rings at dusk.",
  "status": "OPEN",
  "createdAt": "2026-12-08T16:00:00Z",
  "claimedBy": null
}
```

Use the returned ID in `POST /api/v1/quests/{id}/claim` and send the party name.

```json
{"partyName":"The Lantern Company"}
```

The response keeps the quest identity and posting details and sets `status` to `CLAIMED` and `claimedBy` to `The Lantern Company`. If the Stonebridge Circle tries to claim the same quest, the API returns `409`. The detail route still shows the Lantern Company. The open board returns `[]` if this was the only quest.

After release, use the original `activeAttemptId` to record an outcome for that attempt:

```json
{"outcome":"SUCCESS","account":"Silenced the bell. A character died during the escape."}
```

The report remains attached to that attempt if the Stonebridge Circle later claims the quest. Retrying release against the older attempt receives `409` and leaves the newer claim intact.
