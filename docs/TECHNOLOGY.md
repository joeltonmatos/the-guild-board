# Technology and developer experience

**Status:** The starter toolchain is implemented and locally verified; see the starter plan for evidence and pending
host checks.

| Need         | Initial choice                                                                                                                           | Why and trade-off                                                                                                                                |
|--------------|------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------|
| Java         | **JDK 25 LTS**, Eclipse Temurin for the reference CI environment. Record the exact CI JDK patch/build in the starter plan when verified. | Matches the Java baseline and keeps IDE and CI aligned. Any local Java 25 distribution that passes the build can be used.                        |
| HTTP runtime | **Spring Boot 4.1.x**, with **4.1.3** pinned. Use Spring MVC, Bean Validation and Actuator health.                                       | Provides the HTTP and validation conventions the POD will practise. Confirm the supported stable patch at kickoff and pin it in the project POM. |
| Build        | **Maven Wrapper 3.3.4** with **Maven 3.10.2** as reference, using the script-only wrapper.                                               | Contributors need a JDK and first-run download access. The POM and wrapper travel with the project.                                              |
| Formatting   | **Spotless Maven 3.10.4** with **google-java-format 1.30.0**, in standard Google style (2-space indentation), as the reference pair.     | Enforce consistent formatting through the build. Confirm the pair works with the selected JDK and align IDE settings.                            |
| Tests        | **JUnit Jupiter**, **AssertJ** and **Spring Boot Test**, using Boot-managed versions.                                                    | Keep plain Java tests fast and use Spring tests where HTTP mappings and wiring matter.                                                           |
| Storage      | Java in-memory collection with an atomic per-quest update.                                                                               | Allows the first exercise to run locally with zero external services. State resets at restart.                                                   |
| CI           | Same Maven Wrapper verification as local, with Java 25.                                                                                  | A project-owned verification command stays useful in any host. The destination's CI system owns runner and workflow registration.                |

Resolve the published stable patch for the chosen Spring Boot line against its support and security notices. Prefer Boot
dependency management. Pin the Boot parent, Maven distribution and directly configured build or formatting plugins in
the POM or wrapper as appropriate. Set `distributionSha256Sum` from the verified Maven release artifact and record the
exact JDK vendor and patch used to verify the starter. Keep the verified version list in the starter plan and the actual
pins in the build files.

Official references for version checks
are [Spring Boot 4.1](https://docs.spring.io/spring-boot/4.1/system-requirements.html), [Temurin 25](https://adoptium.net/temurin/releases/?version=25), [Maven Wrapper](https://maven.apache.org/tools/wrapper/), [Maven downloads](https://maven.apache.org/download.cgi),
and [Spotless Maven](https://github.com/diffplug/spotless/tree/main/plugin-maven).

For the first-session sequence and the path from a backlog item to a PR, use the [contribution guide](../CONTRIBUTING.md).

## Review the resolved build after setup

1. Run `clean verify`, `help:effective-pom` and `dependency:tree` from `app/` using the wrapper. Review the build and
   startup logs, the effective parent and plugin versions, and the selected direct and transitive dependencies. Check
   IDE warnings against the same JDK and Maven model.
2. Check affected versions against official release and security notices, including
   the [Spring security advisories](https://spring.io/security/). Use the destination's dependency scanner when
   available. Record which dependency scopes or build tools were checked and any coverage gaps. A clean build is only
   build evidence.
3. Fix incompatible, unsupported or untrusted components and actionable advisories before closing the review. Prefer a
   supported Boot patch to scattered transitive overrides. For a necessary override, record why it is needed and when to
   remove it. For a nonblocking warning, record the cause and what should trigger a fix. If a component's integrity
   remains in doubt, stop using it until its origin and replacement are verified.
4. After any change, re-resolve the dependency tree, rerun the build and health checks, and recheck the affected
   advisories or scan findings. Record the original finding, the resolved version and the verification outcome in the
   active plan.

## Local conventions

- Keep the build in `app/` with its POM, wrapper scripts and wrapper configuration inside the project. Document any
  version-manager file locally if the team adopts one. A particular editor or version manager is optional.
- Select Java 25 in the terminal and IDE. Import `app/pom.xml` in IntelliJ or open the project in VS Code with the
  Extension Pack for Java and optional Spring Boot Extension Pack. Use the Maven Wrapper as the source of build and
  format verification. For local HTTP checks, use curl or PowerShell's `Invoke-RestMethod`.
- From `app/`, run `./mvnw --batch-mode --no-transfer-progress clean verify` locally and in CI, with Spotless wired into
  the lifecycle. Make formatting an explicit action with `./mvnw spotless:apply`.
- Use loopback and port 8080 by default. Use `SERVER_PORT` to resolve port conflicts. Expose health only through
  Actuator. The exercise needs no secrets, external service profiles or environment file.
- Maintain the [README](../README.md) with commands that match the delivered build.

## Format documentation and configuration on save

The root `.editorconfig` shares UTF-8, LF line endings, two-space indentation and final-newline rules for Markdown,
YAML, JSON, XML and other listed text formats. Markdown trailing spaces are preserved because they can encode hard line
breaks. Java formatting remains owned by Spotless. These are editor rules; Maven does not check non-Java formatting.

In IntelliJ IDEA on macOS:

1. Open Settings (`⌘,`) → Editor → Code Style and ensure EditorConfig support is enabled. The bundled EditorConfig
   plugin must be enabled.
2. Open Tools → Actions on Save and enable Reformat code.
3. In the file-type selector, select Markdown, YAML, JSON and XML (plus other desired non-Java types), and deselect
   Java. Select Whole file for consistent formatting of each saved file.
4. Apply the settings. Edit and save a YAML or JSON file; the indentation widget should indicate that `.editorconfig`
   applies. Review the diff to confirm the result.

The shared file supplies the listed rules; formatting options it does not define, such as Markdown wrapping and table
layout, still come from the IDE's code style. To share additional IntelliJ options, export the project scheme through
Editor → Code Style → scheme actions → Export → EditorConfig File, then retain only the relevant non-Java sections and
review the changes. Actions on Save is a per-IDE setup step and is not enabled by `.editorconfig` itself.

## Setup troubleshooting

Run the README commands from `app/`; the wrapper and POM live there. Use `./mvnw` on macOS/Linux and `.\mvnw.cmd` in Windows PowerShell. First use needs network access to download Maven and dependencies.

| Symptom | What to check |
| --- | --- |
| Java is missing or the build reports the wrong release | Install JDK 25, set `JAVA_HOME` to its installation directory, and put its `bin` on `PATH`. Reopen the terminal and check both `java -version` and the wrapper's `--version`. |
| Terminal build passes but IDE import or tests fail | Import `app/pom.xml`; select JDK 25 for the project SDK, Maven importer and runner, and select the Maven Wrapper. Reload the Maven project. |
| The wrapper cannot download Maven or dependencies | Check network access and your organization's proxy or certificate configuration. Share the failing download or error with your partner, omitting credentials. |
| The server cannot bind port 8080 | Choose an available port with `SERVER_PORT` and update the health and demo URLs, or the selected Bruno environment's base URL. |
| `clean verify` reports Java formatting errors | Run `./mvnw spotless:apply` from `app/`, review the diff and rerun verification. |
| Quests disappear after restarting | This is the current in-memory behavior. Persistent PostgreSQL storage is planned; it is not required for today's setup. |

If a problem remains, share the command, working directory relative to the project, Java/wrapper versions and relevant error with your pairing partner. Record a reproducible setup gap in the active plan and improve these instructions once the fix is verified.
