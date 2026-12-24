---
name: Security Audit
description: Fixes from a security audit of money changes, storage connections and the player commands.
tags:
  - agents/history
date: 2026-12-25
---

# Security Audit

- Money could be doubled or lost on the central backend: a change was several requests with an undo. It is one atomic request now, safe to repeat, see [[0010-atomic-central-balance-changes]]. The global queue is gone, and stopping waits at most 10 seconds.
- MySQL ran without encryption. MySQL and PostgreSQL now encrypt when the server can, and the new key `ssl` also checks the certificate. MySQL connections use UTC.
- A commit whose answer was lost was reported as a failure. The receipt is looked up first.
- Database work ran on the shared Java pool. Each backend has its own threads, `getWallet` writes only when the row is missing, and `/balance` ignores a repeat while it loads.
- Two servers could create a currency twice in MongoDB. `system_code` has a unique index.
- An unknown `database.type` opened a new SQLite economy. It stops the plugin with a message.
- `/pay` showed vanished players and could lose the wallet event. Both are fixed.
- MCLibs is raised to 0.7.0: issued central keys sign each request, and the central URL must be https.
- Checked: `./gradlew build` passes. No live MySQL, PostgreSQL, MongoDB or central server was used.
