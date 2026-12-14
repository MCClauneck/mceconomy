---
name: 0003 Name a Permission Node per Tool
description: Every AI tool has the permission node mcclauneck.mceconomy.tool.{tool_name} unless it already guards its action with another node.
tags:
  - agents/decision
date: 2026-11-12
status: accepted
related:
  - "[[mcagents-tools]]"
  - "[[2026-11-12-tool-permissions]]"
---

# 0003 Name a Permission Node per Tool

## Context

MCAgents 6.9.0 offers a player only the tools they are OP for or hold the node of, and checks the node again when a tool runs.

## Decision

`PluginTool#getPermission()` defaults to `mcclauneck.mceconomy.tool.{tool_name}`; a tool that already guards its action with a node returns that node. Every node is declared with `default: true` in all four `plugin.yml` files. Released as 1.8.0.

## Consequences

- A new tool needs a matching node in every `plugin.yml` ([Add an AI Tool](../skills/add-ai-tool/SKILL.md)).
- Older MCAgents versions never ask for the node and keep working.

## Evidence

- Commit `feat(tools): name a permission node for every AI tool` (2026-11-12), `tools/.../PluginTool.java`, `ToolPermissionTest.java`.
- [[2026-11-12-tool-permissions]]
