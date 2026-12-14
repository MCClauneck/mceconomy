---
name: Release Workflows
description: The two GitHub Actions workflows in mceconomy, Publish and Release, what triggers them, and what they produce.
tags:
  - agents/domain
  - area/ci
related:
  - "[Release a Version](../skills/release-a-version/SKILL.md)"
  - "[[gradle-build]]"
source-paths:
  - .github/workflows/publish.yml
  - .github/workflows/release.yml
updated: 2026-12-04
---

# Release Workflows

Both workflows call shared reusable workflows in `MCEngine/actions` (`@master`); this repository only defines triggers and permissions.

## Publish (`.github/workflows/publish.yml`)

- Triggers: a pull request into `master` is closed and merged from a branch starting with `release/`, or `workflow_dispatch`.
- Calls `MCEngine/actions/.github/workflows/publish.yml@master` with `secrets: inherit`, `contents: write`, `packages: write`.
- Per the workflow comments, the shared workflow reads `project-version` from `gradle.properties`, stops when tag `v{version}` exists, checks that `{version}` matches the merged branch, then builds, tests, publishes the libraries to GitHub Packages, and tags.
- Concurrency group `release`, never cancelled in progress.

## Release (`.github/workflows/release.yml`)

- Triggers: `workflow_run` of Publish completed on `release/**` or `master`, or `workflow_dispatch` with optional input `tag` (for example `v1.2.0`).
- Runs only when Publish succeeded or on manual dispatch.
- Calls `MCEngine/actions/.github/workflows/release.yml@master` with `contents: write`, `actions: write`, `packages: read`.
- Attaches `MCEconomy-{version}.jar` from `platforms/engine` to the GitHub release for `v{version}`, with `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` as the notes.

## Rules and Invariants

- An ordinary merge into `master` publishes nothing. Only a merged `release/{version}` branch does. ^release-gate

## Related

- [Release a Version](../skills/release-a-version/SKILL.md): the procedure that feeds these workflows.
