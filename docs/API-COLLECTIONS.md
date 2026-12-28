# API contract and collection maintenance

Use this policy when changing an HTTP operation or creating/updating an executable API collection. The shared [Bruno skill](../.github/skills/bruno-collections/SKILL.md) defines the collection workflow and four-environment baseline.

## Contract ownership

The accepted Phase 1 business/HTTP contract is [DOMAIN-DESIGN.md](DOMAIN-DESIGN.md); guild registry and party routes are specified by the [guild registry and party-roster contract](development/M5-guild-registry-and-party-rosters.md#http-contract-for-this-milestone). Routes, request validation, DTOs and error mapping live in the HTTP adapter owned by each capability under `app/src/main/java/org/javaquestline/guildboard/`; the matching HTTP tests verify actual behavior. Actuator health is defined by application configuration and health tests. Read both contract and implementation, and report disagreements before propagating them into examples.

For the running application, inventory the quest routes listed in the contract and `GET /actuator/health`. When delivering a guild, geography or quest enhancement milestone, use its owning plan and the applicable [guild quest design](EPISODE-2-DESIGN.md#http-boundary-and-upgrade), [geography design](GEOGRAPHY-DESIGN.md) or [quest enhancement design](QUEST-ENHANCEMENTS-DESIGN.md) to inventory its routes. Preserve the existing v1 requests and scenarios. Authentication, whole-resource deletion and public deployments are not implemented; removing a party member is supported. A reference collection under `docs/bruno-example/` belongs to a different application and is not a source of endpoints or credentials.

## Change control

When an endpoint, schema, validation rule, status, error or authentication behavior changes:

1. Update the accepted contract and application HTTP checks together.
2. Inventory the maintained collection and read its complete structure before editing. Map method/path to requests and identify inherited scripts, auth, variable and ordering effects.
3. Update the standalone request under `endpoints/<capability>/` and any affected executable scenarios. Keep one standalone request per method and route. Preserve custom workflows and keep their runtime captures separate from manual inputs. Record both kinds of coverage and the source contract revision or hash beside the collection.
4. Validate syntax/schema and use the available compatible Bruno tooling. Run authorized local scenarios and report remote or unavailable checks separately. Include contract, application tests and collection changes in the same review when a maintained collection exists.

The maintained application collection is [bruno/guild-board](../bruno/guild-board/coverage.md). The supplied example remains reference material. Environment files must include local, dev, stage and prod, with unconfigured remote origins represented by `.invalid` placeholders.

## OpenAPI recommendation

A versioned OpenAPI document is the recommended future machine-readable control point for operation IDs, paths, parameters, schemas, response codes, examples and security schemes. Swagger UI is a viewer, not a separate source of truth.

Choose one ownership model when adopting it: a maintained design-first `api/openapi.yaml` verified against application tests, or a code-first document generated from compatible application annotations/configuration and checked for drift in CI. Do not maintain two independently edited specifications. In either model, keep behavioral invariants in the domain contract/tests and hand-authored Bruno workflows alongside imported/generated request definitions; OpenAPI import alone cannot recreate them.

Adopting OpenAPI generation or a Swagger dependency is separate application work. Until then, use the existing contract plus verified routes/tests and coverage records; do not fabricate a specification endpoint or add runtime dependencies for collection generation.
