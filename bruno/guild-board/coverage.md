# Guild Board API collection

Open this directory through Bruno's Open Collection action. The root is `opencollection.yml`. This is OpenCollection YAML, tested with Bruno CLI **4.4.0**; use a compatible desktop release. No authentication is required by this API.

## Environments and execution

The collection defaults `baseUrl` to `http://127.0.0.1:8080`, matching application configuration, even when no environment is selected. Select `local` explicitly for the same origin; selected environment values override the collection default. `dev`, `stage` and `prod` have matching `baseUrl` keys but intentionally use `.invalid` origins; no real remote deployments are configured. Do not run remote scenarios without authorization for the destination and scenario. Production checks should use the read-only smoke folder by default.

Start the application from `app/` using `./mvnw spring-boot:run` with JDK 25. From this collection directory, use a pinned CLI:

```sh
# Read-only health and open-board checks
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run smoke --env local --bail

# Complete suite, including posting and claiming fictional quests
npm exec --yes --package=@usebruno/cli@4.4.0 -- bru run --env local --bail
```

The CLI installation is optional tooling for collection execution; it is not an application dependency. In Bruno desktop, select an environment and run the chosen folder in sequence. For another local port, override `baseUrl`, for example `--env-var baseUrl=http://127.0.0.1:18082`.

`quests/` is an ordered, repeatable workflow: post → read → browse → claim → reject another/repeated claim → verify winning party → verify removal from the open board. Requests after posting depend on runtime `questId` and `questCreatedAt`; run posting first if executing them individually. Setup clears those variables and captures IDs only after successful checks. `validation/` is independent and exercises transport errors and missing resources. No script persists IDs to environment files.

Each full run creates one quest and leaves it claimed. No delete endpoint exists; restart the local process to discard test data. The suite never assumes the shared open board is globally empty. The all-zero UUID is deliberately absent because application IDs are randomly generated; no request creates it. Query parameters appear both in the native fields and URL, as verified with this CLI.

## Operation coverage

| Method and path | Request coverage |
| --- | --- |
| GET /actuator/health | smoke/get-health.yml |
| POST /api/v1/quests | quests/post-quest.yml; validation/reject-*.yml for malformed JSON, blank/missing fields and over-limit title/description |
| GET /api/v1/quests | smoke/list-open-quests.yml; quests/list-open-quests.yml and verify-open-board.yml; unsupported/empty filter checks |
| GET /api/v1/quests/{id} | quests/get-open-quest.yml and verify-claim.yml; invalid, abbreviated and missing UUID checks |
| POST /api/v1/quests/{id}/claim | quests/claim-quest.yml, reject-second-claim.yml and reject-repeated-claim.yml; missing quest and invalid party checks |

All five current operations are represented. No application operations are intentionally omitted. This collection complements the Java suite: it does not attempt to reproduce every length boundary or the concurrency test. No invented authentication, deletion, pagination or deployment endpoints are included. Response expectations are inline in request docs/tests rather than simulated saved server responses.

## Source and validation evidence

- Accepted contract: [DOMAIN-DESIGN.md](../../docs/DOMAIN-DESIGN.md).
- Contract SHA-256: `a5db24553717652b93b757fd56f2234197c9660921008873ebf15657516cfc1e`.
- Repository revision at creation: `b80ed3c89bcbef1c4e669eadbd36504119b28748`; API implementation was also inspected in the working tree.
- API routes/DTOs/errors: `app/src/main/java/org/javaquestline/guildboard/quest/adapter/http/`; health configuration and tests also inspected.
- Validated on 2026-12-09 with Bruno CLI 4.4.0 and Node 24.19.0, safe sandbox, default TLS validation. All **24 requests and 48 tests passed** against an isolated local process at port 18082 using the local environment plus a baseUrl override. Native query fields alone did not send filters in the first run; including their matching URL query resolved the issue and the entire suite then passed.
- Remote environments were not called. Desktop import remains unverified. CLI packages and execution reports were kept outside the repository. Use `reports/` for optional local reports; it is ignored.

When endpoints change, follow the [collection maintenance policy](../../docs/API-COLLECTIONS.md), inspect the full collection and update this coverage record and tests together.
