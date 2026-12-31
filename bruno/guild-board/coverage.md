# Guild Board API collection

Open this directory through Bruno's Open Collection action. The root is `opencollection.yml`. This is OpenCollection YAML, tested with Bruno CLI **4.4.0**; use a compatible desktop release. No authentication is required by this API.

## Explore an endpoint

Open **Endpoints**, choose a capability and send one request. Each operation has its own request with editable inputs and details about the expected response. Choose the `local` environment for the local app and start PostgreSQL as described in the [README](../../README.md#local-development).

Set the variables below in your local Bruno environment or replace the placeholders in the request. For CLI use, pass an override such as `--env-var manualQuestId=<quest-uuid>`. The shared environment files carry the server address. Manual inputs are separate from the IDs captured in workflow runs.

| Variable | Used for |
| --- | --- |
| `manualContinentId`, `manualRegionId`, `manualLocationId` | Geography detail, patch, and parent IDs for creation |
| `manualQuestId` | Quest detail, claim, release and reports |
| `manualAttemptId` | Release and reports for the selected attempt |
| `manualPartyName` | Party claims list and claim request body |
| `manualAdventurerId` | Guild adventurer detail |
| `manualFounderAdventurerId` | Founder for standalone party creation |
| `manualPartyId` | Party read or rank changed by standalone requests and roster operations |
| `manualPartyMemberId` | Adventurer added to or removed from the selected party |
| `manualGuildQuestId` | Guild quest detail and cross-version read checks |
| `manualGuildQuestAttemptId` | Release of the selected guild quest attempt |

For browse requests, enable region or difficulty in Params when needed. Both start off. For CLI requests with a query, include the chosen query parameters in the URL for compatibility with the pinned runner. Review the editable JSON before sending a write.

## Environments and execution

The collection defaults `baseUrl` to `http://127.0.0.1:8080`, matching application configuration, even when no environment is selected. Select `local` explicitly for the same origin; selected environment values override the collection default. `dev`, `stage` and `prod` have matching `baseUrl` keys but intentionally use `.invalid` origins; no real remote deployments are configured. Do not run remote scenarios without authorization for the destination and scenario. Production checks should use the read-only smoke folder by default.

Start the application from `app/` using `./mvnw spring-boot:run` with JDK 25. From this collection directory, use a pinned CLI:

```sh
# Read-only health and open-board checks
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run smoke --env local --bail

# All scenario folders, including writes against the local test database
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run smoke quests validation availability guild parties guild-quests geography --env local --bail
```

The CLI installation is optional tooling for collection execution; it is not an application dependency. In Bruno desktop, select an environment and run the chosen test folder in sequence. Send requests in Endpoints individually. For another local port, override `baseUrl`, for example `--env-var baseUrl=http://127.0.0.1:18082`.

`quests/` is an ordered, repeatable v1 workflow: post → read → browse → claim → reject another/repeated claim → verify winning party → verify removal from the open board → list party claims → release → filter the reopened quest → reclaim → reject a stale release → record and read the original attempt report → reject a v2 detail lookup for the legacy quest. Requests after posting depend on runtime `questId`, `questCreatedAt` and `attemptId`; run posting first if executing them individually. Setup clears those variables and captures IDs only after successful checks. `guild-quests/` registers three adventurers, builds a two-member party, posts and reads a guild quest, confirms v1 isolation, claims it, verifies that roster changes are blocked, releases it, confirms the old attempt remains in history, rejects repeated release, adds the third member after release, reclaims with a different attempt ID, and verifies chronological history. `guild/` registers two adventurers with the same display name, confirms distinct IDs, and reads the first record; run it in sequence because later requests use its runtime ID. `parties/` registers a founder and member, creates two parties, verifies exclusive membership and idempotent addition, removes a member, confirms that a party cannot lose its last member, reads the party and ordered roster, changes its rank to Silver, repeats the update, and reads it again. It resets runtime IDs at setup and captures only successful responses. `validation/` independently exercises transport errors and missing resources for the implemented API versions. No script persists IDs to environment files. The v1 claim workflow derives fictional party names from its quest ID so repeat runs have independent capacity limits. `availability/` creates separate fixtures to exercise the three-claim cap, release, expiry, and partial edits.

The quest workflow leaves one claimed v1 quest. The availability workflow creates five v1 quests and finishes with three active claims under its own fictional party. The guild workflow creates two adventurers; the party workflow creates three adventurers and two parties; the guild-quest workflow creates three adventurers, one party and one quest, leaving one active claim and one released attempt. The API has no whole-resource or adventurer deletion route, so use a disposable database for runs that should leave no lasting fixtures. The suite never assumes the shared open board is globally empty. The all-zero UUID is deliberately absent because application IDs are randomly generated; no request creates it. Query parameters appear both in the native fields and URL, as verified with this CLI.

## Operation coverage

| Method and path | Standalone request | Scenario coverage |
| --- | --- | --- |
| GET /actuator/health | `endpoints/health/get-health.yml` | `smoke/get-health.yml` |
| POST /api/v1/quests | `endpoints/quests/post-quest.yml` | Posting workflow and invalid body scenarios |
| GET /api/v1/quests | `endpoints/quests/browse-open-quests.yml` | Open-board smoke, filters and claim visibility |
| PATCH /api/v1/quests/{id} | `endpoints/quests/edit-quest.yml` | `availability/reject-edit-held-quest.yml` and `availability/edit-reopen-quest.yml` |
| GET /api/v1/quests/{id} | `endpoints/quests/get-quest.yml` | Open and claimed quest reads, invalid and missing IDs |
| POST /api/v1/quests/{id}/claim | `endpoints/quests/claim-quest.yml` | First, competing and repeated claims, invalid and missing inputs, expiry and party capacity |
| GET /api/v1/quests/claimed | `endpoints/quests/list-party-claims.yml` | Active party claims |
| POST /api/v1/quests/{id}/attempts/{attemptId}/release | `endpoints/quests/release-attempt.yml` | Release and stale release conflict |
| POST /api/v1/quests/{id}/attempts/{attemptId}/report | `endpoints/quests/post-attempt-report.yml` | Create the ended attempt report |
| GET /api/v1/quests/{id}/attempts/{attemptId}/report | `endpoints/quests/get-attempt-report.yml` | Read the saved report |
| POST /api/v2/quests | `endpoints/guild-quests/post-guild-quest.yml` | `guild-quests/post-guild-quest.yml` |
| GET /api/v2/quests | `endpoints/guild-quests/browse-guild-quests.yml` | `smoke/list-guild-quests.yml`, `guild-quests/browse-guild-quests.yml` |
| GET /api/v2/quests/{id} | `endpoints/guild-quests/get-guild-quest.yml` | `guild-quests/read-guild-quest.yml`, `validation/reject-invalid-guild-quest-id.yml`, `validation/get-missing-guild-quest.yml`, v1/v2 isolation |
| POST /api/v2/quests/{id}/claim | `endpoints/guild-quests/claim-guild-quest.yml` | `guild-quests/claim-guild-quest.yml`, qualified/duplicate claims and capacity |
| POST /api/v2/quests/{id}/attempts/{attemptId}/release | `endpoints/guild-quests/release-guild-quest.yml` | `guild-quests/release-guild-quest.yml`, repeat-safe release and reclaim |
| GET /api/v2/parties/{id}/quest-attempts | `endpoints/parties/get-quest-attempts.yml` | `guild-quests/read-party-quest-attempts.yml`, active/released history |
| GET /api/v2/guild | `endpoints/guild/get-guild.yml` | `smoke/get-guild.yml` |
| GET /api/v2/adventurer-classes | `endpoints/guild/list-adventurer-classes.yml` | `smoke/list-adventurer-classes.yml` |
| POST /api/v2/adventurers | `endpoints/guild/register-adventurer.yml` | `guild/register-adventurer.yml`, duplicate-name workflow, invalid class and blank-name validation |
| GET /api/v2/adventurers/{id} | `endpoints/guild/get-adventurer.yml` | `guild/read-adventurer.yml`, malformed and missing ID validation |
| POST /api/v2/parties | `endpoints/parties/post-party.yml` | `parties/create-party.yml`, `parties/create-second-party.yml` |
| GET /api/v2/parties/{id} | `endpoints/parties/get-party.yml` | `parties/read-party.yml`, `parties/read-party-rank.yml` |
| POST /api/v2/parties/{id}/members | `endpoints/parties/add-party-member.yml` | `parties/add-member.yml`, idempotent addition and duplicate-membership conflict |
| DELETE /api/v2/parties/{id}/members/{adventurerId} | `endpoints/parties/remove-party-member.yml` | `parties/remove-member.yml`, repeated removal and final-member conflict |
| PUT /api/v2/parties/{id}/rank | `endpoints/parties/put-party-rank.yml` | `parties/set-party-rank.yml`, `parties/repeat-party-rank.yml` |
| GET /api/v2/continents | `endpoints/geography/list-continents.yml` | PostgreSQL HTTP tests |
| GET /api/v2/continents/{id} | `endpoints/geography/get-continent.yml` | PostgreSQL HTTP tests |
| POST /api/v2/continents | `endpoints/geography/post-continent.yml` | PostgreSQL HTTP tests |
| PATCH /api/v2/continents/{id} | `endpoints/geography/patch-continent.yml` | PostgreSQL HTTP tests |
| GET /api/v2/regions | `endpoints/geography/list-regions.yml` | PostgreSQL HTTP tests |
| GET /api/v2/regions/{id} | `endpoints/geography/get-region.yml` | Guild home chain |
| POST /api/v2/regions | `endpoints/geography/post-region.yml` | PostgreSQL HTTP tests |
| PATCH /api/v2/regions/{id} | `endpoints/geography/patch-region.yml` | PostgreSQL HTTP tests |
| GET /api/v2/locations | `endpoints/geography/list-locations.yml` | PostgreSQL HTTP tests |
| GET /api/v2/locations/{id} | `endpoints/geography/get-location.yml` | Guild home chain |
| POST /api/v2/locations | `endpoints/geography/post-location.yml` | PostgreSQL HTTP tests |
| PATCH /api/v2/locations/{id} | `endpoints/geography/patch-location.yml` | PostgreSQL HTTP tests |

All 37 current operations are represented: health, nine v1 quest routes, six guild-quest publication/claim/read/release/history operations, nine guild-registry and party operations, and twelve geography operations. The read-only `geography/` folder follows the guild home to Thornhaven and The Whispering Reach, and checks the missing-location problem. Standalone creates and edits change the selected database. This collection complements the Java suite: it does not attempt to reproduce every length boundary, five-member boundary, or concurrency test. No invented authentication, whole-resource deletion, pagination or deployment endpoints are included. Response expectations are inline in request docs/tests rather than simulated saved server responses.

## Source and validation evidence

- Geography contract: [Geography development plan](../../docs/development/M8-geography-and-location-catalog.md#catalog-http-contract).
- Accepted Phase 1 contract: [DOMAIN-DESIGN.md](../../docs/DOMAIN-DESIGN.md).
- Phase 1 contract SHA-256: `77f6164aeed4e5a2639336cce3b86e691392fd31dec96e741122bed67cba930a`.
- Guild registry contract: [guild registry and party-roster contract](../../docs/development/M5-guild-registry-and-party-rosters.md#http-contract-for-this-milestone).
- Guild registry and party-roster contract SHA-256: `6ea44cbce2910a55b4342439518d9409b46bb1c3b911928a6d946d9cf4ebc007`.
- Guild quest contract: [qualified quest claims](../../docs/development/M6-qualified-quest-claims.md).
- Guild quest contract SHA-256: `330dd310c7c2fb7a58cb21543d832aa84e8c3ff49309d072f16923163e4c9779`.
- Repository revision at creation: `b80ed3c89bcbef1c4e669eadbd36504119b28748`; API implementation was also inspected in the working tree.
- API routes/DTOs/errors: `app/src/main/java/org/javaquestline/guildboard/quest/adapter/http/`, `app/src/main/java/org/javaquestline/guildboard/guild/adapter/http/`, and `app/src/main/java/org/javaquestline/guildboard/party/adapter/http/`; health configuration and tests also inspected.
- Validated on 2026-12-09 with Bruno CLI 4.4.0 and Node 24.19.0, safe sandbox, default TLS validation. All **24 requests and 48 tests passed** against an isolated local process at port 18082 using the local environment plus a baseUrl override. Native query fields alone did not send filters in the first run; including their matching URL query resolved the issue and the entire suite then passed.
- Revalidated on 2026-12-15 using Bruno CLI 4.4.0 and Node 24.19.0. `bru run --env local --env-var baseUrl=http://127.0.0.1:18083 --bail` passed all **31 requests and 55 tests** against the packaged app and an isolated PostgreSQL 18.7 database. The party list request disables URL re-encoding because the query already contains an encoded party name.
- Verified the Endpoints folder on 2026-12-15 with Bruno CLI 4.4.0 against the isolated PostgreSQL app. Sent all **9 standalone operations** with manual inputs, including a party name containing spaces and an unfiltered open-board request. `bru run smoke quests validation --env local --env-var baseUrl=http://127.0.0.1:18083 --bail` passed **31 requests and 55 tests** and excluded standalone requests.
- For quest availability and editing, Bruno CLI 4.4.0 passed **45 requests and 69 tests** against the local PostgreSQL app, using `bru run smoke quests validation availability --env local --env-var baseUrl=http://127.0.0.1:18084 --bail`. All ten standalone requests also passed, including PATCH with `manualQuestId`.
- Revalidated on 2026-12-23 with Bruno CLI 4.4.0 against the PostgreSQL app: `bru run smoke quests validation availability guild parties --env local --env-var baseUrl=http://127.0.0.1:18085 --bail` passed **70 requests and 94 tests**.
- Ran all four new standalone guild requests with manual inputs; they returned **200, 200, 201 and 200**. The GET-by-ID request used a registered adventurer UUID.
- Ran the three standalone party requests with manual IDs; they returned **201, 200 and 204** for creation, member addition, and member removal.
- Ran the two standalone party read and rank requests with manual IDs; both returned **200**. A follow-up read confirmed the `SILVER` rank persisted.
- Revalidated on 2026-12-31 with Bruno CLI 4.4.0 against the isolated PostgreSQL 18.7 app at port 18086: all scenario folders (`smoke quests validation availability guild parties guild-quests`) passed **91 requests and 115 tests**.
- Ran the five guild-quest standalone requests with a manual registered party: publication/list/detail/claim/release returned **201/200/200/200/200**. The party-attempt-history standalone request returned **200** with the same manual party ID.
- Geography verification on 2026-12-28 with Bruno CLI 4.4.0 against the packaged app and disposable PostgreSQL 18.7: `bru run smoke geography --env local --env-var baseUrl=http://127.0.0.1:18086 --bail` passed 8 requests and 10 tests. `bru run endpoints/geography` with the same environment and the three manual geography IDs returned the expected 200 and 201 statuses for all 12 standalone operations.
- Remote environments were not called. Desktop import remains unverified. CLI packages and execution reports were kept outside the repository. Use `reports/` for optional local reports; it is ignored.

When endpoints change, follow the [collection maintenance policy](../../docs/API-COLLECTIONS.md), inspect the full collection and update this coverage record and tests together.
