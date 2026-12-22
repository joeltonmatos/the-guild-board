# AI pairing and daily work

Use [AGENTS.md](../AGENTS.md) as the shared project workflow for people and assistants. Pairing is part of contributing Java code. Participants own the decisions and should be able to explain the core change and its tests.

## A working session

1. Read [RESUME](RESUME.md) and select one ready [story](BACKLOG.md) using its dependencies, not the numerical milestone order. Agree on ownership with the POD when another contributor is active. Inspect the branch and the implementation before relying on a handoff note. Reproduce the example that the story changes.
2. Agree on one small, demonstrable slice. Ask the AI pair for a test case, design review, or debugging hypothesis as needed. Link the story and example so the assistant can work from the local contract.
3. Use a failing behavior test where it clarifies a rule. Implement the smallest complete change, then review the diff for error behavior, scope and domain boundaries. Keep framework DTOs and validation at the HTTP edge. Keep each capability’s rules and adapters in its own packages as needed, use plain Java for domain rules, and use constructor injection for wiring. Place genuinely shared responsibilities only in an explicitly owned shared location.
4. From `app/`, run `./mvnw --batch-mode --no-transfer-progress clean verify`. Record any blocked or skipped checks. Update setup instructions when a setup, startup or verification change affects the next contributor.
5. Leave a short handoff with the story ID, what works, commands and outcomes, the remaining gate, and the next concrete step. Someone joining mid-project should be able to reproduce the current state in a single session.

Use only fictional examples and omit private workplace data, secrets and real participant details from prompts, tests and docs. Use neutral package names, Maven coordinates and examples. Keep upstream account names, repository references and machine-specific paths out of copied files. Ask before changing agreed business behavior or copy targets. Routine local design and testing decisions can proceed within scope.

## Development plans

Write one owning plan under `docs/development/` at milestone kickoff. Concurrent capabilities may have separate active plans. Coordinate shared interfaces and migration numbering before integration; inspect the current target branch rather than assuming pending work is merged. Use the [starter plan](development/M0-local-starter.md) as the local example. Record:

- Current commit and inspected files, prerequisites, scope and exclusions.
- Selected backlog IDs, retained or revised design choices, ordered implementation tasks, and concrete contract or configuration examples.
- Success and failure cases with a test or repeatable demo for each.
- Exact verification commands, separate local and remote outcomes, and any open host-discovery gate.
- Evidence and next objective. Link a replacement when a plan is superseded.

## Transfer and discovery

| Entry point | Project-owned file | What to verify |
| --- | --- | --- |
| Codex or a manual pairing session | [AGENTS.md](../AGENTS.md) | Start with this directory as the project root or explicitly attach this file to the session. Ask which local milestone and verification command it found. |
| Claude Code | [CLAUDE.md](../CLAUDE.md) imports AGENTS.md | Confirm the session loads the instructions and resolves the project reading order. |
| GitHub Copilot | [Copilot instructions](../.github/copilot-instructions.md) | As a repository-root copy, verify the host picks up this file. Inside a larger repository, connect it through the destination's root or scoped instruction setup and verify the target paths. |
| Other hosts | [AGENTS.md](../AGENTS.md) and this guide | Open or attach the files directly if the host uses a different convention. |

For a transfer, copy the whole directory including hidden files. Keep documentation, Maven configuration, tests, example inputs and any future project-specific scripts at relative paths within it. Use this guide directly from the copied folder. The local instructions supply the workflow directly.

### Discovery scenarios

From a clean copy, run each prompt in a fresh session in each available host. Ask for the instructions loaded, the active milestone, and the verification command and working directory.

| Read-only prompt | Expected guides |
| --- | --- |
| Which local guides would you read before fixing a Maven formatter configuration issue? | [Technology guide](TECHNOLOGY.md) |
| Which local guides would you read before changing the claim endpoint's error response? | [Java guidelines](JAVA-GUIDELINES.md), [HTTP API guidelines](API-GUIDELINES.md), and [quest contract](DOMAIN-DESIGN.md) |

Check the returned paths against the [reading rules](../AGENTS.md#before-editing) and record the result for each scenario.

When the destination already has its own instructions, merge only the small host entry point with the destination's guidance. Keep product rules in the local docs and verify actual discovery with a short real session for each available assistant. Static link checking and host discovery are separate checks. Likewise, run the wrapper from the copied folder and record the destination CI result separately.