# Contributing to The Guild Board

Welcome to Java Questline. Start by running the quest board, then take one small contribution with a pairing partner. No tabletop RPG experience is needed. Tests, documentation improvements and setup fixes are useful contributions too.

## Your first session

1. Get repository access and its clone URL from the POD. Clone the repository with Git and open the project root containing this file. If the project lives inside a larger repository, navigate to this directory before following the commands.
2. Read the [overview](docs/OVERVIEW.md) for the exercise and [current handoff](docs/RESUME.md) for what works and what is next.
3. Install JDK 25 using your preferred distribution or version manager. Follow [local development](README.md#local-development) to check Java and the Maven Wrapper, run `clean verify`, and start the app. A separate Maven installation is unnecessary. Start PostgreSQL through Compose for the app and demo. The fast verification suite can run without Docker.
4. If you use an IDE, import `app/pom.xml` and select JDK 25 for both the project and Maven. Run a test from the IDE and compare with the wrapper result. See the [technology guide](docs/TECHNOLOGY.md#setup-troubleshooting) for common setup issues.
5. Check health and follow the [quest API demo](docs/development/M1-quest-board-api.md#acceptance-demo): post, browse, read, claim, and observe a second claim conflict. Bruno is optional; the [collection guide](bruno/guild-board/coverage.md) explains its workflow. Restart the app and confirm the posted quest and its claim remain.
6. Share any unclear step with your pairing partner. Record the command, expected result and observed result, omitting credentials and personal machine details. Fix documentation gaps in a small PR.

For the first independent walkthrough, record the build, IDE and demo outcomes in the [PostgreSQL storage plan](docs/development/M2-postgresql-quest-storage.md#evidence-and-handoff) and update the [handoff](docs/RESUME.md). Keep unperformed checks pending and distinguish local results from CI.

## Choose and plan a contribution

Read the [project instructions](AGENTS.md), then use the [handoff](docs/RESUME.md), [roadmap](docs/ROADMAP.md) and [backlog](docs/BACKLOG.md) together. The backlog includes future ideas as well as selected work; an idea is not automatically ready to implement.

Agree with the POD on one available story or small slice and tell your pairing partner what you are taking so work does not overlap. Check its dependencies and acceptance examples. A milestone number is not a start gate: choose an independent story from any milestone when its prerequisites are satisfied. Coordinate shared application interfaces and Flyway migration numbering before merging concurrent changes; recheck the latest shared branch and never modify applied migrations. If the team uses a hosted issue or board, link it in the PR; the local backlog remains useful when no hosted issue exists.

Before coding, describe:

- The behavior or setup problem and the example that demonstrates it.
- The smallest useful change and what is outside its scope.
- The affected code or guides and how you will verify success and failure.

Use the existing owning plan under `docs/development/` when it covers the work. Create or refresh a plan at milestone kickoff following the [development plan guidance](docs/AI-PAIRING.md#development-plans). A small correction can explain its scope and checks in the PR without adding a new milestone document.

For example, a first contribution could fix a setup instruction that failed during your walkthrough: reproduce the failure, correct the instruction, repeat the affected steps, and describe the result in a documentation PR. For Java work, take one demonstrable implementation or test slice from the active plan with a pairing partner.

## Work on a branch

Start from the team's current shared base branch with a clean working tree. Inspect `git status` before switching branches and preserve any existing work. Confirm the base branch with your partner; do not assume every checkout uses the same branch name.

Create a short descriptive branch, for example:

```sh
git switch -c docs/clarify-local-setup
```

Keep the diff focused on the agreed slice. Read the task-specific guides listed in [project instructions](AGENTS.md#before-editing). Use the [AI pairing guide](docs/AI-PAIRING.md) when working with an assistant; you should be able to explain the change and its checks yourself.

For application changes, run from `app/`:

```sh
./mvnw --batch-mode --no-transfer-progress clean verify
```

This includes Java formatting checks. Use `./mvnw spotless:apply` to fix formatting, review the diff, then verify again. On Windows use `mvnw.cmd` as described in the README. For documentation-only changes, review links, paths and instructions; repeat setup commands when their behavior is affected. Record checks you could not run.

## Open and review a pull request

Review `git diff` and `git status`, then stage only the intended files. Follow the [Conventional Commit guidance](.github/skills/conventional-commit/SKILL.md) when preparing the commit. Push your branch to the team's repository or your fork, depending on your access, and open a PR against the agreed base branch. A draft PR is useful when the slice still needs discussion.

Use a descriptive title and include:

- The problem, resulting behavior, and related backlog story or issue.
- The scope and any design choice the reviewer needs to understand.
- Verification commands and observed results, including any blocked checks.
- A short demo or reproduction when it helps assess the change.

Ask your pairing partner or an available POD member to review. Check the destination's CI result and resolve review feedback; report CI separately from local verification. Follow the repository's configured merge rules and coordinate the merge with the POD.

When a contribution changes the current state or next step, update the owning plan and [handoff](docs/RESUME.md). Update the README and technical guides when setup or behavior changes, so the next member can reproduce your result.
