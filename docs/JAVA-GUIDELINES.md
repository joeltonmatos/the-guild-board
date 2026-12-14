# Java and Spring guidelines

Use the project [technology guide](TECHNOLOGY.md) for JDK and dependency pins, the Maven Wrapper, and standard Google Java Format. Run the wrapper from `app/` so the same build and formatting checks apply in the terminal, IDE, and CI.

## Code and dependencies

- Organize code and tests by owning business capability first. Add its own domain, application and adapter packages as needed; use a clearly owned shared location only for genuinely shared responsibilities. Follow the [package layout and dependency rules](ARCHITECTURE.md#package-layout).
- Use constructor injection for components that need collaborators. Keep Spring wiring at the application boundary and keep domain objects plain Java.
- Give operations and types names from the domain. Use immutable values where practical. Use records for simple data carriers such as HTTP payloads or application commands when they fit.
- Keep transport validation in the HTTP adapter and business invariants in the domain. Use Java types for IDs and times after parsing at the boundary. Obtain the current time through a clock the use case can control when behavior depends on it.
- Keep interfaces narrow. Introduce a port where a use case needs a boundary such as storage. Add abstractions as responsibilities become concrete.
- Validate required configuration at startup. Keep credentials and machine-specific settings out of source and fixtures.

## Verification

- Test domain rules with plain Java. Use deterministic inputs, including IDs and time where relevant.
- Exercise the use case and storage boundary where consistency matters. For a concurrent claim, assert that one party wins and that the stored quest keeps that party.
- Use focused Spring HTTP tests for request validation, response mapping, failure codes, and the API flow. Compare the observed behavior with the [quest contract](DOMAIN-DESIGN.md#http-contract).
- Review dependencies in the changed packages against the [architecture](ARCHITECTURE.md). Record what ran and what remains pending in the milestone evidence.

## JPA and transactions

- Keep JPA entities, repositories and ORM mappings in the owning capability’s storage adapter, such as `quest.adapter.storage` or, if introduced, `guild.adapter.storage`. Add a `jpa` subpackage when it helps organize a concrete need. Domain records and application ports remain plain Java; expose domain values through the capability’s storage port, not managed entities or repositories.
- Prefer identifiers and explicit application interfaces for cross-capability references; assess ownership, loading and transaction coupling before introducing a JPA relationship across capabilities.
- Give persistence entities a protected no-argument constructor and explicit column names, lengths and enum string mapping. Map to immutable domain values within the transaction. Avoid generated setters or entity equality based on mutable fields; add relationships only when a use case requires them.
- Use constructor injection for the adapter's `EntityManager`. Keep transaction boundaries on public adapter operations invoked through Spring's proxy. A claim uses one Read Committed transaction, a pessimistic write lock, the existing domain transition and a managed-entity update before commit. Do not split the read and update across transactions or rely on self-invocation for transaction advice.
- Flyway defines schema and constraints; Hibernate validates it. Disable open-in-view so HTTP serialization cannot trigger database access. Browse using an explicit posting sequence, independent of timestamps or UUID order.
- Supply a microsecond UTC clock when composing the service so a created response and PostgreSQL reads retain the same timestamp precision.
- Keep fast HTTP tests explicitly wired to the in-memory adapter. Run database mapping, migration, constraint and locking checks against real PostgreSQL through the integration profile, using an isolated disposable database. Verify concurrent claims through independent HTTP requests.
