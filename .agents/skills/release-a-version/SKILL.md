---
name: release-a-version
description: Prepares a release/{version} branch that bumps project-version and adds the changelog, so the Publish and Release workflows ship it on merge. Use when cutting a new MCEconomy version.
metadata:
  tags: agents/skill area/release
  related: "release-workflows build-and-test"
  updated: "2026-12-22"
---

# Release a Version

Outcome: a merged `release/{version}` pull request that publishes the libraries, tags `v{version}`, and attaches the universal jar to a GitHub release.

## When to Use

- The work for a version is merged on `master` and the version number is approved.

## Steps

1. Branch `release/{version}` from `master`, with `{version}` the full `Major.Minor.Patch` without `v`.
2. Set `project-version={version}` in `gradle.properties`.
3. Write `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`, shaped like `wiki/logs/3/0/0/CHANGELOG.md`.
4. Run the build from [Build and Test](../build-and-test/SKILL.md).
5. Commit as `chore(release): release {version}`, push, and open the pull request into `master`.
6. After merge, Publish and Release run on their own ([[release-workflows]]).

## Verification

- The Publish run for the merge succeeds and tag `v{version}` exists.
- The Release run attaches `MCEconomy-{version}.jar` to the `v{version}` release.

## Troubleshooting

> [!failure] Nothing published after merge
> Publish only runs for a merged branch whose name starts with `release/` ([[release-workflows#^release-gate]]). Retry with `workflow_dispatch` on `master`.

## Related

- [[release-workflows|Release Workflows]]
