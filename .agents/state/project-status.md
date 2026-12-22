---
name: Project Status
description: Current state of the mceconomy repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-22
---

# Project Status

> [!abstract] Snapshot
> MCEconomy is at `project-version=2.1.0`: a multi-currency economy plugin shipped as one universal jar for SpigotMC, PaperMC and Folia, plus the published `api`, `common` and `bukkit` libraries. Every wallet belongs to the player, and the SQL backends share the canonical `accounts` table.

## Implemented Capabilities

- Multi-currency wallets keyed by player UUID: complete, see [[storage-schema]] and [[0004-key-wallets-by-player]].
- Storage backends `sqlite`, `mysql`, `postgresql`, `mongodb`, `central`: complete, see [[storage-schema]].
- Shared `accounts` table with SHA-256-pinned canonical DDL: complete, see [[0005-share-canonical-accounts-table]].
- Commands `/balance` (GUI) and `/pay` with permission nodes: complete, see [Add a Command](../skills/add-command/SKILL.md).
- MCAgents tools `economy_get_my_balances` and `economy_list_currencies` with permission nodes: complete, see [[mcagents-tools]].
- Universal engine jar detecting Spigot, Paper or Folia at enable: complete, see [[gradle-build]].
- Publish and Release workflows gated on `release/{version}` merges: complete, see [[release-workflows]].

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-22 |

## Versions and Environment

- Project version `2.1.0`: `gradle.properties` (`project-version`).
- Convention plugin `io.github.mcengine.build-logic` `0.3.0`: `build.gradle`. It sets the Java 25 toolchain.
- Gradle toolchain resolver `org.gradle.toolchains.foojay-resolver-convention` `1.0.0`: `settings.gradle`.
- Server APIs, set by the convention plugin: `spigot-api` `26.3-R0.1-SNAPSHOT` for `bukkit`, `folia-api` `26.3.build.5-alpha` for `platforms/engine`.
- Runtime libraries HikariCP `7.0.2`, `mongodb-driver-sync` `5.7.0`, `sqlite-jdbc` `3.53.0.0`: `libraries` in `plugin.yml`; Gson `2.14.0` is `compileOnly` in `common/build.gradle`.
- JUnit Jupiter `6.1.2`, set by the convention plugin.

## Last Change

- [[2026-12-22-optimize-plugin|2026-12-22 Optimize Plugin]]
