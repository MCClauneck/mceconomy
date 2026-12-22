---
name: Storage Schema
description: The mceconomy tables, the shared accounts table it co-owns with other plugins, and how the storage backend is chosen from database.type.
tags:
  - agents/domain
  - area/storage
related:
  - "[Add a Storage Backend](../skills/add-storage-backend/SKILL.md)"
  - "[[0005-share-canonical-accounts-table]]"
  - "[[0004-key-wallets-by-player]]"
source-paths:
  - common/src/main/java/io/github/mcclauneck/mceconomy/common/database/
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/database/EconomyDatabaseFactory.java
  - api/src/main/java/io/github/mcclauneck/mceconomy/api/database/IEconomyDatabase.java
updated: 2026-12-22
---

# Storage Schema

Every backend implements `api/.../api/database/IEconomyDatabase`; the SQL ones share `common/.../database/sql/AbstractSqlEconomyDatabase`.

## Backend Selection

`bukkit/.../bukkit/database/EconomyDatabaseFactory` reads `database.type` from `config.yml` (default `sqlite`). Values: `sqlite`, `mysql`, `postgresql`, `mongodb`, and `central` (the remote server under `central_server.url`, `central_server.token`, `central_server.timeout_seconds`). `plugin.yml` lists every driver under `libraries`. Each backend lives in `common/.../database/{sqlite,mysql,postgresql,mongodb}`; `central` is `common/.../central/MCEconomyAPI` over the MCLibs `CentralHttpClient`. The plugin calls `initialize()` once; constructors only open the connection.

## Tables

| Table | Key | Purpose |
|-------|-----|---------|
| `accounts` | `(account_type, account_uuid)` | Shared account rows. Not owned by MCEconomy alone. |
| `economy_currency` | `id`, unique `system_code` | Currency definitions. |
| `economy_wallet` | `(account_type, account_uuid, currency_id)` | Balances. |
| `economy_transactions` | `transaction_uuid` | Transaction headers. |
| `economy_logs` | `id` | Per-account movements with a `scope` (`send`, `receive`, `spend`, `donate`). |

- MongoDB mirrors `accounts` as a collection of the same name and upserts the account document before every account-keyed write.
- The `central` backend owns no schema: the server does.
- Every wallet belongs to the player: `AccountTypes.PLAYER` (`player`) keyed by the player UUID.

## Balance Changes

`IEconomyDatabase.changeBalances` is the only way a balance changes. It applies a list of `BalanceChange` with their log rows and one receipt, or nothing.

- Never compute a new balance from one read earlier. The update holds its own condition (`amount BETWEEN` the limits of `BalanceChange`), and the refusal comes from zero matched rows.
- SQL backends share the implementation in `AbstractSqlEconomyDatabase`. It creates missing rows before the transaction and updates wallets in a fixed order, so opposite transfers do not deadlock.
- MongoDB uses `withTransaction`, so `initialize()` refuses a deployment that is not a replica set or a sharded cluster.
- `central` cannot be atomic across game servers: see [[known-issues]].
- An insufficient balance must reach the caller as `IllegalStateException`; `PayCommand` and other plugins rely on it.

^balance-changes

## The Shared `accounts` Table

MCMultiverse, MCRealm and every account-keyed plugin on the same database create `accounts` with one canonical statement per dialect, so whichever starts first creates it.

- MCLibs holds the statement in `SharedAccounts` (`io.github.mcengine.mclibs.common.sql`), one constant per dialect. `AbstractSqlEconomyDatabase.initialize` runs it before the economy schema. Never write a `CREATE TABLE accounts` here.
- MCLibs also validates the account type: lower-case snake_case, at most 50 characters.
- `ensureAccount` inserts the account row before every wallet, transaction or log write.
- MCEconomy never creates `account_property`; it belongs to MCMultiverse and MCRealm.

^shared-accounts-rules

## Related

- [Add a Storage Backend](../skills/add-storage-backend/SKILL.md): procedure for a new `database.type`.
- [[runtime-integrations|Runtime Integrations]]: the other plugins that share `accounts`.
