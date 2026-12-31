# The Guild Board

The first hands-on project in **Java Questline**. Build a Spring Boot REST API where tabletop RPG session facilitators post quests and adventuring parties browse and claim them. A party is a group of players. No tabletop RPG experience is needed.

**Status:** The v1 API supports posting, filtering, reading and claiming quests. Parties can hold up to three active claims, release them and report ended attempts. Quests support deadlines, descriptive prizes and partial edits while no attempt is active. Claims are atomic, and quest data persists in PostgreSQL across restarts. The v2 API exposes the configured guild and its 16 adventurer classes, supports adventurer registration and ranked parties, and supports guild-quest publication, discovery, qualified claims, release and party attempt history. The geography catalog supports continents, regions and locations, and the guild has a home in Thornhaven. Outcomes and earned-gold accounting are not implemented. Use [RESUME](docs/RESUME.md) for current verification evidence and follow-ups.

## What we built

The first delivery gives facilitators a quest board and adventuring parties a way to find and take quests. A facilitator can describe a quest, add a region, difficulty, claim deadline and descriptive prize, and edit its details while no party holds it. Parties can filter the v1 board, hold up to three quests, release a claim and record an outcome for an ended v1 attempt. The board preserves quests and attempt reports in PostgreSQL. The v2 guild registry provides the configured guild, its class catalog, adventurer registration and lookup, and party creation with roster additions, removals, reads and rank changes. Each adventurer can belong to one party, and a party can have at most five members. A facilitator can publish and browse guild quests; eligible registered parties claim by stable party ID, release attempts and read preserved party history. The claim snapshots the party name and offered gold; outcomes are not resolved and gold is not credited automatically.

