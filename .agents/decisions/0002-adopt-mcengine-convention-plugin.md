---
name: 0002 Adopt the MCEngine Convention Plugin
description: The root build applies io.github.mcengine.build-logic instead of copying shared build logic.
tags:
  - agents/decision
date: 2026-11-08
status: accepted
related:
  - "[[gradle-build]]"
  - "[[2026-11-08-gradle-plugin-adoption]]"
---

# 0002 Adopt the MCEngine Convention Plugin

## Context

The root `build.gradle` copied group, version, repository, toolchain, Shadow and publishing logic shared with other plugins.

## Decision

Apply `id 'io.github.mcengine.build-logic' version '0.1.0'`, resolved in `settings.gradle` from GitHub Packages, and keep only an `mcengineBuild { }` block for what differs. Released as 1.7.0.

## Consequences

- Modules name no Shadow version; the plugin supplies it.
- Published artifactIds became `mceconomy-api`, `mceconomy-common`, `mceconomy-bukkit`.
- Resolving the build needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.

## Evidence

- Commit `build: apply the shared MCEngine convention plugin` (2026-11-08), `build.gradle`, `settings.gradle`.
- [[2026-11-08-gradle-plugin-adoption]]
