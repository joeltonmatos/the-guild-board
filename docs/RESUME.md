# Current state and handoff

**Current outcome:** M0 local starter delivered for GB-001 and GB-002. Quest behavior remains pending for M1.

The standalone `app/` project pins Spring Boot 4.1.3, Java 25, Maven Wrapper 3.3.4 / Maven 3.10.2, and Spotless 3.10.4 / google-java-format 1.30.0. It exposes loopback Actuator health only.

**Local verification (2026-12-08):** `./mvnw --batch-mode --no-transfer-progress clean verify` passes from `app/`, including two HTTP health/exposure tests. Effective POM and dependency tree reviewed. Default health, occupied-port failure, SERVER_PORT override, formatting drift/nonmutation/apply, and clean-copy build/startup passed. Local JDK was Oracle OpenJDK 25+35-3488. See the [M0 evidence and review scope](development/M0-local-starter.md).

**Pending host checks:** Import the Maven project and confirm JDK alignment in an IDE; test actual Claude/Copilot discovery; run destination CI and comprehensive dependency scanning. The GitHub Actions workflow is delivered, but this repository has no commits or remote CI run yet. Codex read the updated local instructions and checked both task-based reading scenarios explicitly; automatic discovery in a fresh host is unverified.

**Next contribution:** Follow README setup from a clean copy and close the remaining host checks. The next implementation milestone is [M1](development/M1-quest-board-api.md), beginning with GB-003. Keep domain behavior within its documented contract.

**M0 review:** Confirmed alignment with the updated modular monolith and Java guidelines. HTTP checks now use bounded requests and strict JSON semantics. Restored README setup and M0 evidence without changing the new contributor instructions.
