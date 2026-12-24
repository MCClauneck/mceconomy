---
name: Runtime Integrations
description: The other plugins mceconomy integrates with at runtime (its plugin dependencies and library consumers), described at the contract level only.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[mcagents-tools]]"
  - "[[storage-schema]]"
  - "[[module-boundaries]]"
source-paths:
  - platforms/engine/src/main/resources/plugin.yml
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/MCEconomyLifecycle.java
updated: 2026-12-24
---

# Runtime Integrations

MCEconomy requires MCLibs, soft depends on three plugins and is consumed by others through its published libraries.

## Plugin Dependencies

`plugin.yml` (`platforms/engine/src/main/resources/`) declares `depend: [MCLibs]` and `softdepend: [MCAgents, MCMultiverse, MCRealm]`.

| Plugin | What this repository does with it | Where |
|--------|-----------------------------------|-------|
| MCLibs | Supplies the agent contract, the scheduler, head textures, the shared `accounts` table, the central server client and the account types: [[0006-shared-code-from-mclibs]]. | every module |
| MCAgents | Registers its `AgentService` with Bukkit's services manager; MCEconomy hands it the AI tools and resolves `global` values of the `agents` config block from it. Without it, logs one info line and carries on. | `MCEconomyLifecycle`, `tools/` |
| MCMultiverse, MCRealm | Share the `accounts` table on the same database; loading after them lets whichever starts first create it. | MCLibs `SharedAccounts`, see [[storage-schema]] |

- Never add a compile-time dependency on the soft dependencies ([[module-boundaries#^forbidden-additions]]).

## Library Consumers

Other plugins (Market and SlayerRewards are named in [[2026-10-28-plugin-refactor]]) reach `MCEconomyProvider` through Bukkit's services manager (registered on enable, unregistered before the storage closes) or `MCEconomyLifecycle#getProvider()`, and bind it, `Currency`, `LogScope`, `EconomyTransactionEvent` and `EconomyWalletUpdateEvent` reflectively or through the published `api`, `common` and `bukkit` libraries. Treat any change to those public types as a contract change.

## Config Keys Read for Integrations

- `agents.token` and the nine modality keys (`text`, `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription`, `audio`) in `config.yml`, read through the MCLibs `AgentsConfig`. The value `global` uses the MCAgents value.

## Related

- [[mcagents-tools|MCAgents Tools]]: the `tools` module.
