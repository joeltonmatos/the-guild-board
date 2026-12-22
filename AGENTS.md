# The Guild Board development workflow

1. Read [README](README.md) and [RESUME](docs/RESUME.md). Select a ready [backlog](docs/BACKLOG.md) story using its dependencies and the [roadmap](docs/ROADMAP.md) status; identify its owning plan. Independent milestone work can proceed concurrently.
2. Inspect the files, build configuration, and tests relevant to the task. Read the guides under [Before editing](#before-editing) and use the [AI pairing guide](docs/AI-PAIRING.md) for implementation and review.
3. Before implementing a milestone, create or refresh one local [development plan](docs/AI-PAIRING.md#development-plans). Keep work within the chosen story and preserve accepted rules and contracts. Add dependencies only when the selected work needs them.
4. Organize business code and tests by owning capability. Give new capabilities their own domain, application and adapter packages as needed; place genuinely shared responsibilities in an explicit shared location. Keep domain rules independent of Spring and HTTP validation and error mapping at the HTTP boundary. Follow the [architecture](docs/ARCHITECTURE.md#package-layout) for dependencies between capabilities. Keep the build, fixtures and instructions usable from this project directory alone.
5. Run applicable checks, review against the story's acceptance cases, and update the plan, affected instructions and RESUME with observed results, pending checks and the next step. Report local checks and host CI separately.

## Before editing

Use your story's owning milestone plan and read the guides for every row that applies to the task.

| Task | Read first |
| --- | --- |
| Change Maven, Java versions, or formatting | [Technology guide](docs/TECHNOLOGY.md) |
| Change Java code or tests | [Java guidelines](docs/JAVA-GUIDELINES.md) |
| Change a quest endpoint, request, response, or error | [Java guidelines](docs/JAVA-GUIDELINES.md), [HTTP API guidelines](docs/API-GUIDELINES.md), and [quest contract](docs/DOMAIN-DESIGN.md), and [API collection policy](docs/API-COLLECTIONS.md) |
| Change package boundaries, dependencies between modules, or storage | [Modular monolith architecture](docs/ARCHITECTURE.md) and [Java guidelines](docs/JAVA-GUIDELINES.md) |
| Change a quest rule | [Quest contract](docs/DOMAIN-DESIGN.md) and [Java guidelines](docs/JAVA-GUIDELINES.md) |
| Change guild, adventurer, registered-party, or guild quest behavior | [Guild quest design](docs/EPISODE-2-DESIGN.md), [architecture](docs/ARCHITECTURE.md), and [Java guidelines](docs/JAVA-GUIDELINES.md) |
| Change geography, world seed data, or location relationships | [Geography design](docs/GEOGRAPHY-DESIGN.md), [world reference](docs/WORLD-REFERENCE.md), [architecture](docs/ARCHITECTURE.md), and applicable Java/API guidelines |
| Change quest templates, guild quest editing, or cancellation | [Quest enhancement design](docs/QUEST-ENHANCEMENTS-DESIGN.md), [guild quest design](docs/EPISODE-2-DESIGN.md), and applicable Java/API guidelines |
| Create, review, or update a Bruno collection | [Bruno skill](.github/skills/bruno-collections/SKILL.md) and [API collection policy](docs/API-COLLECTIONS.md) |
| Prepare a commit message, stage changes, or create a commit | [Conventional Commit skill](.github/skills/conventional-commit/SKILL.md) |

## Shared skills

Keep reusable agent skills in `.github/skills/<skill-name>/SKILL.md` as a single shared source for Copilot, Codex, and Claude. Read and apply a skill when its description matches the task; load supporting resources only as needed.

## Documentation and code language

Write documentation and code in terms of capabilities, behavior, and responsibilities. Keep planning labels such as `M0`, `M1`, phase numbers, and backlog IDs in planning and tracking material (roadmap, backlog, development plans, and handoff) when traceability is useful.

Do not carry those labels into README prose, general technical guides, production code, test names, packages, comments, configuration keys, or runtime messages. Use descriptive names such as “local starter”, “quest API”, or “health check”. Describe the current behavior directly; put verification history and pending acceptance checks in the owning plan or handoff. Links to plans may retain their existing file paths, but use descriptive link text. Before finishing, review changed prose and code for unnecessary planning terminology.
