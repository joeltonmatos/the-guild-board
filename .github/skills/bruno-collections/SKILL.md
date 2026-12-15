---
name: bruno-collections
description: Create, review, or update Bruno API collections from existing endpoints and contracts, including standalone requests, tests, chained workflows, and local/dev/stage/prod environments. Use when a user requests Bruno collection work or synchronization with an API change.
---

# Bruno collections

Deliver collections that match the actual API, are readable in Git, and provide executable examples. Use meaningful Bruno features where they serve the API; do not add dummy authentication, scripts, protocols, or folders to demonstrate features.

## Discover before writing

1. Read repository instructions and the API collection policy, if present. In this repository, read [API-COLLECTIONS.md](../../../docs/API-COLLECTIONS.md), the domain/HTTP contract, controllers, request validation, error mapping, and relevant tests.
2. Identify the requested collection and its root. Search for `opencollection.yml`, `bruno.json`, environment files, and repository references to collection paths. An example collection is reference material, not automatically the update target. If multiple plausible targets remain, ask which to update before modifying one.
3. For an existing collection, inventory the entire tree, including hidden configuration, then read every collection-owned text file: root settings, folders, requests, examples, documentation, environments, scripts, data fixtures, package/lock files and CI integration. Exclude dependency caches, VCS internals and generated reports. Read ignored local environment settings only when needed; never print or copy credentials. If something relevant cannot be read, report the gap before changing dependent behavior.
4. Record the existing format and compatible desktop/CLI versions, inheritance, variable scopes, authentication, sequence dependencies and coverage. Preserve supported legacy `.bru` formats unless migration is requested; use OpenCollection YAML for a new collection after checking installed tooling compatibility. Do not mix schema versions or guess syntax from another client.
5. Compare the API operation inventory with the collection, matching method plus normalized path (and operationId when available). Distinguish missing operations, obsolete operations, changed schemas and intentional exclusions. Summarize the intended additions/updates/removals before editing; proceed with authorized work. Do not silently delete custom workflows or regenerate over them.

## Build the collection

Read [collection-patterns.md](references/collection-patterns.md) for layout, naming, environment and executable examples. Verify current Bruno documentation/schema for version-sensitive features.

- Use one collection per API/service and capability folders. Keep path names lowercase kebab-case and UI names concise verb phrases. Use `seq` for execution order, unique among siblings, rather than numeric filename prefixes. Preserve existing names/paths unless the task needs a rename; check CI and runner references before moving files.
- Provide one standalone request per supported method and route under `endpoints/<capability>/`. Document the inputs, expected response, and write effects. Keep optional filters off by default and make body examples editable. Use explicit manual inputs for required IDs and parameters, with distinct variable names from workflow captures. A standalone request must be usable without running another request in the collection first.
- Preserve workflows, smoke checks and useful error scenarios separately. Include a balanced set of executable examples with assertions. Mark intentional omissions in the coverage record. Document verification commands that select the scenario folders explicitly so standalone writes are outside the normal run.
- Prefer `{{baseUrl}}/api/v1/...` with a complete origin and optional deployment context path in `baseUrl`, without a trailing slash. Do not rewrite every request URL through a global script. Represent query parameters, headers and bodies through native fields. Keep URL query strings synchronized with those fields and verify the actual outgoing request; some CLI versions do not send parameters defined only in native fields. Do not send a body on a read unless the actual API requires it.
- Use collection/folder inheritance for genuinely shared headers/auth and scoped variables. Override explicitly for public requests. Never introduce auth the API does not have. Keep Accept and Content-Type consistent with the actual response/body, not copied vendor headers.
- Add bounded timeouts. Keep TLS validation enabled. Avoid following redirects for contract assertions when redirects would hide an incorrect response. Use tags such as `smoke`, `workflow`, `negative`, `writes` to identify selection intent; tags alone are not execution guards.
- Assert status, relevant headers, payload shape and important business behavior, including error media type/code. Use declarative assertions for simple checks and scripts for relationships and state transitions; avoid redundant checks everywhere.
- Chain server-generated IDs through runtime variables (`bru.setVar`), not committed environments or persistent setters. Capture only after checking a successful response; fail clearly on missing prerequisites and reset workflow variables at setup so stale IDs cannot be reused. Make workflow order explicit. Avoid assuming a shared board is empty or has only one record.
- Use fictional fixtures and documented stable missing IDs. Cleanup only records created by the run, and only if a real cleanup route exists. For APIs without deletion, document restart/reset prerequisites and state left behind. Do not invent cleanup endpoints.
- Add saved response examples when the installed Bruno version supports them; verify its schema first. Label simulated examples as fixtures, redact recorded data, and use runnable request/tests plus inline documentation when saved examples are unsupported.

## YAML readability

Write request bodies, scripts and request documentation as literal block scalars (`|-` when there is no final newline), with normal source indentation. Keep multiline JSON and JavaScript visible as source, not quoted strings containing escaped newlines or serializer-generated continuation escapes. Use two-space YAML indentation, including sequence items. Never use folded scalars (`>`) for executable code or payloads, since folding can alter their content.

When generating YAML, configure literal scalar output instead of accepting the serializer's default string style. Inspect the rendered files before delivery. For a formatting-only update, compare the parsed documents before and after to verify every value is unchanged, including payload whitespace and final newlines. Preserve deliberately malformed JSON examples and avoid reserializing them as valid JSON. Recheck the result with Bruno's parser; do not rename requests or reorganize folders as part of readability cleanup.

## Environments

Provide at least `local`, `dev`, `stage`, and `prod` using identical variable keys and lowercase names/files. Preserve additional environments. Never rename an existing environment without checking its consumers.

- Set local from observed application binding/context path. Use deliberately non-routable `.invalid` placeholders for unconfigured remote origins and document them as unconfigured. Never infer real deployment URLs.
- Keep credentials out of committed files, examples, reports and command-line arguments. Use Bruno secret storage or process/CI secrets; commit only variable names and harmless defaults. Add auth variables only if the API uses them.
- Creating/updating files is not permission to call remote systems. Validate offline first, then run authorized local scenarios. Do not run dev/stage/prod suites without scope-specific authorization. Keep production checks read-only by default; writes need explicit authorization for that environment and scenario.
- Isolate mutation/negative scenarios from a read-only smoke selection. Inspect inherited scripts as well as HTTP methods before treating a request as read-only.

## Validate and hand off

1. Parse all modified YAML/JSON and validate against the compatible OpenCollection schema or Bruno parser. YAML parsing alone is not Bruno validation. Confirm variable resolution, sibling sequences, format compatibility and all four environments.
2. Maintain a concise operation coverage record beside the collection: source contract path/revision or hash, Bruno/tooling versions tested, method/path-to-standalone-request mapping, scenario coverage, and intentional exclusions. Keep generated reports and sensitive values out of Git.
3. Review the complete diff for endpoint drift, lost scripts/auth, hardcoded IDs/URLs/secrets, unsupported settings and changed references. Include shared parent files in the review.
4. Import/parse with the available Bruno desktop or CLI, run authorized local tests including standalone inputs and chained/error scenarios, and record exact commands/results. Use the installed CLI's help to confirm runner/filter/report flags. If tooling or the service is unavailable, state which validation layers remain pending; do not claim execution from static inspection.
5. On updates, report added/changed/removed operations and preserved custom workflows. Flag contract-versus-implementation disagreements for resolution rather than inventing a third contract. Do not add Swagger dependencies, publish documentation, commit changes, or migrate formats solely because this skill is used.
