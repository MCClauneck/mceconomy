---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mceconomy repository.
tags:
  - agents/state
updated: 2026-12-24
---

# Known Issues

- On the `central` backend a balance change is not atomic across game servers. The central server only offers `get_wallet`, `set_wallet` with an absolute amount and `insert_log`. `MCEconomyAPI` runs its own changes one after the other and writes the old balances back after a failure, but two game servers that change one wallet at the same moment can lose a change, and a failure can leave a stray log row. The fix needs a central action that applies several conditional changes with their logs in one transaction.
- `/pay` fires `EconomyWalletUpdateEvent`, an asynchronous event, from a future callback. If the balance read has already completed, the callback runs on the server thread and Bukkit refuses the event.
- A transaction UUID groups log rows. It does not deduplicate a repeated call.
- On MySQL, `created_at` and `updated_at` are written in the session time zone and read as UTC, so they are off when the MySQL server does not run in UTC.
