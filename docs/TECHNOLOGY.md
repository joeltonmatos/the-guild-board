# Technology and developer experience

**Status:** The application uses PostgreSQL through JPA/Hibernate and Flyway. See the [storage plan](development/M2-postgresql-quest-storage.md#evidence-and-handoff) for verification and pending checks.

| Need         | Choice                                                                                                                           | Why and trade-off                                                                                                                                |
|--------------|------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------|
| Java         | **JDK 25 LTS**, Eclipse Temurin for the reference CI environment. Record the exact CI JDK patch/build in the starter plan when verified. | Matches the Java baseline and keeps IDE and CI aligned. Any local Java 25 distribution that passes the build can be used.                        |
| HTTP runtime | **Spring Boot 4.1.x**, with **4.1.3** pinned. Use Spring MVC, Bean Validation and Actuator health.                                       | Provides the HTTP and validation conventions the POD will practise. Confirm the supported stable patch at kickoff and pin it in the project POM. |
| Build        | **Maven Wrapper 3.3.4** with **Maven 3.10.2** as reference, using the script-only wrapper.                                               | Contributors need a JDK and first-run download access. The POM and wrapper travel with the project.                                              |
| Formatting   | **Spotless Maven 3.10.4** with **google-java-format 1.30.0**, in standard Google style (2-space indentation), as the reference pair.     | Enforce consistent formatting through the build. Confirm the pair works with the selected JDK and align IDE settings.                            |
| Tests        | **JUnit Jupiter**, **AssertJ** and **Spring Boot Test**, using Boot-managed versions.                                                    | Keep plain Java tests fast and use Spring tests where HTTP mappings and wiring matter.                                                           |
| Storage      | PostgreSQL 18.7, JPA/Hibernate adapter, Flyway migrations.                                                                               | Preserves quests across restarts and uses row locks for atomic claims. In-memory storage remains available to fast tests.                                                   |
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
  Actuator. Spring Boot imports the ignored local `.env` from the project root or `app/` working directory. Exported datasource variables take precedence. The test profiles skip the local file. Keep database credentials out of source.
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

Run the Maven commands from `app/`; the wrapper and POM live there. Use `./mvnw` on macOS/Linux and `.\mvnw.cmd` in Windows PowerShell. First use needs network access to download Maven and dependencies.

| Symptom | What to check |
| --- | --- |
| Java is missing or the release is wrong | Install JDK 25, set `JAVA_HOME` to its installation directory and put its `bin` on `PATH`. Confirm `java -version` and the wrapper's `--version` both select Java 25. |
| The IDE fails while the terminal build passes | Import `app/pom.xml`, select JDK 25 for the project SDK and Maven importer/runner, select the wrapper and reload Maven. Set the run configuration’s working directory to the project root or `app/` so Spring Boot can find `.env`. |
| The wrapper cannot download artifacts | Check network, proxy and certificate settings with your partner. Share the relevant error without credentials. |
| The application cannot authenticate to PostgreSQL | If the error shows `${SPRING_DATASOURCE_USERNAME}`, check the working directory and that `.env` contains the datasource keys. Otherwise, confirm the configured credentials match the user initialized in the volume. Editing `.env` does not alter an existing database user's password. |
| The application cannot connect to PostgreSQL | Check the Colima runtime/context below, Compose health, and that the host port and database name match the datasource URL. |
| The server cannot bind port 8080 | Choose an available port with `SERVER_PORT` and update the health and demo URLs, or the selected Bruno environment's base URL. |
| `clean verify` reports Java formatting errors | Run `./mvnw spotless:apply` from `app/`, review the diff and rerun verification. |
| Quests appear missing after restart | Check that the datasource points to the same database and the same Compose project and named volume are in use. |

If a problem remains, share the command, working directory relative to the project, Java/wrapper versions and relevant error with your pairing partner. Record a reproducible setup gap in the active plan and improve these instructions once the fix is verified.

## Colima and Docker Compose on macOS

Colima is the default macOS Docker runtime for this project. Spring Boot runs on the host; Compose runs PostgreSQL. Linux and CI can use their Docker Engine directly.

Install [Homebrew](https://brew.sh/) if needed, then install the runtime and CLI tools:

```sh
brew install colima docker docker-compose
brew --prefix
```

Homebrew provides the `docker-compose` executable. Verify it with `docker-compose version`; the README uses that spelling. The same Homebrew installation can also provide the `docker compose` plugin, but Docker must be configured to discover it. If you prefer `docker compose` and it is unavailable, merge `cliPluginsExtraDirs` into `~/.docker/config.json`, preserving existing keys. Use the absolute path printed by `brew --prefix` followed by `/lib/docker/cli-plugins`; for example, on an Apple Silicon Homebrew installation:

```json
{
  "cliPluginsExtraDirs": ["/opt/homebrew/lib/docker/cli-plugins"]
}
```

See the [Homebrew Compose instructions](https://formulae.brew.sh/formula/docker-compose). Do not replace an existing Docker configuration with this example wholesale.

In the terminal where you will run the project, clear overrides left by Podman, Docker Desktop or another runtime and select Colima:

```sh
unset DOCKER_HOST DOCKER_CONTEXT DOCKER_TLS_VERIFY DOCKER_CERT_PATH
colima start --runtime docker
docker context use colima
docker context show
docker info
docker-compose version
```

Expect context `colima`, a reachable Docker server and a Compose version. When Docker discovers the plugin, `docker compose` is an alternative spelling for the same Compose installation. Clearing overrides affects this shell only. If a new terminal restores an old socket, inspect your shell startup files for those exports. A Docker context supplies the socket; a manual `DOCKER_HOST` export is unnecessary. See [Colima runtimes and contexts](https://colima.run/docs/runtimes/).

For a temporary command against Colima without changing the saved context, use `docker --context colima info` after clearing the environment overrides. To return to another runtime, run `docker context ls` and `docker context use <previous-context>` with that runtime running. Use `colima stop` when finished with all Colima workloads. Stopping Colima makes its containers unavailable until the VM starts again; it preserves the VM's data.

| Symptom | Action |
| --- | --- |
| Docker points to a Podman or old Desktop socket | Clear the overrides above, then select `colima` and rerun `docker info`. |
| Cannot connect to the Colima socket | Run `colima status`, then `colima start --runtime docker` if stopped. |
| `docker-compose` is unknown | Check that the Homebrew Compose package is installed and its `bin` directory is on `PATH`. |
| `docker compose` is unknown | Use `docker-compose` or configure the Homebrew plugin directory above, then run `docker compose version`. |
| PostgreSQL's host port is already in use | Choose a free port in the project's local configuration and use the same port in the host datasource URL. |

## Persistence conventions

Spring Data JPA supplies Hibernate and transaction integration. The storage adapter uses `EntityManager` directly for its narrow operations; a Spring Data repository interface is unnecessary for this slice. The PostgreSQL image is pinned to `postgres:18.7`; its named volume mounts `/var/lib/postgresql`, as required by the [official image for PostgreSQL 18+](https://hub.docker.com/_/postgres).

Flyway owns versioned SQL migrations in `app/src/main/resources/db/migration/`. Hibernate uses `ddl-auto=validate` and `open-in-view=false`. Never use automatic schema updates to replace a migration. Keep Boot-managed Hibernate, Flyway and driver versions aligned; record resolved versions and verification in the owning plan. See [Spring Boot database initialization](https://docs.spring.io/spring-boot/4.1/how-to/data-initialization.html).

### Proposed migration naming for parallel development

Keep V1–V10 as shipped. For new scripts, use `V<YYYYMMDDHHmmss>__<snake_case_description>.sql` with a UTC timestamp to the second, for example `V20261228163000__create_continents.sql`. Each script needs a unique version. Keep dependent scripts in execution order. Flyway orders versions numerically, so the timestamp reduces duplicate versions while the merge order still matters. [Flyway versioned migrations](https://documentation.red-gate.com/flyway/flyway-concepts/migrations/versioned-migrations)

Before merging, compare each new version with the latest on `main` and the schema history of shared DEV if it is ahead. Rebase against `main` and give pending branch-only scripts later timestamps where needed, preserving their dependency order. Give scripts fresh timestamps only while their prior versions are confined to disposable databases. If a version is already applied in shared DEV, reconcile that history before merging and use forward migrations for corrections. Verify both a clean migration and an upgrade from the previous `main` schema. Keep Flyway's default `outOfOrder=false` so both paths follow the same version order. [Flyway out-of-order setting](https://documentation.red-gate.com/flyway/reference/configuration/flyway-namespace/flyway-out-of-order-setting)

Use the [README](../README.md#verification-and-database-lifecycle) for daily startup, isolated integration tests and volume lifecycle. Use the [Java guidelines](JAVA-GUIDELINES.md#jpa-and-transactions) for mapping and transaction rules.
