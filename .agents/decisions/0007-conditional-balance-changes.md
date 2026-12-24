---
name: 0007 Conditional Balance Changes
description: Every balance change is one all-or-nothing backend call with conditional updates, which makes a MongoDB replica set a requirement.
tags:
  - agents/decision
date: 2026-12-22
status: accepted
related:
  - "[[storage-schema]]"
  - "[[known-issues]]"
  - "[[2026-12-22-optimize-plugin]]"
---

# 0007 Conditional Balance Changes

## Context

`BalanceLedger` read a wallet, computed the new balance and wrote it back, then logged it. Two threads or two servers that share a database could overwrite each other, and a transfer was two such writes.

## Decision

- `IEconomyDatabase.changeBalances` takes signed changes and applies all of them with their logs, or none. `setWalletBalance` is gone, so no caller can write an absolute balance.
- The condition is part of the update, not a lock taken by the plugin, so it also holds across servers.
- MongoDB must run as a replica set or a sharded cluster, because only those have transactions. A standalone server is refused at startup rather than served without atomic transfers.
- `central` kept absolute writes, made one at a time. [[0010-atomic-central-balance-changes]] replaced them.

## Consequences

- `setBalance` applies the difference to the balance it read, so a concurrent change is kept.
- Owners of a standalone MongoDB must turn it into a one-member replica set.

## Evidence

- `BalanceLedgerTest`, `MCEconomyAPITest`, `api/.../database/IEconomyDatabase.java`
