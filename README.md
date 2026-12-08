# The Guild Board

The first hands-on project in **Java Questline**. Build a Spring Boot REST API where tabletop RPG session facilitators post quests and adventuring parties browse and claim them. A party is a group of players. No tabletop RPG experience is needed.

**Status:** The local starter builds and serves local health. The quest API is pending. Use [RESUME](docs/RESUME.md) to find the current objective and verification evidence.

## Start here

- **Join the POD.** Read the [overview](docs/OVERVIEW.md), find the active story in the [handoff](docs/RESUME.md), and take one test or implementation slice with a pairing partner.
- **Build a story.** Read its acceptance examples in the [backlog](docs/BACKLOG.md), the [domain and HTTP contract](docs/DOMAIN-DESIGN.md), and the active development plan. The [roadmap](docs/ROADMAP.md) shows the order.
- **Work with an AI pair.** Start with [AGENTS.md](AGENTS.md). The [AI pairing guide](docs/AI-PAIRING.md) defines a local workflow and the assistant entry points.

## Project guidelines

| Guide | Use it for |
| --- | --- |
| [Project instructions](AGENTS.md) | Contributor and assistant workflow |
| [Architecture](docs/ARCHITECTURE.md) | Modular monolith layout and dependency direction |
| [Java and Spring guidelines](docs/JAVA-GUIDELINES.md) | Java design, wiring, and verification |
| [HTTP API guidelines](docs/API-GUIDELINES.md) | HTTP conventions and compatibility |
| [Quest domain and HTTP contract](docs/DOMAIN-DESIGN.md) | Quest behavior, routes, payloads, and examples |

## The first demo

Post **The Bell Beneath the Marsh**, see it on the open board, and claim it for **The Lantern Company**. A second party receives HTTP `409`. Read the quest by ID to confirm the first party kept the claim, then refresh the open board. The [quest API demo](docs/development/M1-quest-board-api.md#acceptance-demo) includes the commands.

## Local development

The [technology guide](docs/TECHNOLOGY.md) defines the JDK, build and formatting baseline. Run these commands from this project's root on macOS or Linux. Use `mvnw.cmd` in Windows PowerShell.

```sh
cd app
java -version
./mvnw --version
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress spring-boot:run
```

While the app runs, check it from a second terminal with `curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health`. Expect `{"status":"UP"}`. If the port is taken, set `SERVER_PORT` when launching and use that port in the health URL. First use downloads Maven and dependencies. Quests reset when the application restarts.

Required: JDK 25 and first-run network access to download Maven and dependencies. Select JDK 25 through `JAVA_HOME` and `PATH`; confirm both version commands above report Java 25. A separate Maven installation is unnecessary.

From `app/`, use `./mvnw spotless:check` to check formatting without changing source and `./mvnw spotless:apply` to repair it. `clean verify` includes the formatting check.

For IntelliJ IDEA, import `app/pom.xml`, select JDK 25 for the project SDK and Maven importer/runner, and use the Maven Wrapper. For VS Code, open this folder with Extension Pack for Java, select JDK 25, and import the Maven project under `app/`; Spring Boot Extension Pack is optional. Actual IDE import verification remains pending.

The GitHub Actions workflow runs the same verification command with Temurin 25. For a nested copy in another repository, integrate the workflow into that repository's root `.github/workflows/` and adjust its working directory and cache paths.

## Move the project to another repository

Copy this entire directory, including hidden files and folders. Treat it as the project root. Preserve its relative paths and preserve the Maven Wrapper's executable bit. All required project guidance is within the directory. See the [transfer and assistant setup](docs/AI-PAIRING.md#transfer-and-discovery) for destinations that keep it in a subdirectory or already have assistant instructions. Use fictional fixture data in both copies.
