# Current state and handoff

**Phase 1 outcome:** The quest board is implemented through M4, with quest availability and editing locally verified for GB-105, GB-106, GB-107 and GB-113. Open quests can have a claim deadline and advertised prize. A party can hold three active attempts, and posting fields can be edited while no attempt is active.

**Local verification (2026-12-15):** 23 fast tests, 28 PostgreSQL integration tests, and 45 Bruno scenario requests with 69 tests passed. Coverage includes upgrade and restart, expiration while waiting for a lock, the final capacity slot under contention, release, and edits competing with claims. See the [availability and editing evidence](development/M4-quest-availability-and-editing.md#verification-and-handoff).

**Pending checks:** Destination CI, independent clean-checkout onboarding and demo, IDE/JDK alignment, fresh assistant-host discovery and comprehensive dependency scanning.

**Delivery handoff:** The first quest-board delivery is complete through availability and editing. Run the availability workflow with the POD and record destination PR checks. Use the [business overview](OVERVIEW.md#how-the-quest-board-works) for the current quest flow.

**Onboarding follow-up:** Have the joining POD member follow the [contribution guide](../CONTRIBUTING.md) from a clean checkout, run both verification paths using a disposable integration database, demonstrate persistence after restart, and record any setup gaps in the storage plan. Capture destination CI and dependency-scan outcomes separately. Verify Java 25 in the terminal and in the IDE if one is used.

## Episode 2 handoff

**Status:** Planned. Start with [M5 guild registry and party rosters](development/M5-guild-registry-and-party-rosters.md), using the [Episode 2 design](EPISODE-2-DESIGN.md) and its [backlog stories](BACKLOG.md#episode-2--guild-quest-management). Refresh the plan against the working checkout, then take GB-201 as the first implementation slice. The next milestones own qualified quests, outcomes, and quest earnings. Existing Phase 1 evidence and pending checks above still apply.
