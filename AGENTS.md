---
name: Agent Entry File
description: Entry point for AI agents working in mceconomy. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mceconomy` builds MCEconomy, a multi-currency economy Minecraft plugin. One universal jar runs on SpigotMC, PaperMC and Folia. The repository also publishes the `api`, `common` and `bukkit` libraries that other plugins build against. Wallets belong to the player and are stored in SQLite, MySQL, PostgreSQL, MongoDB or a central server.

## Tech Stack

- Java 25 toolchain, set by the `io.github.mcengine.build-logic` `0.5.1` convention plugin (`build.gradle`).
- Gradle multi-module build through the wrapper (`settings.gradle`, `gradle.properties`).
- Server API: `spigot-api` 26.4; Shadow for the universal jar.
- HikariCP and the SQLite, MySQL, PostgreSQL and MongoDB drivers, provided by MCLibs; JUnit Jupiter for tests.
- GitHub Actions calling the shared `MCEngine/actions` workflows.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Pure-Java contracts and models. Published. |
| `common/` | `MCEconomyProvider` (the one API file, `common/src/main/java/io/github/mcclauneck/mceconomy/common/`), currencies, ledger, storage backends, shared `accounts` DDL. Published. |
| `bukkit/` | The plugin on every server: entry point, commands, balance GUI, events, config. Published. Holds `plugin.yml` and `settings.yml`, and builds the server jar. |
| `tools/` | Pure-Java MCAgents AI tools. Not published. |
| `skills/` | Public skills for developers of other plugins, published by the website. |
| `.github/workflows/` | `publish.yml`, `release.yml`. |
| `wiki/` | Human documentation and release changelogs. |

## Key Boundaries

- `MCEconomyProvider` is the only API file: one guard, one delegation and the Javadoc per function: [Decision 0008](.agents/decisions/0008-one-api-file.md).
- `MCEconomyPlugin` holds only what the server calls and hands it to `MCEconomyLifecycle`. Put API in `MCEconomyProvider`, never in the plugin class.
- Dependencies point one way, from `api` up to `bukkit`: [Module Boundaries](.agents/architecture/module-boundaries.md).
- `api`, `common` and `bukkit` are a published contract for other plugins: [Gradle Build](.agents/gradle/gradle-build.md).
- The shared `accounts` table comes only from the canonical schema files: [Storage Schema](.agents/storage/storage-schema.md).
- Shared code comes from MCLibs and is never copied or shaded; MCAgents is never compiled against: [Module Boundaries](.agents/architecture/module-boundaries.md).
- Every change is written to the log of MCLibs: `EconomyLogEntries` says what a call of `IEconomyDatabase` changed. Give a new storage function that changes something a case there, with a test, and never log a secret, chat text, a place or an item.

## External Integrations

- MCLibs (`MCEngine/mclibs`, required), MCAgents, MCMultiverse, MCRealm (soft dependencies) and plugins consuming the libraries: [Runtime Integrations](.agents/architecture/runtime-integrations.md).

## Documentation

### Architecture

- [Repository Map](.agents/architecture/repository-map.md): module contents, entry points, human docs.
- [Module Boundaries](.agents/architecture/module-boundaries.md): dependency direction and forbidden additions.
- [Runtime Integrations](.agents/architecture/runtime-integrations.md): soft dependencies and library consumers.

### Build, Storage, Tools and CI

- [Gradle Build](.agents/gradle/gradle-build.md): convention plugin, published libraries, shading, env vars.
- [Storage Schema](.agents/storage/storage-schema.md): backends, tables, the shared `accounts` table.
- [MCAgents Tools](.agents/tools/mcagents-tools.md): the `tools` module and its registration.
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release.

## Skills

For people who change this repository:

- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): a new function of `MCEconomyProvider`.
- [Build and Test](.agents/skills/build-and-test/SKILL.md): after any change, before a pull request.
- [Release a Version](.agents/skills/release-a-version/SKILL.md): cutting a `release/{version}` branch.
- [Add a Command](.agents/skills/add-command/SKILL.md): a new player command with its permission node.
- [Add a Storage Backend](.agents/skills/add-storage-backend/SKILL.md): a new `database.type`.
- [Add an AI Tool](.agents/skills/add-ai-tool/SKILL.md): a new read-only MCAgents tool.
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keeping `AGENTS.md` and `.agents/` current.

For developers of other plugins:

- [mceconomy-charge-player](skills/mceconomy-charge-player/SKILL.md)
- [mceconomy-reward-player](skills/mceconomy-reward-player/SKILL.md)
- [mceconomy-read-balance](skills/mceconomy-read-balance/SKILL.md)
- [mceconomy-transfer-money](skills/mceconomy-transfer-money/SKILL.md)
- [mceconomy-set-balance](skills/mceconomy-set-balance/SKILL.md)
- [mceconomy-check-currency](skills/mceconomy-check-currency/SKILL.md)
- [mceconomy-create-account](skills/mceconomy-create-account/SKILL.md)
- [mceconomy-log-transaction](skills/mceconomy-log-transaction/SKILL.md)
- [mceconomy-listen-transactions](skills/mceconomy-listen-transactions/SKILL.md)

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
