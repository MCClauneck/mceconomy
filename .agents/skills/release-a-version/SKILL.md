---
name: release-a-version
description: Prepares a release/{version} branch that bumps project-version and adds the changelog, so the Publish and Release workflows ship it on merge. Use when cutting a new MCEconomy version.
metadata:
  tags: agents/skill area/release
  related: "release-workflows build-and-test"
  updated: "2026-12-24"
---

# Release a Version

Outcome: a merged `release/{version}` pull request that publishes the libraries, tags `v{version}`, and attaches the universal jar to a GitHub release.

## When to Use

- The work for a version is merged on `master` and the version number is approved.

## Steps

1. Branch `release/{version}` from `master`, with `{version}` the full `Major.Minor.Patch` without `v`.
2. Set `project-version={version}` in `gradle.properties`.
3. Write `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`, with a `# Changelog — {version}` title, a `**Released:**` date, one summary sentence and `## Added` / `## Changed` / `## Fixed` / `## Removed` sections as needed.
4. Run `./gradlew build`; it needs `GITHUB_ACTOR` and `GITHUB_TOKEN` with `read:packages`. Set the new version in `wiki/api.md` and in the Gradle block of every `skills/*/SKILL.md`.
5. Commit as `chore(release): release {version}`, push, and open the pull request into `master`.
6. After the merge, Publish runs (only for a merged `release/` branch): it checks the version against the branch, publishes `api`, `common` and `bukkit` to GitHub Packages and tags `v{version}`. Release then creates the GitHub release with the changelog as notes. Both can be started by hand with `workflow_dispatch`.

## Verification

- The Publish run for the merge succeeds and tag `v{version}` exists.
- The Release run attaches `MCEconomy-{version}.jar` to the `v{version}` release.

## Troubleshooting

> [!failure] Nothing published after merge
> Publish only runs for a merged branch whose name starts with `release/`. Retry with `workflow_dispatch` on `master`.

## Related

- [[release-workflows|Release Workflows]]
