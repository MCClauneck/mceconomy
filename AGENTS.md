---
name: Agent Entry File
description: Entry point for AI agents working in mceconomy. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-04
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md`, the module `README.md` files, and `wiki/`.

`mceconomy` builds MCEconomy, a multi-currency economy Minecraft plugin. One universal jar runs on SpigotMC, PaperMC and Folia. The repository also publishes the `api`, `common` and `bukkit` libraries that other plugins build against. Wallets belong to the player and are stored in SQLite, MySQL, PostgreSQL, MongoDB or a central server.

## Tech Stack

- Java 25 toolchain, set by the `io.github.mcengine.build-logic` `0.1.0` convention plugin (`build.gradle`).
- Gradle multi-module build through the wrapper (`settings.gradle`, `gradle.properties`).
- Server APIs 26.3: `spigot-api`, `paper-api`, `folia-api`; Shadow for the universal jar.
- HikariCP, SQLite JDBC and the MongoDB sync driver as runtime libraries; JUnit Jupiter for tests.
- GitHub Actions calling the shared `MCEngine/actions` workflows.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Pure-Java contracts and models. Published. |
| `common/` | `MCEconomyProvider`, currencies, ledger, storage backends, shared `accounts` DDL. Published. |
| `bukkit/` | Commands, balance GUI, events, config, MCAgents bridge. Published. |
| `tools/` | Pure-Java MCAgents AI tools. Not published. |
| `platforms/{spigotmc,papermc,foliamc}/` | Thin entry points, `plugin.yml`, `config.yml`. |
| `platforms/engine/` | The universal shaded jar `MCEconomy-{version}.jar`. |
| `.github/workflows/` | `publish.yml`, `release.yml`. |
| `wiki/` | Human documentation and release changelogs. |

## Key Boundaries

- Dependencies point one way, from `api` up to `platforms/engine`: [Module Boundaries](.agents/architecture/module-boundaries.md).
- `api`, `common` and `bukkit` are a published contract for other plugins: [Gradle Build](.agents/gradle/gradle-build.md).
- The shared `accounts` table comes only from the canonical schema files: [Storage Schema](.agents/storage/storage-schema.md).
- MCAgents is bound only by reflection: [MCAgents Tools](.agents/tools/mcagents-tools.md).

## External Integrations

- MCAgents, MCMultiverse, MCRealm (soft dependencies) and plugins consuming the libraries: [Runtime Integrations](.agents/architecture/runtime-integrations.md).

## Documentation

### Architecture

- [Repository Map](.agents/architecture/repository-map.md): module contents, entry points, human docs.
- [Module Boundaries](.agents/architecture/module-boundaries.md): dependency direction and forbidden additions.
- [Runtime Integrations](.agents/architecture/runtime-integrations.md): soft dependencies and library consumers.

### Build, Storage, Tools and CI

- [Gradle Build](.agents/gradle/gradle-build.md): convention plugin, published libraries, shading, env vars.
- [Storage Schema](.agents/storage/storage-schema.md): backends, tables, the shared `accounts` table.
- [MCAgents Tools](.agents/tools/mcagents-tools.md): the `tools` module and its bridge.
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release.

## Skills

- [Build and Test](.agents/skills/gradle/build-and-test.md): after any change, before a pull request.
- [Release a Version](.agents/skills/release/release-a-version.md): cutting a `release/{version}` branch.
- [Add a Command](.agents/skills/commands/add-command.md): a new player command with its permission node.
- [Add a Storage Backend](.agents/skills/storage/add-storage-backend.md): a new `database.type`.
- [Add an AI Tool](.agents/skills/tools/add-ai-tool.md): a new read-only MCAgents tool.
- [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md): keeping `AGENTS.md` and `.agents/` current.

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/agent-docs/maintain-agent-docs.md).
