---
name: Agent Entry File
description: Summary of the mceconomy repository and the map to its detailed agent files
---

# mceconomy

`mceconomy` builds MCEconomy, a multi-currency economy plugin. One universal jar
runs on SpigotMC, PaperMC and Folia. It also publishes the `api`, `common` and
`bukkit` libraries that other plugins build against. Wallets belong to the
player, stored in SQLite, MySQL, PostgreSQL, MongoDB or a central server.

## Modules

| Module | Role |
|---|---|
| `api` | Pure-Java contracts and models. Published. |
| `common` | `MCEconomyProvider`, currencies, ledger, and storage backends. Published. |
| `bukkit` | Commands, balance GUI, events, config, bridges. Published. |
| `tools` | Pure-Java MCAgents AI tools. |
| `platforms/{spigotmc,papermc,foliamc}` | Thin entry points. |
| `platforms/engine` | The universal shaded jar. |

## Key boundaries

* Dependencies point one way, from `api` up to `platforms/engine`.
* The published libraries are a contract for other plugins.
* The shared `accounts` table comes from canonical schema files, never from
  local SQL.

## Where to look

| Need | File |
|---|---|
| Layout, commands, environment variables, entry points | [`.agents/wiki/context/repository-map.md`](.agents/wiki/context/repository-map.md) |
| Module boundaries and what must not be introduced | [`.agents/rules/repository.md`](.agents/rules/repository.md) |
| Gradle build, publishing, shading | [`.agents/rules/gradle-build.md`](.agents/rules/gradle-build.md) |
| Tables, backends, the shared `accounts` table | [`.agents/rules/storage-schema.md`](.agents/rules/storage-schema.md) |
| Step-by-step skills for repeatable tasks | [`.agents/index/skills-index.md`](.agents/index/skills-index.md) |
| Prior work | [`.agents/index/memory-index.md`](.agents/index/memory-index.md) |
| Every index | [`.agents/index/root-index.md`](.agents/index/root-index.md) |

Branching, commits, pull requests and the plan workflow follow the owner's
shared conventions and are not restated in this repository.
