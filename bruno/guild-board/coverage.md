# Guild Board API collection

Open this directory through Bruno's Open Collection action. The root is `opencollection.yml`. This is OpenCollection YAML, tested with Bruno CLI **4.4.0**; use a compatible desktop release. No authentication is required by this API.

## Explore an endpoint

Open **Endpoints**, choose a capability and send one request. Each operation has its own request with editable inputs and details about the expected response. Choose the `local` environment for the local app and start PostgreSQL as described in the [README](../../README.md#local-development).

Set the variables below in your local Bruno environment or replace the placeholders in the request. For CLI use, pass an override such as `--env-var manualQuestId=<quest-uuid>`. The shared environment files carry the server address. Manual inputs are separate from the IDs captured in workflow runs.

| Variable | Used for |
| --- | --- |
| `manualQuestId` | Quest detail, claim, release and reports |
| `manualAttemptId` | Release and reports for the selected attempt |
| `manualPartyName` | Party claims list and claim request body |

For the browse request, enable region or difficulty in Params when needed. Both start off. For CLI requests with a query, include the chosen query parameters in the URL for compatibility with the pinned runner. Review the editable JSON before sending a write.

## Environments and execution

The collection defaults `baseUrl` to `http://127.0.0.1:8080`, matching application configuration, even when no environment is selected. Select `local` explicitly for the same origin; selected environment values override the collection default. `dev`, `stage` and `prod` have matching `baseUrl` keys but intentionally use `.invalid` origins; no real remote deployments are configured. Do not run remote scenarios without authorization for the destination and scenario. Production checks should use the read-only smoke folder by default.

Start the application from `app/` using `./mvnw spring-boot:run` with JDK 25. From this collection directory, use a pinned CLI:

```sh
# Read-only health and open-board checks
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run smoke --env local --bail

# All scenario folders, including writes against the local test database
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run smoke quests validation availability --env local --bail
```

The CLI installation is optional tooling for collection execution; it is not an application dependency. In Bruno desktop, select an environment and run the chosen test folder in sequence. Send requests in Endpoints individually. For another local port, override `baseUrl`, for example `--env-var baseUrl=http://127.0.0.1:18082`.

`quests/` is an ordered, repeatable workflow: post → read → browse → claim → reject another/repeated claim → verify winning party → verify removal from the open board → list party claims → release → filter the reopened quest → reclaim → reject a stale release → record and read the original attempt report. Requests after posting depend on runtime `questId`, `questCreatedAt` and `attemptId`; run posting first if executing them individually. Setup clears those variables and captures IDs only after successful checks. `validation/` is independent and exercises transport errors and missing resources. No script persists IDs to environment files. The claim workflow derives fictional party names from its quest ID so repeat runs have independent capacity limits. `availability/` creates separate fixtures to exercise the three-claim cap, release, expiry, and partial edits.

The quest workflow leaves one claimed quest. The availability workflow creates five quests and finishes with three active claims under its own fictional party. No delete endpoint exists; use a disposable database for runs that should leave no lasting fixtures. The suite never assumes the shared open board is globally empty. The all-zero UUID is deliberately absent because application IDs are randomly generated; no request creates it. Query parameters appear both in the native fields and URL, as verified with this CLI.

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

All ten current operations are represented. No application operations are intentionally omitted. This collection complements the Java suite: it does not attempt to reproduce every length boundary or the concurrency test. No invented authentication, deletion, pagination or deployment endpoints are included. Response expectations are inline in request docs/tests rather than simulated saved server responses.

## Source and validation evidence

- Accepted contract: [DOMAIN-DESIGN.md](../../docs/DOMAIN-DESIGN.md).
- Contract SHA-256: `0af9eda51d4d30b961a605231c1df8b629d40ff969cafbd98efaf6570e7d6d82`.
- Repository revision at creation: `b80ed3c89bcbef1c4e669eadbd36504119b28748`; API implementation was also inspected in the working tree.
- API routes/DTOs/errors: `app/src/main/java/org/javaquestline/guildboard/quest/adapter/http/`; health configuration and tests also inspected.
- Validated on 2026-12-09 with Bruno CLI 4.4.0 and Node 24.19.0, safe sandbox, default TLS validation. All **24 requests and 48 tests passed** against an isolated local process at port 18082 using the local environment plus a baseUrl override. Native query fields alone did not send filters in the first run; including their matching URL query resolved the issue and the entire suite then passed.
- Revalidated on 2026-12-15 using Bruno CLI 4.4.0 and Node 24.19.0. `bru run --env local --env-var baseUrl=http://127.0.0.1:18083 --bail` passed all **31 requests and 55 tests** against the packaged app and an isolated PostgreSQL 18.7 database. The party list request disables URL re-encoding because the query already contains an encoded party name.
- Verified the Endpoints folder on 2026-12-15 with Bruno CLI 4.4.0 against the isolated PostgreSQL app. Sent all **9 standalone operations** with manual inputs, including a party name containing spaces and an unfiltered open-board request. `bru run smoke quests validation --env local --env-var baseUrl=http://127.0.0.1:18083 --bail` passed **31 requests and 55 tests** and excluded standalone requests.
- For quest availability and editing, Bruno CLI 4.4.0 passed **45 requests and 69 tests** against the local PostgreSQL app, using `bru run smoke quests validation availability --env local --env-var baseUrl=http://127.0.0.1:18084 --bail`. All ten standalone requests also passed, including PATCH with `manualQuestId`.
- Remote environments were not called. Desktop import remains unverified. CLI packages and execution reports were kept outside the repository. Use `reports/` for optional local reports; it is ignored.

When endpoints change, follow the [collection maintenance policy](../../docs/API-COLLECTIONS.md), inspect the full collection and update this coverage record and tests together.
