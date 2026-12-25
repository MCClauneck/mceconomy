---
name: 0010 Atomic Central Balance Changes
description: The central backend sends each balance change as one request with an operation id, which the server applies in one transaction and only once.
tags:
  - agents/decision
date: 2026-12-25
status: accepted
related:
  - "[[storage-schema]]"
  - "[[0007-conditional-balance-changes]]"
  - "[[2026-12-25-security-audit]]"
---

# 0010 Atomic Central Balance Changes

## Context

The central backend read a wallet, wrote an absolute balance and wrote it back after a failure. A failed answer in the middle, or a second game server, could double or lose money. All changes of a game server waited in one queue.

## Decision

- `MCEconomyAPI.changeBalances` sends one `change_balances` action. It holds signed amounts, the log rows and a fresh operation id.
- After no answer, a 429 or a 5xx the same request is sent again, at most four times in all. The server applies an operation id once.
- There is no undo on the client and no queue.
- A caller's transaction UUID is not used as the operation id, because it may be missing or shared by several changes.

## Consequences

- The central server must have the `change_balances` action.
- After four unclear answers the outcome stays unknown and is reported as a failure.

## Evidence

- `MCEconomyAPITest`, `common/.../central/RepeatedChange.java`
