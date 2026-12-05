---
name: 2026-11-12 Tool Permissions
description: Gave every AI tool a permission node that MCAgents 6.9.0 filters a player's tool list by, and released 1.8.0.
tags:
  - agents/history
  - area/tools
date: 2026-11-12
related:
  - "[[mcagents-tools]]"
  - "[[0003-name-a-permission-node-per-tool]]"
---

# 2026-11-12 Tool Permissions

> [!note] Migrated record
> Migrated unchanged from `.agents/memory/tasks/` on 2026-12-04. Branch and pull request numbers refer to this repository.

**Status:** done

*Opened on project version 1.7.0; closed on 1.8.0.*

## Goal

A player never spends tokens on MCEconomy tool definitions they cannot use. MCAgents 6.9.0
offers a player only the tools they are OP for or hold the node of, and checks the node
again when a tool runs; this plugin names the node of each of its tools.

## Objective

* `PluginTool#getPermission()` exists, defaulting to `mcclauneck.mceconomy.tool.<tool_name>`, and the
  MCAgents adapter answers `getPermission` with it.
* Tools that already guard their action with a node return that node instead.
* Every node is declared in the engine, spigotmc, papermc and foliamc `plugin.yml`.
* Older MCAgents versions keep working: they never ask for the node.
* `./gradlew build` passes; Publish and Release are green on 1.8.0.

## Nodes

| Tool | Node | Default |
|---|---|---|
| `economy_list_currencies` | `mcclauneck.mceconomy.tool.economy_list_currencies` | `true` |
| `economy_get_my_balances` | `mcclauneck.mceconomy.tool.economy_get_my_balances` | `true` |

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Node names | `mcclauneck.mceconomy.tool.<tool_name>` for tools every player may use; an existing node for a tool that already had one. |
| Version | `1.8.0`: new nodes and a new default method, nothing breaks. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/tool-permissions` | #40 |
| 2 | Name a permission node for every tool | `feat/tool-permissions` | #41 |
| 3 | Release 1.8.0 | `release/1.8.0` | #42 |

## Progress

### Task 1 — plan/tool-permissions

Record opened. Nothing built yet.

### Task 2 — feat/tool-permissions

* `PluginTool#getPermission()` defaults to `mcclauneck.mceconomy.tool.<tool_name>`; the MCAgents adapter
  answers `getPermission` with it.
* No tool had a node of its own; every tool uses the default node.
* All four `plugin.yml` declare the nodes in the table above.
* `wiki/agent-tools.md` documents the nodes.

### Task 3 — release/1.8.0

`project-version` 1.8.0, `wiki/logs/1/8/0/CHANGELOG.md`, record closed.
