---
name: MCAgents Tools
description: The pure-Java tools module that exposes read-only economy tools to MCAgents, and the bukkit bridge that registers them.
tags:
  - agents/domain
  - area/tools
related:
  - "[Add an AI Tool](../skills/add-ai-tool/SKILL.md)"
  - "[[runtime-integrations]]"
  - "[[0003-name-a-permission-node-per-tool]]"
source-paths:
  - tools/
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/bridge/mcagents/
updated: 2026-12-22
---

# MCAgents Tools

The `tools` module holds read-only AI tools for MCAgents. It is pure Java, depends on `api` only, is not published, and is shaded into the engine jar.

## Structure

| Path | Role |
|------|------|
| `tools/.../tools/PluginTool.java` | Tool contract; `getPermission()` defaults to `mcclauneck.mceconomy.tool.{name}`. |
| `tools/.../tools/EconomyTools.java` | `create(...)` returns every tool; `CATEGORY` is `economy`. |
| `tools/.../tools/EconomyToolPort.java` | Data port the tools read through. |
| `tools/.../tools/PlayerGuard.java` | Fail-closed caller check every tool runs first; refuses callers that are not an online player. |
| `tools/.../tools/ToolCaller.java` | Record of the caller (`accountType`, `accountUuid`) read off the MCAgents `AIAccount`. |
| `tools/.../tools/MCAgentsToolAdapter.java` | Builds a `java.lang.reflect.Proxy` of `io.github.mcpaimon.mcagents.tools.AITool` from the MCAgents classloader. |
| `tools/.../tools/GetMyBalancesTool.java`, `ListCurrenciesTool.java` | The two tools: `economy_get_my_balances`, `economy_list_currencies`. |
| `bukkit/.../bridge/mcagents/MCAgentsToolRegistrar.java` | Registers the proxies through the MCAgents provider at enable. |
| `bukkit/.../bridge/mcagents/BukkitEconomyToolPort.java` | Implements the port over the provider's asynchronous reads. |

## Rules and Invariants

- Tools report only the caller's own data and change nothing.
- Never compile against MCAgents. Bind it only through `MCAgentsToolAdapter` and `MCAgentsToolRegistrar`.
- Never touch a player entity from a tool; keep database reads asynchronous through the port.
- Declare every tool's permission node in `platforms/engine/src/main/resources/plugin.yml`.

^tool-rules

## Tests

`tools/src/test/.../MCEconomyToolsTest.java` (`schemasAreValidJson` checks every tool in `EconomyTools.create`) and `ToolPermissionTest.java`.

## Related

- [Add an AI Tool](../skills/add-ai-tool/SKILL.md): procedure for a new tool.
- Human doc: `wiki/agent-tools.md`.
