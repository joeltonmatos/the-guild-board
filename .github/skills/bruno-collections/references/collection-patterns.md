# Collection patterns

## New collection layout

Use the repository's established destination; otherwise prefer `bruno/<service-name>/`.

```text
bruno/guild-board/
  opencollection.yml
  environments/
    local.yml
    dev.yml
    stage.yml
    prod.yml
  endpoints/
    health/
      get-health.yml
    quests/
      post-quest.yml
      browse-open-quests.yml
      get-quest.yml
      claim-quest.yml
  smoke/
  quests/
  validation/
  coverage.md
```

Use `endpoints/` as the manual entry point. A capability folder contains one request per distinct method and route. Combine optional filters into that route’s request and keep them off by default. Use names such as `manualQuestId` and `manualPartyName` for user-supplied values. Let people fill in the request directly or supply variables through their selected environment or `--env-var`. Keep real record IDs and credentials out of shared environment files.

Keep chained requests and negative cases in the existing scenario folders. They can call the same route as a standalone request because they test behavior with known inputs and order. Use runtime captures only in scenarios. Document what each manual write changes and what data a scenario leaves behind.

## Minimal root and folder examples

`opencollection.yml`:

```yaml
opencollection: 1.0.0
info:
  name: Guild Board API
bundled: false
```

`quests/folder.yml`:

```yaml
info:
  name: Quests
  type: folder
  seq: 2
```

Root/folder shared request settings are version-sensitive. Preserve existing inheritance and verify the target schema before adding headers, authentication or lifecycle scripts there.

## Environment examples

`environments/local.yml`:

```yaml
name: local
variables:
  - name: baseUrl
    value: http://127.0.0.1:8080
```

Use the same structure for the other required files:

| File | Name | Default baseUrl |
| --- | --- | --- |
| `dev.yml` | `dev` | `https://dev.example.invalid` |
| `stage.yml` | `stage` | `https://stage.example.invalid` |
| `prod.yml` | `prod` | `https://prod.example.invalid` |

The remote defaults are unconfigured placeholders, not deployment claims. An environment named prod does not imply the application has a production deployment. Once real destinations are supplied, preserve the same variable key. Do not commit bearer tokens or invent login flows for an unauthenticated API.

## Executable posting example

This example illustrates the actual quest API. Adapt it to the discovered API instead of copying its route/payload into unrelated services. A workflow setup should reset its runtime IDs before the run. If `unsetVar` is unavailable in the selected Bruno version, verify a supported equivalent.

```yaml
info:
  name: Post quest
  type: http
  seq: 1
  tags:
    - workflow
    - writes
http:
  method: POST
  url: "{{baseUrl}}/api/v1/quests"
  headers:
    - name: Content-Type
      value: application/json
    - name: Accept
      value: application/json
  body:
    type: json
    data: |-
      {
        "title": "The Bell Beneath the Marsh",
        "description": "Find out why the hidden bell rings at dusk."
      }
runtime:
  scripts:
    - type: before-request
      code: |-
        bru.setVar("questId", "");
    - type: tests
      code: |-
        test("posts an open quest", () => {
          expect(res.status).to.equal(201);
          expect(res.body.id).to.be.a("string").and.not.empty;
          expect(res.body.status).to.equal("OPEN");
          expect(res.body.claimedBy).to.equal(null);
          bru.setVar("questId", res.body.id);
        });
settings:
  timeout: 10000
  followRedirects: false
docs: |-
  Creates a fictional quest. Run only against an authorized test destination.
  Captures questId in runtime scope after successful assertions.
  This API has no deletion route; reset the local process to discard test data.
```

Subsequent requests use `{{questId}}` and check a prerequisite in a before-request script:

```javascript
if (!bru.getVar("questId")) {
  throw new Error("Run Post quest successfully before this request");
}
```

For the quest claim workflow, assert first claim `200`, second claim `409` with `application/problem+json` and `code: quest_already_claimed`, then read detail to prove the first party remains. List open quests and assert that this quest ID is absent; assert a globally empty list only in an explicitly fresh isolated process.

For each operation include relevant examples: valid trimmed input, blank/missing/over-limit values, malformed JSON, missing valid UUID, malformed UUID, unsupported filter, repeated claims. Avoid one giant script that hides which scenario failed. A request display name such as “Reject already claimed quest” should describe the expected result.

## Sources and compatibility

Consult these official sources for the installed version rather than treating a sample collection as a specification:

- [OpenCollection YAML overview](https://docs.usebruno.com/opencollection-yaml/overview)
- [Request structure](https://docs.usebruno.com/opencollection-yaml/structure-reference)
- [OpenCollection schemas](https://schema.opencollection.com/)
- [Bruno JavaScript reference](https://docs.usebruno.com/testing/script/javascript-reference)
- [Bruno CLI](https://docs.usebruno.com/bru-cli/overview)

For a supported CLI, run from the collection root using the verified tool version, for example `bru run smoke quests validation --env local --bail` with Bruno CLI 4.4.0. Select test folders explicitly. For standalone exploration, select a single request and supply its inputs. Check `bru run --help` for supported folder/tag selection and report options. Prefer a known read-only subset for smoke runs. Keep reports ignored; examples in this reference have not by themselves been imported or executed in Bruno.
