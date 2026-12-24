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
updated: 2026-12-24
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
| `api/` | Pure-Java contracts: `database/IEconomyDatabase` and `models/` (`Account`, `BalanceChange`, `Currency`, `CurrencyDefinition`, `LogScope`, `TransactionReference`, `Wallet`). |
| `common/` | `MCEconomyProvider` (the one API file), `balance/BalanceLedger`, `currency/` (`CurrencyRegistry`, `DefaultCurrencies`), `database/` (SQLite, MySQL, PostgreSQL, MongoDB, and `sql/` with `AbstractSqlEconomyDatabase`), `central/MCEconomyAPI`. |
| `tools/` | Pure-Java MCAgents AI tools: `EconomyToolPort`, `EconomyTools`, `PlayerGuard`, `ListCurrenciesTool`, `GetMyBalancesTool`. |
| `bukkit/` | `MCEconomyLifecycle`, which the plugin class starts on every server. Subpackages: `commands/` (`BalanceCommand`, `PayCommand`, `PayTabCompleter`, `CommandPermissions`, `CommandRegistrar`), `gui/` (`BalanceGui` and its holder, listener, entry), `event/` (`EconomyTransactionEvent`, `EconomyWalletUpdateEvent`), `config/CurrencyConfig`, `database/EconomyDatabaseFactory`, `listener/PlayerAccountListener`, `agents/BukkitEconomyToolPort`. |
| `platforms/engine/` | The universal jar: `plugin.yml`, `config.yml` and `PluginDescriptorTest`. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `skills/` | Public skills for other plugins, one folder per job. |
| `wiki/` | Human documentation; see [[#Human Documentation]]. |

## Entry Points

`io.github.mcclauneck.mceconomy.bukkit.MCEconomyPlugin` on SpigotMC, PaperMC and Folia. It only
starts and stops `MCEconomyLifecycle`, which wires everything. The
MCLibs scheduler reaches the right thread on each.

## Tests

JUnit Jupiter suites live in `src/test/java` of `common`, `tools`, `bukkit` and `platforms/engine`. How to run them: [Build and Test](../skills/build-and-test/SKILL.md).

## Human Documentation

| Path | Content |
|------|---------|
| `README.md` | Modules, building, publishing, commands, permissions, configuration. |
| `wiki/api.md` | Developer API guide for plugins integrating with MCEconomy. |
| `wiki/system.md` | System architecture, platform abstraction, player accounts, storage, GUI. |
| `wiki/currencies.md` | Default currencies, base coins and credit, reserved codes. |
| `wiki/requirements.md` | Functional and non-functional requirements. |
| `wiki/agent-tools.md` | The MCAgents AI tools, results and permission nodes. |
| `wiki/environment.md` | Build and publish environment variables, infrastructure examples. |
| `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` | Release changelogs, 1.2.0 through 3.0.0. |

Runtime hosts and soft dependencies: [[runtime-integrations]].
