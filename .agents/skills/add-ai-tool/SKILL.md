---
name: add-ai-tool
description: Adds a read-only MCAgents tool to the tools module and the EconomyTools list, with its permission node. Use when players need a new AI-readable economy fact.
metadata:
  tags: agents/skill area/tools
  related: "mcagents-tools build-and-test"
  updated: "2026-12-22"
---

# Add an AI Tool

Outcome: a new read-only tool registered with MCAgents and filtered by its own permission node. Tool rules: [[mcagents-tools#^tool-rules]].

## When to Use

- Players need the MCAgents AI to read a new piece of their own economy data.

## Steps

1. If the data is new, add a method to `tools/.../tools/EconomyToolPort.java` and implement it in `bukkit/.../bukkit/agents/BukkitEconomyToolPort.java` over the provider's asynchronous reads, never touching a player entity.
2. Create `tools/.../tools/{Name}Tool.java` implementing the MCLibs `AgentTool`, shaped like `GetMyBalancesTool` and `ListCurrenciesTool`: a snake_case name starting with `economy_`, a description, a JSON schema string, `getCategories()` returning `List.of(EconomyTools.CATEGORY)`, and an `execute` that starts with `PlayerGuard.require(...)` and returns its error when `allowed()` is false.
3. Return `EconomyTools.PERMISSION_PREFIX + getName()` from `getPermission()`.
4. Add the tool to `EconomyTools.create`; `MCEconomyPlugin` registers whatever that list returns.
5. Declare the node in `platforms/engine/src/main/resources/plugin.yml`: a `mcclauneck.mceconomy.tool.{name}` entry with a description and `default: true`, and a child line under `mcclauneck.mceconomy.tool.*`.
6. Add a case to `tools/src/test/.../tools/MCEconomyToolsTest.java` with its `StubPort`, and the node to `PluginDescriptorTest` in `platforms/engine`.
7. Update the tool count, the tools table and the permissions table in `wiki/agent-tools.md`.

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md); `schemasAreValidJson` checks the name, permission node and schema of every tool in `EconomyTools.create`.

## Related

- [[0003-name-a-permission-node-per-tool|0003 Name a Permission Node per Tool]]
