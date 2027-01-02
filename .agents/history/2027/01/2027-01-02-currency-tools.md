---
name: Currency Tools
description: Release 3.11.0, the AI creates, edits and deletes currencies, which counts at once.
tags:
  - agents/history
date: 2027-01-02
---

# Currency Tools

- `CurrencyEntries` hands the `currencies` settings to the AI with `EntryTools` of MCLibs 0.18.0.
- `MCEconomyProvider.saveCurrency` and `removeCurrency` change the currencies at run time. `CurrencyRegistry` holds only the configured ones, so a deleted currency does not come back from the storage. Balances are kept.
