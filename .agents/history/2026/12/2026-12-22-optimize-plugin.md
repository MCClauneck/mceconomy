---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCEconomy with build-logic 0.3.0 from one platform module, taking shared code from MCLibs, and making every balance change atomic; closes with release 3.0.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** done, merged through release 3.0.0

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

### Task 3: fix/ledger-safety

- `IEconomyDatabase.changeBalances` replaces `setWalletBalance`: conditional updates, log rows and receipt in one transaction on SQLite, MySQL, PostgreSQL and MongoDB ([[storage-schema#^balance-changes]], [[0007-conditional-balance-changes]]). Before, a balance was read, computed and written back in separate steps, so concurrent changes lost money, and a transfer that failed half way kept the debit.
- `central` runs changes one at a time per game server and restores balances after a failure. The remaining gap is in [[known-issues]].
- SQLite timestamps are read as UTC and foreign keys are on for every connection of the pool.
- `plugin.yml` lists the MySQL and PostgreSQL drivers; the servers do not bundle the PostgreSQL one.
- A storage failure at startup is logged, closes the connection and disables the plugin.
- `BalanceLedgerTest` covers concurrent debits, credits and opposite transfers from two pools, insufficient funds and the rollback of a failed credit on SQLite. `MCEconomyAPITest` covers the central backend against a local HTTP server. The same scenario passed by hand on PostgreSQL 16. MySQL and MongoDB were not run.
- `./gradlew build` passes.

### Task 4: release/3.0.0

- `project-version=3.0.0` and `wiki/logs/3/0/0/CHANGELOG.md`.
- Nothing was run on a live server.
