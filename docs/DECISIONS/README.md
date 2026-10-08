# Architecture Decision Records

Use this folder to record decisions that meaningfully affect 7xTune's architecture, dependencies, identifiers, build process, data storage, or integrations.

Create one Markdown file per decision using a sortable name, for example `0001-package-namespace-migration.md`.

Copy this template:

```markdown
# ADR NNNN: Short decision title

- Status: Proposed | Accepted | Superseded
- Date: YYYY-MM-DD

## Context

What problem or constraint prompted this decision?

## Options considered

1. Option A — benefits and costs.
2. Option B — benefits and costs.

## Decision

What are we choosing, and why?

## Consequences

What becomes easier or harder? Note migration, compatibility, security, testing, and maintenance implications.

## Verification and rollback

How will we verify the result? How can we revert safely if it fails?
```

Record the reasoning, not every tiny implementation detail. Update or supersede an ADR when the decision changes.
