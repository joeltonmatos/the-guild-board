# Java and Spring guidelines

Use the project [technology guide](TECHNOLOGY.md) for JDK and dependency pins, the Maven Wrapper, and standard Google Java Format. Run the wrapper from `app/` so the same build and formatting checks apply in the terminal, IDE, and CI.

## Code and dependencies

- Organize by business capability first. Use the [package layout and dependency rules](ARCHITECTURE.md#package-layout) to place code.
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