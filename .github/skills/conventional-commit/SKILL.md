---
name: conventional-commit
description: "Use when generating a commit message, summarizing changes for a commit, staging changes, or creating a Git commit. Follow the Conventional Commits format."
---


### Instructions

Generate commit messages following the Conventional Commits specification. For a message-only request, inspect the changes and return the message. Stage files and create a commit when the user requests those actions; adding or editing this skill does not itself request a commit.

### Workflow

1. Run `git status` to review changed files.
2. Run `git diff` and `git diff --cached` to inspect unstaged and staged changes. Read relevant untracked files when including them.
3. For a commit request, stage the intended changes with `git add <file>`. Preserve unrelated work and review the resulting staged diff.
4. Construct and validate the message using the structure below.
5. For a commit request, run `git commit -m "type(scope): description"` with the constructed message. For a multiline body or footer, use a message file with `git commit -F <file>`.

### Commit Message Structure

```text
type(scope): description

[optional body]

[optional footer]
```

- **type**: `feat` | `fix` | `docs` | `style` | `refactor` | `perf` | `test` | `build` | `ci` | `chore` | `revert`
- **scope**: optional module or area affected, such as `starter`, `quest`, or `build`
- **description**: required, imperative mood, lowercase, no trailing period
- **body**: optional explanation of what changed and why
- **footer**: optional `BREAKING CHANGE: <detail>` or issue reference such as `Closes #123`

### Examples

```text
feat(quest): add quest posting endpoint
fix(quest): preserve the first party claim
build(starter): configure Maven Wrapper and formatting
ci: add Java 25 verification workflow
docs: record starter verification results
refactor(quest): simplify claim handling
```

Breaking change example:

```text
feat(quest)!: rename the quest description field

BREAKING CHANGE: clients must send summary instead of description
```

### Validation Rules

- Type must be one of the allowed values.
- Description must be required, imperative (`add`, not `added`), lowercase, and without a trailing period.
- Scope is optional but useful when it clarifies the affected area.
- Breaking changes must use `!` immediately before the colon (after the scope, if present), or a `BREAKING CHANGE:` footer, or both.
