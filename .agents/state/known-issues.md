---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mceconomy repository.
tags:
  - agents/state
updated: 2026-12-25
---

# Known Issues

- A transaction UUID groups log rows. It does not deduplicate a repeated call.
- When the central server gives no clear answer to four tries, the change is reported as failed although it may have been applied. The caller cannot tell the two cases apart.
- `/balance` reads one wallet per currency, so the default configuration makes seven reads. One read of all wallets would need a new method in every backend and a new central action.
- MongoDB is not covered by tests, because no server runs in the build.
