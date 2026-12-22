---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCEconomy with build-logic 0.3.0 from one platform module, taking shared code from MCLibs, and making every balance change atomic; closes with release 3.0.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** in progress

## Goal

Less code to maintain with the same behaviour: the build comes from the convention plugin, one platform module is left, and code other MCEngine family plugins also carry comes from the MCLibs plugin. The ledger never loses or creates money, also when several servers share one database.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` | Gradle files, `platforms/` |
| 2 | Use MCLibs for shared code and remove dead code | `refactor/single-responsibility` | every module, `config.yml`, `plugin.yml` |
| 3 | Make balance changes atomic | `fix/ledger-safety` | `api`, `common`, startup in `bukkit` |
| 4 | Release 3.0.0 | `release/3.0.0` | version, changelog, human docs |

## Progress

### Task 1: build/convention-plugin

- `io.github.mcengine.build-logic` 0.3.0 comes from the Gradle Plugin Portal and supplies what `api`, `bukkit` and `platforms/engine` configured before; those build files are gone.
- `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` are gone. Only the engine jar was ever shipped. `FoliaPlatformScheduler` and `config.yml` moved to `platforms/engine`.
- `exportJar`, `ENGINE_PLUGIN_JAR_PATH` and the README of each module, which repeated `README.md` and `wiki/system.md`, are gone.
- `./gradlew build` passes, and the engine jar holds the same resources and classes as before apart from the removed entry points.

### Task 2: refactor/single-responsibility

- MCLibs supplies the agent contract, the `agents` settings, the scheduler, head textures, the shared `accounts` table and the central server client ([[0006-shared-code-from-mclibs]]). The copies in this repository and the reflective MCAgents binding are gone.
- `MCEconomyPlugin` in `bukkit` is the one entry point; `AbstractMCEconomyPlugin`, `AccountSource` and `AccountBinding` had one implementation each and are gone.
- Removed because nothing used it: the PostgreSQL archive tables, the column migrations, the list form of `currencies`, `parseCurrencyList`, `hasAccount`, `hasBalance`, `getManagedCurrencies`, `insertTransaction` and `getHttpClient`.
- `MCEconomyProvider` is registered with Bukkit's services manager. `getProvider()` stays.
- Tests of removed copies went with them. `PluginDescriptorTest` checks the engine's `plugin.yml`.
- `./gradlew build` passes.
