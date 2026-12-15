# Quest domain and HTTP contract

This guide defines the quest board behavior and HTTP contract. See the [quest API plan](development/M1-quest-board-api.md) for implementation work.

## Quest and claim rules

- A **quest** is a posting with a server-generated UUID, title, short description, creation time, status, and claiming party. The server assigns `createdAt` as a UTC instant when it accepts the posting.
- A new quest is `OPEN` with `claimedBy: null`. The first successful claim changes it to `CLAIMED` and records the party display name. A party name is descriptive data.
- At most one claim succeeds for a quest, including overlapping requests. A subsequent claim, including one from the same party, returns a conflict and preserves the first claim.
- The open board lists only open quests in posting order. Reading by ID returns an existing quest in either state. Both reads leave the quest untouched.
- A newly initialized database starts with an empty board. Quest data persists in PostgreSQL across application and database-container restarts while its data volume is retained. Process-local data from the earlier in-memory implementation is not migrated.

## HTTP contract

The first contract uses `/api/v1`. Compatible additions stay in v1. A new major version is reserved for changes that break the published contract.

Use JSON. Trim and require input strings. The limits after trimming are 120 characters for the title, 1,000 for the description, and 80 for the party name.

| Request | Success | Expected failures |
| --- | --- | --- |
| `POST /api/v1/quests` with `title` and `description` | `201` with the created quest in state `OPEN` and a `Location` header pointing to its detail route. | `400` for malformed JSON, missing or blank fields, or a value over its limit. |
| `GET /api/v1/quests?status=OPEN` | `200` with a JSON array in posting order. Omit the filter to use `OPEN`. An empty board returns `[]`. | `400` for an explicitly supplied status value other than `OPEN`. |
| `GET /api/v1/quests/{id}` | `200` with the quest in its current state. | `400` for an invalid UUID or `404` for an unknown well-formed ID. |
| `POST /api/v1/quests/{id}/claim` with `partyName` | `200` with the quest in state `CLAIMED` and the claiming party. | `400` for an invalid UUID or invalid body, `404` for an unknown well-formed ID, or `409` for an already-claimed quest. |

Use Spring Problem Details and the stable `code` extension. Use `invalid_request` for `400`, `quest_not_found` for `404`, and `quest_already_claimed` for `409`. An error leaves quest state unchanged.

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
