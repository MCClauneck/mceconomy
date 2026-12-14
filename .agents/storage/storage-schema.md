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
  - common/src/main/resources/schema/accounts/
  - bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/database/EconomyDatabaseFactory.java
  - api/src/main/java/io/github/mcclauneck/mceconomy/api/database/IEconomyDatabase.java
updated: 2026-12-04
---

# Storage Schema

Every backend implements `api/.../api/database/IEconomyDatabase`; the SQL ones share `common/.../database/sql/AbstractSqlEconomyDatabase`.

## Backend Selection

`bukkit/.../bukkit/database/EconomyDatabaseFactory` reads `database.type` from `config.yml` (default `sqlite`). Values: `sqlite`, `mysql`, `postgresql`, `mongodb`, and `central` (the remote server under `central_server.url`, `central_server.token`, `central_server.timeout_seconds`). Each backend lives in `common/.../database/{sqlite,mysql,postgresql,mongodb}`; `central` is `common/.../central/MCEconomyAPI` over `http/MCEconomyHttpClient`.

## Tables

| Table | Key | Purpose |
|-------|-----|---------|
| `accounts` | `(account_type, account_uuid)` | Shared account rows. Not owned by MCEconomy alone. |
| `economy_currency` | `id`, unique `system_code` | Currency definitions. |
| `economy_wallet` | `(account_type, account_uuid, currency_id)` | Balances. |
| `economy_transactions` | `transaction_uuid` | Transaction headers. |
| `economy_logs` | `id` | Per-account movements with a `scope` (`send`, `receive`, `spend`, `donate`). |

- PostgreSQL also keeps `archive_economy_wallet`, `archive_economy_logs` and `archive_economy_transactions`; they reference `accounts` with `ON DELETE RESTRICT`.
- MongoDB mirrors `accounts` as a collection of the same name and upserts the account document before every account-keyed write.
- The `central` backend owns no schema: the server does.
- Every wallet belongs to the player: `AccountTypes.PLAYER` (`player`) keyed by the player UUID.

## The Shared `accounts` Table

MCMultiverse, MCRealm and every account-keyed plugin on the same database create `accounts` with one canonical statement per dialect, so whichever starts first creates it.

- `SharedAccounts` reads the statement from `common/src/main/resources/schema/accounts/{sqlite,mysql,postgresql}.sql`, and `AbstractSqlEconomyDatabase` runs it before the economy schema. Never inline a different `CREATE TABLE accounts`.
- Those files are byte-for-byte copies of the canonical files. `SharedAccountsTest` pins their SHA-256. Change them only together with the canonical source.
- `ensureAccount` inserts the account row before every wallet, transaction or log write.
- MCEconomy never creates `account_property`; it belongs to MCMultiverse and MCRealm.

^shared-accounts-rules

## Related

- [Add a Storage Backend](../skills/add-storage-backend/SKILL.md): procedure for a new `database.type`.
- [[runtime-integrations|Runtime Integrations]]: the other plugins that share `accounts`.
