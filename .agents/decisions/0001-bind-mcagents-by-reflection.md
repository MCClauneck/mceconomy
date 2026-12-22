---
name: 0001 Bind MCAgents by Reflection
description: MCEconomy integrates with MCAgents only through reflection and a soft dependency, never a compile-time dependency.
tags:
  - agents/decision
date: 2026-10-25
status: superseded
related:
  - "[[mcagents-tools]]"
  - "[[runtime-integrations]]"
---

# 0001 Bind MCAgents by Reflection

> [!warning] Superseded
> By [[0006-shared-code-from-mclibs]].

## Context

The AI tools must work when MCAgents is installed, and the plugin must build and run when it is not.

## Decision

The pure-Java `tools` module mirrors the MCAgents `AITool` contract and exposes each tool through a reflective proxy (`MCAgentsToolAdapter`), registered by `MCAgentsToolRegistrar` from the MCAgents classloader. `plugin.yml` lists MCAgents under `softdepend` only.

## Consequences

- The build needs no MCAgents artifact; an absent or incompatible MCAgents only logs a line.
- Changes to the MCAgents `AITool` shape surface at runtime, not compile time.
- Never add a compile-time dependency on MCAgents ([[module-boundaries#^forbidden-additions]]).

## Evidence

- Commit `feat(tools): add read-only MCAgents balance tools module` (2026-10-25).
- `tools/build.gradle` header comment, `tools/.../MCAgentsToolAdapter.java`.
