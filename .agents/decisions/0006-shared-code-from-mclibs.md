---
name: 0006 Shared Code from MCLibs
description: MCEconomy uses the MCLibs server plugin for the agent contract, scheduling, the accounts table and the central client, and keeps no copies.
tags:
  - agents/decision
date: 2026-12-22
status: accepted
related:
  - "[[module-boundaries]]"
  - "[[0001-bind-mcagents-by-reflection]]"
---

# 0006 Shared Code from MCLibs

## Context

MCEconomy carried its own copies of code every MCEngine family plugin needs: a mirror of the MCAgents tool interface with a reflective adapter, the `agents` settings, a scheduler per server, the shared `accounts` table, head textures and a central server client.

## Decision

Depend on the MCLibs plugin at runtime (`depend` in `plugin.yml`) and compile against its published `plugin-libs-*` libraries as `compileOnly`. MCAgents stays a `softdepend`: it implements the MCLibs `AgentService` and registers it with Bukkit's services manager, and MCEconomy looks it up there. This supersedes [[0001-bind-mcagents-by-reflection]].

## Consequences

- A change to the agent contract fails the build instead of failing at runtime.
- MCEconomy needs MCLibs 0.1.0 or newer on the server. The AI tools need MCAgents 7.0.0 or newer.
- One class, `MCEconomyPlugin`, is the entry point on every server.
- The libraries resolve from GitHub Packages, so a build needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.

## Evidence

- `build.gradle`, `platforms/engine/src/main/resources/plugin.yml`, [[2026-12-22-optimize-plugin]]
