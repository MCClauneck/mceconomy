---
name: 2026-12-24 Provider API
description: Task record for making MCEconomyProvider the one documented API file of MCEconomy.
tags:
  - agents/history
  - area/api
date: 2026-12-24
---

# Provider API

**Status:** done on a local branch, not released

## Goal

One class holds the whole API, with the only description of each function.

## Progress

### refactor/provider-api

- Every public function of `MCEconomyProvider` has a full Javadoc. Signatures are unchanged.
- The constructor refuses a `null` database.
- The plugin unregisters its services before it closes the storage.
- `MCEconomyProviderApiFileTest` keeps logic out of the file.
- `./gradlew build` passes.
