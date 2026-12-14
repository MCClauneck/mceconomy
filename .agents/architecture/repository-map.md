---
name: Repository Map
description: Detailed layout of the mceconomy repository, covering identity, module contents, entry points, and where the human documentation lives.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[module-boundaries]]"
  - "[[gradle-build]]"
source-paths:
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
  - wiki/
updated: 2026-12-04
---

# Repository Map

Where each part of the code lives. Facts a human contributor also needs live in `wiki/` and are referenced by path, not restated.

## Identity

| Key | Value |
|-----|-------|
| Repository | `MCClauneck/mceconomy` |
| Plugin | MCEconomy |
| Group | `io.github.mcclauneck` (published artifactIds in [[gradle-build]]) |
| Version carrier | `project-version` in `gradle.properties`. It decides the `wiki/logs/{Major}/{Minor}/{Patch}/` directory a release is logged under. |
| Default branch | `master` |

## Layout

| Path | What it is |
|---|---|
| `api/` | Pure-Java contracts: `database/IEconomyDatabase`, `host/AccountSource`, and `models/` (`Account`, `AccountTypes`, `Currency`, `CurrencyDefinition`, `LogScope`, `Wallet`). |
| `common/` | `MCEconomyProvider` (the central facade), `balance/BalanceLedger`, `currency/` (`CurrencyRegistry`, `CurrencyListParser`, `DefaultCurrencies`), `database/` (SQLite, MySQL, PostgreSQL, MongoDB, and `sql/` with `AbstractSqlEconomyDatabase` and `SharedAccounts`), `central/MCEconomyAPI`, `http/MCEconomyHttpClient`. Schema files in `src/main/resources/schema/accounts/`. |
| `tools/` | Pure-Java MCAgents AI tools: `PluginTool`, `ToolCaller`, `MCAgentsToolAdapter`, `EconomyToolPort`, `EconomyTools`, `PlayerGuard`, `ListCurrenciesTool`, `GetMyBalancesTool`. |
| `bukkit/` | `AbstractMCEconomyPlugin`. Subpackages: `commands/` (`BalanceCommand`, `PayCommand`, `PayTabCompleter`, `CommandPermissions`, `CommandRegistrar`), `gui/` (`BalanceGui` and its holder, listener, entry), `event/` (`EconomyTransactionEvent`, `EconomyWalletUpdateEvent`), `config/` (`CurrencyConfig`, `AgentsSettings`, `MCAgentsGlobal`), `database/EconomyDatabaseFactory`, `host/AccountBinding`, `listener/PlayerAccountListener`, `scheduler/`, `bridge/mcagents/` (`MCAgentsToolRegistrar`, `BukkitEconomyToolPort`), `util/SkullTextures`. |
| `platforms/spigotmc/`, `platforms/papermc/`, `platforms/foliamc/` | Thin `MCEconomyPlugin` entry points plus `plugin.yml` and `config.yml`. `foliamc` adds `FoliaPlatformScheduler`. |
| `platforms/engine/` | The universal shaded jar, entry point `MCEconomyEnginePlugin`. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `wiki/` | Human documentation; see [[#Human Documentation]]. |

## Entry Points

Each platform entry point extends `AbstractMCEconomyPlugin` and supplies its
`PlatformScheduler` through `createScheduler()`. The engine detects the server
with `Class.forName` and installs the matching scheduler.

## Tests

JUnit Jupiter suites live in `common/src/test/java`, `tools/src/test/java` and `bukkit/src/test/java`. How to run them: [Build and Test](../skills/build-and-test/SKILL.md).

## Human Documentation

| Path | Content |
|------|---------|
| `README.md` | Modules, building, publishing, commands, permissions, configuration. |
| `api/README.md`, `common/README.md`, `bukkit/README.md`, `platforms/*/README.md` | Per-module notes. |
| `wiki/api.md` | Developer API guide for plugins integrating with MCEconomy. |
| `wiki/system.md` | System architecture, platform abstraction, player accounts, storage, GUI. |
| `wiki/currencies.md` | Default currencies, base coins and credit, reserved codes. |
| `wiki/requirements.md` | Functional and non-functional requirements. |
| `wiki/agent-tools.md` | The MCAgents AI tools, results and permission nodes. |
| `wiki/environment.md` | Build and publish environment variables, infrastructure examples. |
| `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` | Release changelogs, 1.2.0 through 2.1.0. |

Runtime hosts and soft dependencies: [[runtime-integrations]].
