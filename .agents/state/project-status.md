---
name: Project Status
description: Current state of the mceconomy repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2027-01-01
---

# Project Status

> [!abstract] Snapshot
> MCEconomy is at `project-version=3.10.0`: a multi-currency economy plugin shipped as one universal jar for SpigotMC, PaperMC and Folia, plus the published `api`, `common` and `bukkit` libraries. Every wallet belongs to the player, balance changes are atomic on every backend, and shared code comes from the MCLibs plugin.

## Implemented Capabilities

- One API file, `MCEconomyProvider`, registered as a service: complete, see [[0008-one-api-file]].
- Public skills for other plugins in `skills/`: complete.
- Multi-currency wallets keyed by player UUID: complete, see [[storage-schema]] and [[0004-key-wallets-by-player]].
- Storage backends `sqlite`, `mysql`, `postgresql`, `mongodb`, `central`: complete, see [[storage-schema]].
- Atomic balance changes: complete on every backend, see [[storage-schema#^balance-changes]] and [[0010-atomic-central-balance-changes]].
- Shared `accounts` table created by MCLibs: complete, see [[storage-schema#^shared-accounts-rules]].
- Commands `/balance` (GUI) and `/pay` with permission nodes: complete, see [Add a Command](../skills/add-command/SKILL.md).
- MCAgents tools `economy_get_my_balances` and `economy_list_currencies` with permission nodes: complete, see [[mcagents-tools]].
- Universal server jar detecting Spigot, Paper or Folia at enable: complete, see [[gradle-build]].
- Publish and Release workflows gated on `release/{version}` merges: complete, see [[release-workflows]].
- `/mceconomy version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/mceconomy ask` and `/mceconomy chat`, and settings in the database of MCLibs: complete, see [[0011-settings-from-mclibs]]
- `/mceconomy log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-28 |

## Versions and Environment

- Project version `3.10.0`: `gradle.properties` (`project-version`).
- Convention plugin `io.github.mcengine.build-logic` `0.5.1`: `build.gradle`. It sets the Java 25 toolchain.
- Gradle toolchain resolver `org.gradle.toolchains.foojay-resolver-convention` `1.0.0`: `settings.gradle`.
- Server API, set by the convention plugin: `spigot-api` `26.4-R0.1-SNAPSHOT` for `bukkit`.
- Runtime libraries (HikariCP and the database drivers) come from MCLibs `0.15.0`; Gson `2.15.0` is `compileOnly` in `common/build.gradle`.
- MCLibs `mclibs-*` `0.15.0`, `compileOnly`: the module build files.
- JUnit Jupiter `6.1.3`, set by the convention plugin.

## Last Change

- [[2027-01-02-short-command|Short Command]]
- [[2026-12-28-event-and-audit-log|Event and Audit Log]]
