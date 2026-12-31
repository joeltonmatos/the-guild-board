# HTTP API guidelines

Use these conventions when designing or reviewing an HTTP operation. The [quest contract](DOMAIN-DESIGN.md#http-contract) owns the implemented v1 routes, payloads, and error codes. The [guild registry and party-roster contract](development/M5-guild-registry-and-party-rosters.md#http-contract-for-this-milestone) owns the implemented v2 registry and roster routes; the [guild quest design](EPISODE-2-DESIGN.md#http-boundary-and-upgrade) describes the planned guild-quest workflow. The [catalog HTTP contract](development/M8-geography-and-location-catalog.md#catalog-http-contract) defines the geography routes.

- Use versioned resource paths, JSON bodies, and consistent camel-case field names. Document IDs, timestamp format, required and nullable fields, validation limits, and ordering when these affect callers.
- Use `GET` for reads and `POST` for creating a quest or performing a domain operation such as claiming. Keep state transitions in named operations so the use case can enforce their rules.
- Return the documented success status. A creation response uses `201` and a `Location` pointing to the created resource. A successful read or claim returns `200`. An empty collection returns `200` with `[]`.
- Validate transport data at the HTTP boundary and map request DTOs to typed application inputs. Map results back to response DTOs. Keep storage records and framework details out of the JSON contract.
- Use Spring Problem Details with `application/problem+json` and the documented `code` extension for supported errors. Map invalid input to `400`, missing resources to `404`, and a claim conflict to `409`. Give safe, useful error details and omit implementation internals.
- For writes, document what a repeat request does and what happens to stored state on failure. A repeated claim conflicts and preserves the winning party.
- Keep compatible additions within v1. A removal, rename, or change to published meaning requires a versioning decision.
- Check the actual response status, headers, payload, and resulting state against the contract. Include malformed requests and business conflicts in the HTTP checks.