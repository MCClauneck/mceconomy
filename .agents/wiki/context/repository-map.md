---
name: Repository Map
description: Orientation for agents in mceconomy, covering identity, layout, build commands, entry points, and environment variables
---

# Repository Map

Facts a human contributor also needs live in `wiki/` and are linked, not
restated.

## Identity

| | |
|---|---|
| Repository | `MCClauneck/mceconomy` |
| Plugin | MCEconomy |
| Group | `io.github.mcclauneck` (published coordinates `io.github.mcclauneck:{api,common,bukkit}`) |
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
| `wiki/` | Human documentation, routed from [`../../index/project-wiki-index.md`](../../index/project-wiki-index.md). |

## Build and test

```bash
./gradlew build                          # build every module and run the tests
./gradlew :platforms:engine:shadowJar    # produce only the shaded universal jar
./gradlew :platforms:engine:exportJar    # copy the jar to the root build/ dir
./gradlew :api:publish :common:publish :bukkit:publish   # publish the libraries
```

JUnit suites live in `common`, `tools` and `bukkit`.

## Environment variables

| Variable | Used for |
|---|---|
| `GITHUB_ACTOR`, `GITHUB_TOKEN` | Resolving the MCEngine convention plugin and publishing to GitHub Packages. |
| `ENGINE_PLUGIN_JAR_PATH` | Optional. `exportJar` also copies the jar into that directory. |

Details: [`../../../wiki/environment.md`](../../../wiki/environment.md).

## Entry points

Each platform entry point extends `AbstractMCEconomyPlugin` and supplies its
`PlatformScheduler` through `createScheduler()`. The engine detects the server
with `Class.forName` and installs the matching scheduler.

## Runtime hosts

`plugin.yml` has no `depend`. It lists `softdepend: [MCAgents, MCMultiverse,
MCRealm]`. MCAgents is bound by reflection in `bukkit/bridge/mcagents/`; without
it one info line is logged and the plugin carries on.
