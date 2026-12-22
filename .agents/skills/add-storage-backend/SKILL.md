---
name: add-storage-backend
description: Adds an economy storage backend behind IEconomyDatabase and makes it selectable through database.type. Use when supporting a new database.
metadata:
  tags: agents/skill area/storage
  related: "storage-schema build-and-test"
  updated: "2026-12-22"
---

# Add a Storage Backend

Outcome: a new `database.type` value that stores wallets, transactions and logs in a new backend. Tables, keys and the shared `accounts` table are defined in [[storage-schema]]. `common` is a published library ([[module-boundaries]]).

## When to Use

- A new database engine must be supported by `EconomyDatabaseFactory`.

## Steps

1. Create `common/src/main/java/io/github/mcclauneck/mceconomy/common/database/{name}/MCEconomy{Name}.java`. A SQL dialect extends `database/sql/AbstractSqlEconomyDatabase` and supplies `createSchema` and the dialect SQL methods, like `MCEconomyMySQL`. Anything else implements `api/.../api/database/IEconomyDatabase` directly, like `MCEconomyMongoDB`, and upserts the account document before every account-keyed write.
2. SQL only: pass the dialect's MCLibs `SharedAccounts` constant to the superclass ([[storage-schema#^shared-accounts-rules]]). A dialect without a constant needs one in MCLibs first.
3. Outside SQL, implement `changeBalances` as one transaction with conditional updates ([[storage-schema#^balance-changes]]).
4. Declare the driver `compileOnly` in `common/build.gradle` and, when the server must download it, add it to `libraries` in `platforms/engine/src/main/resources/plugin.yml`.
5. Add a `case` for the new `database.type` value in `bukkit/.../bukkit/database/EconomyDatabaseFactory.create`, reading its settings under `database.{name}.*` with defaults.
6. Add the `database.{name}` block to `platforms/engine/src/main/resources/config.yml`.
7. Add a test under `common/src/test/java` like `MCEconomySQLiteTest`, and cover the cases of `BalanceLedgerTest`.
8. Update the backend list in `README.md`, the Storage section of `wiki/system.md`, the external database examples in `wiki/environment.md`, and [[storage-schema]].

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md); the new test must pass.

## Related

- [[storage-schema|Storage Schema]]: tables and backend selection.
