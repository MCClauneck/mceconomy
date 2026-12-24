---
name: MCAgents Tools
description: The pure-Java tools module that exposes read-only economy tools to MCAgents, and how bukkit registers them.
tags:
  - agents/domain
  - area/tools
related:
  - "[Add an AI Tool](../skills/add-ai-tool/SKILL.md)"
  - "[[runtime-integrations]]"
  - "[[0003-name-a-permission-node-per-tool]]"
source-paths:
  - tools/
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/agents/
updated: 2026-12-22
---

# MCAgents Tools

The `tools` module holds read-only AI tools for MCAgents. It is pure Java, depends on `api` and MCLibs, is not published, and is bundled into the engine jar.

## Structure

| Path | Role |
|------|------|
| `tools/.../tools/EconomyTools.java` | `create(...)` returns every tool; `CATEGORY` is `economy`; `PERMISSION_PREFIX` starts every tool's node. |
| `tools/.../tools/EconomyToolPort.java` | Data port the tools read through. |
| `tools/.../tools/PlayerGuard.java` | Fail-closed caller check every tool runs first; refuses callers that are not an online player. |
| `tools/.../tools/GetMyBalancesTool.java`, `ListCurrenciesTool.java` | The two tools, MCLibs `AgentTool`s: `economy_get_my_balances`, `economy_list_currencies`. |
| `bukkit/.../agents/BukkitEconomyToolPort.java` | Implements the port over the provider's asynchronous reads. |
| `MCEconomyLifecycle#registerAgentTools` | Hands the tools to MCAgents through the MCLibs `AgentServices` at enable. |

## Rules and Invariants

- Tools report only the caller's own data and change nothing.
- Never touch a player entity from a tool; keep database reads asynchronous through the port.
- Declare every tool's permission node in `platforms/engine/src/main/resources/plugin.yml`.

^tool-rules

## Tests

`tools/src/test/.../MCEconomyToolsTest.java`; `schemasAreValidJson` checks every tool in `EconomyTools.create`. `PluginDescriptorTest` in `platforms/engine` checks the declared nodes.

## Related

- [Add an AI Tool](../skills/add-ai-tool/SKILL.md): procedure for a new tool.
- Human doc: `wiki/agent-tools.md`.
