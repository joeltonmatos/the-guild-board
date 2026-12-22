# Current state and handoff

**Phase 1 outcome:** The quest board is implemented through M4, with quest availability and editing locally verified for GB-105, GB-106, GB-107 and GB-113. Open quests can have a claim deadline and advertised prize. A party can hold three active attempts, and posting fields can be edited while no attempt is active.

**Local verification (2026-12-15):** 23 fast tests, 28 PostgreSQL integration tests, and 45 Bruno scenario requests with 69 tests passed. Coverage includes upgrade and restart, expiration while waiting for a lock, the final capacity slot under contention, release, and edits competing with claims. See the [availability and editing evidence](development/M4-quest-availability-and-editing.md#verification-and-handoff).

**Pending checks:** Destination CI, independent clean-checkout onboarding and demo, IDE/JDK alignment, fresh assistant-host discovery and comprehensive dependency scanning.

**Delivery handoff:** The first quest-board delivery is complete through availability and editing. Run the availability workflow with the POD and record destination PR checks. Use the [business overview](OVERVIEW.md#how-the-quest-board-works) for the current quest flow.

**Onboarding follow-up:** Have the joining POD member follow the [contribution guide](../CONTRIBUTING.md) from a clean checkout, run both verification paths using a disposable integration database, demonstrate persistence after restart, and record any setup gaps in the storage plan. Capture destination CI and dependency-scan outcomes separately. Verify Java 25 in the terminal and in the IDE if one is used.

## Episode 2 handoff

**Status:** The POD reports guild registry and rosters in progress; this checkout does not yet contain their implementation evidence. Prepare and verify work against the actual branch and owning [registry and rosters plan](development/M5-guild-registry-and-party-rosters.md).

Independent work is available in [geography](GEOGRAPHY-DESIGN.md) (GB-211 onward) and [quest catalog enhancements](QUEST-ENHANCEMENTS-DESIGN.md) (GB-217 onward). The [roadmap](ROADMAP.md) records the milestones and status; the [backlog](BACKLOG.md) defines prerequisites. Select one ready story and coordinate any overlapping contracts or database migrations before starting. The [world reference](WORLD-REFERENCE.md) supplies the original curated data for the geography population story. Core qualified claims and outcomes retain their existing dependencies. No implementation or verification results for the new capabilities are recorded yet; Phase 1 evidence and pending checks above still apply.