Explore the [business flow and lifecycle](docs/OVERVIEW.md#how-the-quest-board-works), then try the demo below. The [roadmap](docs/ROADMAP.md) records the delivery scope and outstanding verification.

## Start here

- **Join the POD.** Follow [your first contribution](CONTRIBUTING.md): set up the environment, try the demo, choose a small backlog slice with the POD, and open a pull request.
- **Build a story.** Read its acceptance examples in the [backlog](docs/BACKLOG.md), the [domain and HTTP contract](docs/DOMAIN-DESIGN.md), and the active development plan. The [roadmap](docs/ROADMAP.md) groups delivery objectives; select a ready story using its dependencies.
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
| [Guild quest design](docs/EPISODE-2-DESIGN.md) | Registered parties, qualified claims and outcomes |
| [Geography design](docs/GEOGRAPHY-DESIGN.md) and [world reference](docs/WORLD-REFERENCE.md) | Catalog relationships, original lore and curated data |
| [Quest enhancements](docs/QUEST-ENHANCEMENTS-DESIGN.md) | Template catalog, publishing, guild quest editing and cancellation |

## The first demo

Start PostgreSQL and the application with the commands below. Existing quests remain on the board after a restart.

Post **The Bell Beneath the Marsh**, see it on the open board, and claim it for **The Lantern Company**. A second party receives HTTP `409`. Read the quest by ID to confirm the first party kept the claim, then refresh the open board. The [quest API demo](docs/development/M1-quest-board-api.md#acceptance-demo) includes the commands.

For Bruno, open `bruno/guild-board/` and select `local`. Use **Endpoints** to run an operation on its own, or select a test folder for checked examples. See the [collection guide](bruno/guild-board/coverage.md) for inputs and commands.

## Local development

Required: Git, JDK 25, Docker CLI with Compose, and first-run network access. On macOS use Colima as the default Docker runtime. Follow the [Colima installation and context setup](docs/TECHNOLOGY.md#colima-and-docker-compose-on-macos) first. The commands below use the Homebrew `docker-compose` executable; Docker installations with the Compose plugin can use `docker compose` instead. Linux and CI can use Docker Engine directly. Spring Boot runs on the host.

From this project root, create your local configuration once:

```sh
cp .env.example .env
```

Edit `.env` and choose a local password. Use plain, unquoted `KEY=value` lines so Compose and Spring Boot read the same values. For the local password, use letters, digits, `_` and `-`. Compose reads the ignored `.env` from the project root. Spring Boot imports it when launched from the project root or `app/`, and exported datasource variables take precedence. If you change the database name or host port, update `SPRING_DATASOURCE_URL` to match. Credentials initialize a new volume; editing them later does not change the database's existing users.

On macOS, start the runtime in the terminal where you will work:

```sh
unset DOCKER_HOST DOCKER_CONTEXT DOCKER_TLS_VERIFY DOCKER_CERT_PATH
colima start --runtime docker
docker context use colima
docker info
docker-compose version
```

Start PostgreSQL from the project root, then launch Spring Boot from `app/`:

```sh
docker-compose config --quiet
docker-compose up -d --wait db
docker-compose ps db
cd app
java -version
./mvnw --version
./mvnw --batch-mode --no-transfer-progress clean verify
./mvnw --batch-mode --no-transfer-progress spring-boot:run
```

Both Java version checks should report Java 25. The wrapper downloads Maven; a separate Maven installation is unnecessary. Startup applies Flyway migrations and Hibernate validates the schema. A fresh database receives Vardheim, five regions, and fifteen locations automatically. Browse them at `/api/v2/continents`, `/api/v2/regions`, and `/api/v2/locations`. The [world reference](docs/WORLD-REFERENCE.md) describes the initial catalog. An unreachable or incorrectly configured database prevents startup; the running app does not fall back to in-memory storage.

From a second terminal, run `curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health` and expect `{"status":"UP"}`. If port 8080 is taken, set `SERVER_PORT` when launching and update the health and demo URLs.

For IntelliJ IDEA, import `app/pom.xml`, select JDK 25 for the project SDK and Maven importer/runner, and use the Maven Wrapper. Set the run configuration’s working directory to the project root or `app/`. You can leave **Environment variables** blank because Spring Boot loads `.env`. For VS Code, open this folder with Extension Pack for Java, select JDK 25, and import the Maven project under `app/`; Spring Boot Extension Pack is optional. See [setup troubleshooting](docs/TECHNOLOGY.md#setup-troubleshooting).

On Windows, use `.\mvnw.cmd` in PowerShell. For the integration test commands below, set the test datasource variables with `$env:NAME = 'value'` in place of the POSIX `set -a` block. Use a working Docker Engine with Compose; Colima is the macOS default.

## Verification and database lifecycle

From `app/`, `./mvnw --batch-mode --no-transfer-progress clean verify` runs fast tests with explicitly configured in-memory storage and needs no Docker. Use `./mvnw spotless:check` to check Java formatting and `./mvnw spotless:apply` to repair it; verification includes the check.

The PostgreSQL suite runs the HTTP contract, ordering, timestamp, claim and party-roster concurrency checks against a dedicated database. It deletes quest data and creates adventurer and party fixtures in that database; those fixtures remain. Use a database name ending in `_it`, a separate Compose project and port. From the project root, copy `.env.example` to `.env.postgres-it`, choose credentials, and set:

```dotenv
POSTGRES_DB=guild_board_it
POSTGRES_PORT=55432
SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:55432/guild_board_it
```

Then run:

```sh
set -a
. ./.env.postgres-it
set +a
docker-compose --env-file .env.postgres-it -p guild-board-it up -d --wait db
cd app
./mvnw --batch-mode --no-transfer-progress -Ppostgres-it clean verify
```

The integration profile fails if PostgreSQL is unavailable. GitHub Actions defines separate fast and PostgreSQL jobs; a local pass does not establish the destination CI result. For a nested copy, integrate the workflow into the destination repository's root `.github/workflows/` and adjust paths.

Stop Spring Boot with Ctrl-C. From the project root, `docker-compose down` removes the local database container and retains its named volume. Run `docker-compose up -d --wait db` and restart the app to read the same quests. `docker-compose logs db` helps diagnose startup failures. `docker-compose down --volumes` intentionally deletes that project's database; use it only when a reset is wanted. For integration containers, include `--env-file .env.postgres-it -p guild-board-it` in lifecycle commands too.

After integration testing, start the ordinary app in a fresh terminal or unset the three exported `SPRING_DATASOURCE_*` variables so Spring Boot uses the root `.env` again. On macOS, `colima stop` stops the VM and all its workloads. See the [technology guide](docs/TECHNOLOGY.md#colima-and-docker-compose-on-macos) for context switching and troubleshooting.
