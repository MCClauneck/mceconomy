---
name: Storage Schema
description: The mceconomy tables, the shared accounts table it co-owns with other plugins, and how the storage backend is chosen
---

# Storage Schema

## Backend selection

`EconomyDatabaseFactory` reads `database.type` from `config.yml` (default
`sqlite`). Values: `sqlite`, `mysql`, `postgresql`, `mongodb`, and `central`
(the remote server under `central_server.url`, `central_server.token`,
`central_server.timeout_seconds`). Each backend lives in
`common/database/{sqlite,mysql,postgresql,mongodb}`; the SQL ones extend
`AbstractSqlEconomyDatabase`.

## Tables

| Table | Key | Purpose |
|---|---|---|
| `accounts` | `(account_type, account_uuid)` | Shared account rows. Not owned by MCEconomy alone. |
| `economy_currency` | `id`, unique `system_code` | Currency definitions. |
| `economy_wallet` | `(account_type, account_uuid, currency_id)` | Balances. |
| `economy_transactions` | `transaction_uuid` | Transaction headers. |
| `economy_logs` | `id` | Per-account movements with a `scope` (`send`, `receive`, `spend`, `donate`). |

PostgreSQL also keeps `archive_economy_*` copies. MongoDB mirrors `accounts`
as a collection of the same name.

Every wallet belongs to the player: `AccountTypes.PLAYER` (`player`) keyed by
the player UUID.

## The shared `accounts` table

MCMultiverse, MCRealm and every account-keyed plugin on the same database
create `accounts` with one canonical statement per dialect, so whichever starts
first creates it.

* The statement is read from
  `common/src/main/resources/schema/accounts/{sqlite,mysql,postgresql}.sql`
  through `SharedAccounts`. Never inline a different `CREATE TABLE accounts`.
* Those files are byte-for-byte copies of the canonical files. `SharedAccountsTest`
  pins their SHA-256. Change them only together with the canonical source.
* MCEconomy never creates `account_property`; it belongs to MCMultiverse and
  MCRealm.
