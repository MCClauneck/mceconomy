---
name: 0008 One API File
description: MCEconomyProvider is the only API file of MCEconomy, holds no logic and keeps every signature it had in 3.0.0.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-boundaries]]"
  - "[[2026-12-24-provider-api]]"
---

# 0008 One API File

## Context

Other plugins cannot read this source and need one place that says what MCEconomy offers.

## Decision

- `common/.../common/MCEconomyProvider.java` declares and documents every function. A function has at most one guard and one delegation.
- Signatures and the package stay as in 3.0.0, because consumers are built against them. The class stays non-final, because consumers mock it.
- No function was added: every command, listener and tool already reaches what it needs through the provider.
- The provider fires no Bukkit event. A caller fires `EconomyTransactionEvent` and `EconomyWalletUpdateEvent` itself, as `/pay` does.

## Consequences

- Logic goes in the class the provider calls, and `MCEconomyProviderApiFileTest` enforces it.
- A new function needs its Javadoc and its `skills/` file in the same commit.
- `MCEconomyPlugin#getProvider()` stays beside the services manager until a major version.

## Evidence

- `MCEconomyProvider.java`, `MCEconomyProviderApiFileTest`, `MCEconomyPlugin`
