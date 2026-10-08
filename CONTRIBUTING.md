# Contributing to 7xTune

7xTune is maintained as a private project. These guidelines help keep changes understandable, reviewable, and safe to merge.

## Before making a change

1. Start from an up-to-date `main`.
2. Read `docs/ARCHITECTURE.md` and the relevant feature code.
3. Check existing issues, pull requests, and tests to avoid duplicating work.
4. Agree on a small plan and define how the result will be verified.

## Branches and commits

Use a short, descriptive branch name, for example:

- `feature/pulse-discovery`
- `fix/mini-player-state`
- `refactor/library-state`
- `docs/building-guide`

Prefer focused commits with imperative messages, such as `fix: keep mini-player progress in sync` or `docs: clarify local build steps`.

Avoid mixing unrelated UI redesigns, dependency upgrades, package renames, and playback changes in one pull request.

## Kotlin and Compose

- Follow the formatting and conventions already used in the surrounding code.
- Prefer clear names and small functions over clever, tightly coupled abstractions.
- Keep composables focused on rendering and user interaction.
- Avoid unnecessary recomposition and expensive work during composition; measure performance before introducing complexity.
- Represent loading, success, empty, and error states deliberately where relevant.
- Keep coroutine scopes and lifecycle handling explicit.
- Do not introduce a new dependency without explaining the benefit and maintenance cost.

## Tests and verification

Before requesting review:

- [ ] Run tests relevant to the changed code.
- [ ] Compile/build the affected variant when possible.
- [ ] Manually verify UI or playback behaviour when automated tests cannot cover it.
- [ ] Inspect the full diff for accidental generated files, secrets, unrelated formatting, and obsolete imports.
- [ ] Update documentation when commands, architecture, or user-visible behaviour changes.

In the pull request, state what was changed, why, what checks were run, and what remains unverified. Never report a check as passed unless it actually passed.

## Pull requests

Keep PRs small enough to review. Include screenshots or a short recording for substantial UI changes when practical. Call out database, package, manifest, deep-link, signing, and integration changes explicitly.

Do not merge changes that break the build or have unresolved high-risk regressions. If a check cannot be run, state the limitation and agree on a verification plan.

## Security and project data

- Never commit API keys, OAuth secrets, signing keystores, passwords, personal data, or production credentials.
- Use local configuration or repository/environment secrets.
- Treat logs and build artifacts as potentially sensitive.
- Do not weaken permission, network-security, or account-protection behaviour just to make a test pass.

## Open-source compliance

Maintain applicable copyright, licence, and third-party notices for inherited code and dependencies. Do not remove required notices or misrepresent the origin or licensing of code. Review licence terms before copying, distributing, or relicensing code.
