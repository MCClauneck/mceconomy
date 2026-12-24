---
name: add-storage-backend
description: Adds an economy storage backend behind IEconomyDatabase and makes it selectable through database.type. Use when supporting a new database.
metadata:
  tags: agents/skill area/storage
  related: "storage-schema"
  updated: "2026-12-24"
---

# Add a Storage Backend

Outcome: a new `database.type` value that stores wallets, transactions and logs in a new backend. `common` is a published library, so a change to its public types breaks other plugins.

## Schema

| Table | Key | Purpose |
|-------|-----|---------|
| `accounts` | `(account_type, account_uuid)` | Account rows, shared with other plugins. |
| `economy_currency` | `id`, unique `system_code` | Currencies. |
| `economy_wallet` | `(account_type, account_uuid, currency_id)` | Balances. |
| `economy_transactions` | `transaction_uuid` | Transaction headers. |
| `economy_logs` | `id` | Movements with a `scope`: `send`, `receive`, `spend`, `donate`. |

`changeBalances` applies every `BalanceChange` with its log rows and receipt, or nothing. The update holds its own condition (between `minimumBalance()` and `maximumBalance()`); a refused change fails with `change.refusal()`, `IllegalStateException` when funds are short. Never write a `CREATE TABLE accounts`: MCLibs `SharedAccounts` holds that statement. Insert the account row before every wallet, transaction or log write.

## When to Use

- A new database engine must be supported by `EconomyDatabaseFactory`.

## Steps

1. Create `common/src/main/java/io/github/mcclauneck/mceconomy/common/database/{name}/MCEconomy{Name}.java`. A SQL dialect extends `database/sql/AbstractSqlEconomyDatabase` and supplies `createSchema` and the dialect SQL methods (it inherits `changeBalances`), like `MCEconomyMySQL`. Anything else implements `api/.../api/database/IEconomyDatabase` directly, like `MCEconomyMongoDB`, and upserts the account document before every account-keyed write.
2. SQL only: pass the dialect's MCLibs `SharedAccounts` constant to the superclass. A dialect without a constant needs one in MCLibs first.
3. Outside SQL, implement `changeBalances` as one transaction with conditional updates.
4. A driver that MCLibs does not list yet goes into the `plugin.yml` of MCLibs (`MCEngine/plugin-libs`) first, and MCLibs is released. Then declare it `compileOnly` in `common/build.gradle`, at the version MCLibs lists. Never add a `libraries` block here and never shade a driver.
5. Add a `case` for the new `database.type` value in `bukkit/.../bukkit/database/EconomyDatabaseFactory.create`, reading its settings under `database.{name}.*` with defaults.
6. Add the `database.{name}` block to `platforms/engine/src/main/resources/config.yml`.
7. Add a test under `common/src/test/java` like `MCEconomySQLiteTest`, and cover the cases of `BalanceLedgerTest`.
8. Update the backend list in `README.md`, the Storage section of `wiki/system.md`, the external database examples in `wiki/environment.md`, and [[storage-schema]].

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (a token with `read:packages`), because the MCLibs libraries come from GitHub Packages. The new test passes.

## Related

- [[storage-schema|Storage Schema]]
