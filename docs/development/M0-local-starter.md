# M0 · Local starter

**Status:** Local starter verified; host checks remain pending. Owns GB-001 and GB-002 from the [backlog](../BACKLOG.md).

## Baseline and outcome

Kickoff was documentation-only on an unborn `main` branch (no commit). Foundation files were staged; existing contributor changes were preserved. The folder holds the project instructions and technical guidelines. Deliver a standalone Maven/Spring Boot starter that any POD participant can build, test and run from a clean copy.

## Ordered work and acceptance

| Order | Story | Work | Verify |
| --- | --- | --- | --- |
| 1 | GB-001 | Recheck version-specific release guidance, resolve the [toolchain](../TECHNOLOGY.md), and record exact JDK/build/test versions used. Create `app/pom.xml` and generate the wrapper scripts and checksum-pinned distribution configuration under `app/`. Use `org.javaquestline.guildboard` as the application root package and `guild-board` as the artifact ID. Place the Spring Boot entry point at the root described in the [package layout](../ARCHITECTURE.md#package-layout). Add project-local ignore rules for build output and personal editor settings. | `java -version` and `./mvnw --version` agree with the recorded environment. A clean copy resolves dependencies with documented first-run network access. |
| 2 | GB-001 | Add Spring MVC, validation, Actuator and Boot-managed test dependencies. Bind locally by default and expose only Actuator health. Add a health test over HTTP and wire Spotless with standard Google Java Format into the normal build. | Wrapper `clean verify` executes style and test checks. Start the app and verify `GET /actuator/health` gives `200` and `{"status":"UP"}`. Confirm a conflicting port fails clearly and the documented alternate port works. |
| 3 | GB-001 | Set up the [developer tools](../TECHNOLOGY.md#local-conventions) in one IDE and document the other supported setup. Confirm the IDE uses the same JDK and Maven project. Exercise a deliberate formatting drift and restore it with the documented format command. | README shows the required and optional tools, how to check the JDK and wrapper, and the run, test and formatting commands. Format check detects drift and leaves the file untouched. |
| 4 | GB-001 | Perform the [resolved build review](../TECHNOLOGY.md#review-the-resolved-build-after-setup). Check Maven warnings, effective plugin versions, the dependency tree, artifact integrity and applicable advisories. Repair findings and repeat verification. | Record the verified pins, review source and scope, findings and dispositions, and the final build and health results. |
| 5 | GB-002 | Review the [assistant entry points](../AI-PAIRING.md#transfer-and-discovery). Point Codex, Claude and Copilot at the local instructions and run both [discovery scenarios](../AI-PAIRING.md#discovery-scenarios) in each available host. Document any recipient-side instruction registration. | Each available host identifies the active milestone, the exact local verification command and working directory, and the expected guides for each task. Record per-host evidence or the reason the check remains pending. |
| 6 | GB-002 | Copy the project folder, including hidden files, to a clean directory. Check the delivered text and configuration for personal identifiers, upstream references and paths outside the project. Confirm wrapper permissions and rerun the build and health check from the copy. | The copied folder resolves its own instructions and build and passes the same checks. Record the portability check separately from assistant discovery. |
| 7 | GB-002 | Define CI setup using the destination's runner with Java 25 and the same wrapper command in `app/`. If an accessible GitHub Actions host is used, register a minimal workflow at its repository root, scope jobs to the app when appropriate, and key Maven caching to the POM and wrapper inputs. | Capture the actual run and commit for any reachable host. If destination CI is unavailable, keep that verification pending and leave the exact command and expected result in the handoff. |

Use [architecture](../ARCHITECTURE.md) for the local runtime boundary. Keep binding to loopback safe by default. No credentials or external services are needed. Skip CD while there is no deployment target.

## Verification commands

From `app/` on macOS or Linux:

```sh
java -version
./mvnw --version
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress help:effective-pom -Doutput=target/effective-pom.xml
./mvnw --batch-mode --no-transfer-progress dependency:tree -DoutputFile=target/dependency-tree.txt
./mvnw --batch-mode --no-transfer-progress spring-boot:run
```

From another terminal:

```sh
curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health
```

The same wrapper commands apply on Windows using `mvnw.cmd`. Stop the process after the check. Test that a formatting drift is reported by the check without rewriting files. Record compilation, testing, startup and compatibility warnings and how they were resolved.

## Toolchain and dependency review record

At kickoff, record exact values for JDK vendor and build, Boot parent, Maven Wrapper version, Maven distribution and checksum, Spotless and google-java-format, and the Boot-managed test versions resolved by Maven. Include the date and the command or file that confirms each value.

| Finding and source | Affected component and resolved version | Action or follow-up trigger | Recheck evidence |
| --- | --- | --- | --- |
| [Boot release](https://spring.io/blog/2026/11/20/spring-boot-4-1-3-available-now/) and [requirements](https://docs.spring.io/spring-boot/4.1/system-requirements.html), checked at initial implementation. | Boot 4.1.3, Spring 7.0.11; Java 25 supported. | Updated original candidate 4.1.2; retained Boot-managed dependencies. | Effective POM and dependency tree regenerated during review; clean verify passes. |
| [Maven release](https://maven.apache.org/docs/3.10.2/release-notes.html). | Maven 3.10.2, script-only Wrapper 3.3.4. | Distribution ZIP verified against Central SHA-512 at implementation; derived SHA-256 pinned in wrapper properties. PGP signature not checked. | Wrapper reports Maven 3.10.2 and Java 25; clean-copy build passes. |
| Targeted [Spring](https://spring.io/security/) and [Tomcat](https://tomcat.apache.org/security-11.html) advisory review at implementation. | Tomcat 11.0.27; listed issues through 11.0.26 do not affect it. Listed Security/Data/AI/Vault components absent. | No actionable finding within inspected scope. Comprehensive transitive/build-tool scanning remains pending destination tooling. | Runtime and test dependency tree reviewed; this is not a complete vulnerability scan. |
| Observed Java 25 warnings. | Spotless 3.10.4 / spotless-lib 4.10.4 uses deprecated Unsafe; Boot test tooling dynamically loads Byte Buddy 1.18.17. | Nonblocking on Java 25. Recheck when formatter, test tooling or JDK changes; warnings remain visible. | Build and both HTTP tests pass. |

## Acceptance ledger and handoff

| Gate | Current evidence |
| --- | --- |
| Standalone build, formatting and HTTP health | PASS: clean verify; two HTTP tests check health status, JSON content type, exact semantic body and unexposed env/info endpoints. |
| IDE setup and formatting drift check | PASS: deliberate drift rejected without mutation; apply restored source exactly. README documents IntelliJ and VS Code. Actual IDE import/JDK alignment pending. |
| Resolved version, warning and advisory review | Effective POM and tree regenerated. Pins and warning dispositions recorded; complete scanning pending. |
| Alternate port and clean folder copy | PASS: 8080 health; occupied-port failure; SERVER_PORT=18080 health; temporary copy including hidden guidance and executable wrapper builds and serves health. Copy reused local Maven cache. |
| Assistant instruction discovery | Codex explicitly read all updated guides. Formatter scenario selects TECHNOLOGY.md; claim-error scenario selects JAVA-GUIDELINES.md, API-GUIDELINES.md and DOMAIN-DESIGN.md. M0 verification is ./mvnw --batch-mode --no-transfer-progress clean verify from app/. Fresh-session automatic discovery and Claude/Copilot hosts remain pending. |
| Remote CI | Workflow delivered for repository-root layout; no commit/push/run performed. Destination run remains pending. |

Record the observed results and pending checks in [RESUME](../RESUME.md). Leave a short joining story that a participant can run from a clean copy.

## Implementation and design review · 2026-12-08

Read the updated AGENTS.md, Copilot entry point, AI pairing discovery scenarios, Java/API guidelines, architecture package rules, technology guide, README, RESUME and milestone plans. M0 retains only the Boot entry point at `org.javaquestline.guildboard`; business packages are created during M1 as responsibilities arise. No quest behavior or extra architectural framework is needed for this starter.

Review corrections: restored README setup and this evidence ledger after documentation edits reintroduced the planned state. Split the HTTP test into health and endpoint-exposure cases, added five-second connection/request timeouts, and compared strict JSON semantics rather than serialized whitespace. Existing JSONAssert comes from the Boot-managed test starter; no dependency added.

Verified local JDK: Oracle OpenJDK 25+35-3488 (`java -version`; wrapper reports vendor Oracle Corporation). CI reference remains Temurin 25; its exact patch/build is pending an actual host run. Maven Wrapper 3.3.4, Maven 3.10.2 and checksum are recorded in `app/.mvn/wrapper/maven-wrapper.properties`; Boot parent 4.1.3, Spotless 3.10.4 and google-java-format 1.30.0 are pinned in the POM. Boot-managed test versions: JUnit Jupiter 6.0.3, AssertJ 3.27.7, Mockito 5.23.0 and Boot Test 4.1.3. Effective lifecycle plugins include compiler 3.15.0, Surefire 3.5.6, clean/resources 3.5.0 and jar 3.5.1. Generated build reports are under ignored `app/target/`.

Commands run from `app/`: `./mvnw --version`, `./mvnw --batch-mode --no-transfer-progress spotless:apply clean verify help:effective-pom -Doutput=target/effective-pom.xml dependency:tree -DoutputFile=target/dependency-tree.txt`. Packaged startup, occupied port, alternate port, drift and clean-copy checks were repeated after test changes. Original artifact integrity and advisory checks are implementation evidence, not a newly completed comprehensive scan.

Next joining contribution: import the Maven project with JDK 25, run README verification, exercise both discovery scenarios in fresh available assistant hosts, and capture destination CI/scanner results. M1 then begins with GB-003 under its owning plan.
