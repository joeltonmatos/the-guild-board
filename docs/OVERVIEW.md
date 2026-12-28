# Overview

## Problem and participants

RPG session facilitators need to know what is available and which party has taken a quest. The Guild Board gives them an open list and a detail view that shows who claimed a quest. The learning audience is Java Questline participants who can join or leave as their availability changes. The domain uses terms that are easy to explain during a first pairing session.

| Role | Goal |
| --- | --- |
| Session facilitator | Post a title and summary so a party can find a quest. |
| Adventuring party | Browse open quests and claim one under its party name. |
| POD participant | Pick up a story, build or test it locally, and leave a runnable demo and handoff. |

Facilitator and party are roles in the exercise. The API accepts a party name during a claim. A party name does not represent an authenticated identity.

## How the quest board works

A facilitator posts a quest for parties to discover. The board shows quests with no active claim whose deadline has not passed. A party name is a display label, and matching uses the exact name after trimming.

```mermaid
flowchart LR
    Facilitator["Session facilitator"] -->|"Posts a quest and optional prize or deadline"| Board["Quest board"]
    Party["Adventuring party"] -->|"Browses by region or difficulty"| Board
    Board -->|"Shows available quests"| Party
    Party -->|"Claims an available quest"| Attempt["Active attempt"]
    Attempt -->|"Release ends the attempt"| Ended["Ended attempt"]
    Ended -->|"Can receive one outcome report"| Report["Outcome and account"]
    Ended -->|"Quest may be claimed again if still available"| Board
```

Each claim creates a distinct attempt. A quest can have one active attempt at a time, and a party can have up to three across the board. An ended attempt keeps its identity so a participant can report `SUCCESS`, `PARTIAL_SUCCESS`, or `FAILURE` even after another party claims the quest. A prize is a description on the quest.

A deadline controls whether a quest is available for a new claim. It does not end an active attempt. A facilitator can edit a quest while it has no active attempt, including extending or clearing an expired deadline.

```mermaid
flowchart TD
    Posted["Quest posted"] --> Open["OPEN: no active attempt"]
    Open -->|"Claim before deadline; party has capacity"| Claimed["CLAIMED: one active attempt"]
    Claimed -->|"Release"| Open
    Open -->|"Deadline reached"| Expired["OPEN: deadline reached"]
    Expired -->|"Edit: extend or clear deadline"| Open
    Claimed -.->|"Deadline can pass; attempt stays active"| Claimed
    Claimed -->|"Release after deadline"| Expired
```

`OPEN` and `CLAIMED` are the API statuses. The deadline-reached box explains availability; an unclaimed expired quest still has status `OPEN` in its detail. Recording a report does not change the quest’s current claim or make it unavailable. See the [quest rules and HTTP contract](DOMAIN-DESIGN.md) for field limits, errors and examples.

## First release

The first delivery is a loopback-only Spring Boot API with PostgreSQL storage. It has a project-local build, documented setup, deterministic tests and a quest board demo. A new database starts empty; quests survive restarts while its data volume is retained. The [domain guide](DOMAIN-DESIGN.md) defines the accepted behavior.

The baseline excludes account management, authentication, web UI, additional external integrations, runtime AI and public hosting.

The [roadmap](ROADMAP.md) tracks the quest board and guild workflow. The current v2 API reads the configured guild and class catalog, supports adventurer registration and lookup, and allows parties to be formed and managed. Guild quest posting, claims, attempt history, outcomes, and earnings remain planned. See the [guild quest design](EPISODE-2-DESIGN.md) for the target flow.

## Validation

Ask a participant who did not build the starter to follow the project instructions from a clean checkout. They should be able to run the tests and reproduce the demo, including the losing claim, the claimed quest detail, removal from the open list, and persistence after restarting. Capture any setup gap in the active plan, fix the onboarding instructions and rerun the affected steps. Use [RESUME](RESUME.md) to record the next small contribution.
