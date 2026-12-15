# Overview

## Problem and participants

RPG session facilitators need to know what is available and which party has taken a quest. The Guild Board gives them an open list and a detail view that shows who claimed a quest. The learning audience is Java Questline participants who can join or leave as their availability changes. The domain uses terms that are easy to explain during a first pairing session.

| Role | Goal |
| --- | --- |
| Session facilitator | Post a title and summary so a party can find a quest. |
| Adventuring party | Browse open quests and claim one under its party name. |
| POD participant | Pick up a story, build or test it locally, and leave a runnable demo and handoff. |

Facilitator and party are roles in the exercise. The API accepts a party name during a claim. A party name does not represent an authenticated identity.

## First release

The baseline is one loopback-only Spring Boot API with PostgreSQL storage. It has a project-local build, documented setup, deterministic tests and a quest board demo. A new database starts empty; quests survive restarts while its data volume is retained. The [domain guide](DOMAIN-DESIGN.md) defines the accepted behavior.

The baseline excludes account management, authentication, web UI, additional external integrations, runtime AI and public hosting.

## Validation

Ask a participant who did not build the starter to follow the project instructions from a clean checkout. They should be able to run the tests and reproduce the demo, including the losing claim, the claimed quest detail, removal from the open list, and persistence after restarting. Capture any setup gap in the active plan, fix the onboarding instructions and rerun the affected steps. Use [RESUME](RESUME.md) to record the next small contribution.
