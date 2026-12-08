# Decisions

| Decision | Options and rationale | Consequence |
| --- | --- | --- |
| **D01 · Project owns its build and instructions** | Keep project guidance and the build in one transferable folder. The folder carries all project guidance and build configuration. | Copy the complete folder with hidden files. Root-only assistant or CI configuration must be integrated at the destination if it is needed. See [transfer](AI-PAIRING.md#transfer-and-discovery). |
| **D02 · One Spring Boot web process with memory storage** | A CLI would skip HTTP practice. A durable store would add operational prerequisites before the first REST exercise. Use a single Spring Boot process and memory storage so the first team can focus on the API and tests. | Use an atomic claim operation and expect all quests to reset on restart. |
| **D03 · Use the exercise's product name in the folder** | Preserve the name participants see on the POD and keep a single portable folder slug. An internal character codename would introduce another name with no contributor-facing purpose. | The folder is `the-guild-board`. Java Questline is the POD name. |
| **D04 · Hold the business implementation for the POD** | Define the baseline and give participants a working starter in M0. The POD implements the actual quest stories in M1. | Starter health and build checks have their own acceptance. The first release is complete only after the quest contract and newcomer demo pass. |
| **D05 · Version the quest HTTP contract** | Put the quest resource under `/api/v1` so callers can bind to a named contract. | Keep compatible additions within v1. Use a new version for breaking changes. |

See [technology](TECHNOLOGY.md) for tooling and [roadmap](ROADMAP.md) for milestone scope.
