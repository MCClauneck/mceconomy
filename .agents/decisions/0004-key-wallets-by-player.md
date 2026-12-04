---
name: 0004 Key Every Wallet by the Player
description: Every wallet belongs to the player (account type player, the player UUID); the MCIdentity integration is removed.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[storage-schema]]"
  - "[[2026-11-14-profession-wearing]]"
---

# 0004 Key Every Wallet by the Player

## Context

MCIdentity 5.0.0 gives a player one character keyed by the player UUID, so money no longer depends on an identity.

## Decision

`AccountBinding` always binds `AccountSource.players()`. `IdentitySource`, `MCIdentityBridge`, `IdentityAccountListener` and `AccountTypes.IDENTITY` were removed, and MCIdentity left every `softdepend`. No migration, because nothing was in production. Released as 2.0.0.

## Consequences

- The `(account_type, account_uuid)` key is unchanged; the type is always `player`.
- Public API types were removed, hence the major version.

## Evidence

- Commit `refactor: key every wallet by the player` (2026-11-14), `bukkit/.../host/AccountBinding.java`.
- [[2026-11-14-profession-wearing]]
