---
name: Plugin Class and Version Check
description: Left only start and stop in the plugin class, with the API in the provider.
tags:
  - agents/history
date: 2026-12-24
---

# Plugin Class and Version Check

## Plugin Class

- `MCEconomyPlugin` holds only the calls of the server. `MCEconomyLifecycle` starts and stops the parts, as the plugin class did before.
- `getAgentsSettings`, `getAgentsModel` and `getAgentsToken` moved from `MCEconomyPlugin` to `MCEconomyProvider`, on `AgentAccess` of MCLibs. A plugin that called them on the plugin class changes the class.
- `MCEconomyPlugin#getProvider` is gone; load the provider from the services manager.
- The constructor of `MCEconomyProvider` without currencies is gone; only tests used it.
- Compiles against MCLibs 0.5.0, which a server now needs.
