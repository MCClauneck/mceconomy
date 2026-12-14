---
name: add-ai-tool
description: Adds a read-only MCAgents tool to the tools module and the EconomyTools list, with its permission node. Use when players need a new AI-readable economy fact.
metadata:
  tags: agents/skill area/tools
  related: "mcagents-tools build-and-test"
  updated: "2026-12-14"
---

# Add an AI Tool

Outcome: a new read-only tool registered with MCAgents and filtered by its own permission node. Tool rules: [[mcagents-tools#^tool-rules]].

## When to Use

- Players need the MCAgents AI to read a new piece of their own economy data.

## Steps

1. If the data is new, add a method to `tools/.../tools/EconomyToolPort.java` and implement it in `bukkit/.../bukkit/bridge/mcagents/BukkitEconomyToolPort.java` over the provider's asynchronous reads, never touching a player entity.
2. Create `tools/.../tools/{Name}Tool.java` implementing `PluginTool`, shaped like `GetMyBalancesTool` and `ListCurrenciesTool`: a snake_case name starting with `economy_`, a description, a JSON schema string, `getCategories()` returning `List.of(EconomyTools.CATEGORY)`, and an `execute` that starts with `PlayerGuard.require(...)` and returns its error when `allowed()` is false.
3. Leave the permission node to the default: `PluginTool.getPermission()` already returns `mcclauneck.mceconomy.tool.{name}`.
4. Add the tool to `EconomyTools.create`; `MCAgentsToolRegistrar` registers whatever that list returns.
5. Declare the node in all four `plugin.yml` files under `platforms/{spigotmc,papermc,foliamc,engine}/src/main/resources/`: a `mcclauneck.mceconomy.tool.{name}` entry with a description and `default: true`, and a child line under `mcclauneck.mceconomy.tool.*`.
6. Add a case to `tools/src/test/.../tools/MCEconomyToolsTest.java` with its `StubPort`.
7. Update the tool count, the tools table and the permissions table in `wiki/agent-tools.md`.

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md); `schemasAreValidJson` checks the name and schema of every tool in `EconomyTools.create`.

## Related

- [[0003-name-a-permission-node-per-tool|0003 Name a Permission Node per Tool]]
