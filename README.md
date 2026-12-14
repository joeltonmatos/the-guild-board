# The Guild Board

The first hands-on project in **Java Questline**. Build a Spring Boot REST API where tabletop RPG session facilitators post quests and adventuring parties browse and claim them. A party is a group of players. No tabletop RPG experience is needed.

**Status:** The local API supports posting, browsing, reading, and claiming quests. Claims are atomic, and quest data resets on restart. Use [RESUME](docs/RESUME.md) to find the current objective and verification evidence.

## Start here

- **Join the POD.** Follow [your first contribution](CONTRIBUTING.md): set up the environment, try the demo, choose a small backlog slice with the POD, and open a pull request.
- **Build a story.** Read its acceptance examples in the [backlog](docs/BACKLOG.md), the [domain and HTTP contract](docs/DOMAIN-DESIGN.md), and the active development plan. The [roadmap](docs/ROADMAP.md) shows the order.
- **Work with an AI pair.** Start with [AGENTS.md](AGENTS.md). The [AI pairing guide](docs/AI-PAIRING.md) defines a local workflow and the assistant entry points.

## Project guidelines

| Guide | Use it for |
| --- | --- |
| [Contribution guide](CONTRIBUTING.md) | First session, story selection, planning, branches and pull requests |
| [Project instructions](AGENTS.md) | Shared development rules and task-specific reading |
| [Architecture](docs/ARCHITECTURE.md) | Modular monolith layout and dependency direction |
| [Java and Spring guidelines](docs/JAVA-GUIDELINES.md) | Java design, wiring, and verification |
| [HTTP API guidelines](docs/API-GUIDELINES.md) | HTTP conventions and compatibility |
| [Quest domain and HTTP contract](docs/DOMAIN-DESIGN.md) | Quest behavior, routes, payloads, and examples |

## The first demo

Start a fresh process with the commands below.

Post **The Bell Beneath the Marsh**, see it on the open board, and claim it for **The Lantern Company**. A second party receives HTTP `409`. Read the quest by ID to confirm the first party kept the claim, then refresh the open board. The [quest API demo](docs/development/M1-quest-board-api.md#acceptance-demo) includes the commands.

For Bruno, open `bruno/guild-board/` and select `local`. See the [collection guide](bruno/guild-board/coverage.md) for read-only checks, the complete workflow, environments and execution evidence.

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

Required: Git for contributing, JDK 25 and first-run network access to download Maven and dependencies. Select JDK 25 through `JAVA_HOME` and `PATH`; confirm both version commands above report Java 25. A separate Maven installation is unnecessary.

From `app/`, use `./mvnw spotless:check` to check formatting without changing source and `./mvnw spotless:apply` to repair it. `clean verify` includes the formatting check.

For IntelliJ IDEA, import `app/pom.xml`, select JDK 25 for the project SDK and Maven importer/runner, and use the Maven Wrapper. For VS Code, open this folder with Extension Pack for Java, select JDK 25, and import the Maven project under `app/`; Spring Boot Extension Pack is optional. See [setup troubleshooting](docs/TECHNOLOGY.md#setup-troubleshooting) if the terminal and IDE disagree.

The GitHub Actions workflow runs the same verification command with Temurin 25. For a nested copy in another repository, integrate the workflow into that repository's root `.github/workflows/` and adjust its working directory and cache paths.
