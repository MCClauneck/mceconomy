---
name: Runtime Integrations
description: The other plugins mceconomy integrates with at runtime (soft dependencies and library consumers), described at the contract level only.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[mcagents-tools]]"
  - "[[storage-schema]]"
  - "[[module-boundaries]]"
source-paths:
  - platforms/engine/src/main/resources/plugin.yml
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/bridge/mcagents/
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/config/MCAgentsGlobal.java
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/AbstractMCEconomyPlugin.java
updated: 2026-12-04
---

# Runtime Integrations

MCEconomy has no hard plugin dependency. It soft depends on three plugins and is consumed by others through its published libraries.

## Soft Dependencies

Every `plugin.yml` (`platforms/{spigotmc,papermc,foliamc,engine}/src/main/resources/`) declares `softdepend: [MCAgents, MCMultiverse, MCRealm]` and no `depend`.

| Plugin | What this repository does with it | Where |
|--------|-----------------------------------|-------|
| MCAgents | Registers the AI tools as reflective proxies of `io.github.mcpaimon.mcagents.tools.AITool`; resolves `global` values of the `agents` config block from MCAgents at runtime. Without it, logs one info line and carries on. | `bukkit/.../bridge/mcagents/`, `bukkit/.../config/MCAgentsGlobal.java`, `tools/` |
| MCMultiverse, MCRealm | Share the `accounts` table on the same database; loading after them lets whichever starts first create it. | `common/src/main/resources/schema/accounts/`, see [[storage-schema]] |

- Never add a compile-time dependency on these plugins ([[module-boundaries#^forbidden-additions]]).

## Library Consumers

Other plugins (Market and SlayerRewards are named in [[2026-10-28-plugin-refactor]]) bind `AbstractMCEconomyPlugin#getProvider()`, `MCEconomyProvider`, `Currency`, `LogScope`, `EconomyTransactionEvent` and `EconomyWalletUpdateEvent` reflectively or through the published `api`, `common` and `bukkit` libraries. Treat any change to those public types as a contract change.

## Config Keys Read for Integrations

- `agents.token` and the nine modality keys (`text`, `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription`, `audio`) in `config.yml`, read by `bukkit/.../config/AgentsSettings.java`. The value `global` uses the MCAgents value.

## Related

- [[mcagents-tools|MCAgents Tools]]: the `tools` module.
