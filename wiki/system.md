# System Architecture

One shared implementation runs on SpigotMC, PaperMC and Folia, built by one Gradle multi-module
build and shipped as one universal jar.

## Modules

| Module | Published | Responsibility |
| --- | --- | --- |
| `api` | `io.github.mcclauneck:mceconomy-api` | Contracts and immutable models. No server or database dependency. |
| `common` | `io.github.mcclauneck:mceconomy-common` | The central `MCEconomyProvider` and the SQLite, MySQL, PostgreSQL, MongoDB, and central server backends. |
| `bukkit` | `io.github.mcclauneck:mceconomy-bukkit` | The plugin bootstrap, the `/balance` and `/pay` commands and GUI, the events, and the player account listener. Holds `plugin.yml` and `settings.yml`, and builds the server jar. |
| `tools` | No | Pure Java, read-only MCAgents AI tools; see [MCAgents AI Tools](agent-tools.md). |

Dependency direction: `api` ← `common` ← `bukkit`, and `api` ← `tools` ← `bukkit`.

## Servers

One class, `MCEconomyLifecycle`, starts and stops the plugin on SpigotMC, PaperMC and Folia. Work on a player
goes through the scheduler of the MCLibs plugin, which reaches the main thread on Spigot and Paper
and the player's region thread on Folia. MCLibs also supplies the tool contract MCAgents calls
and the head textures of the GUI.

## Accounts

Every wallet belongs to the player: account type `player` (`AccountTypes.PLAYER`) keyed by the
player UUID. `PlayerAccountListener` creates the account on join. Since MCIdentity 5.0.0 a player has
one character whatever profession they wear, so MCEconomy reads nothing from MCIdentity and
compiles against no MCIdentity artifact.

## Storage

Every SQL backend stores account rows in the shared `accounts` table, which MCMultiverse,
MCRealm and the other account-keyed plugins create with the same statement. Whichever plugin
starts first creates it with `CREATE TABLE IF NOT EXISTS`, and the others find it there.
The statement comes from the MCLibs plugin. MCEconomy never creates `account_property`, which
belongs to MCMultiverse and MCRealm.

| Table | Key | Account foreign key |
| --- | --- | --- |
| `accounts` | `(account_type, account_uuid)` | Shared table. |
| `economy_currency` | `id`, unique `system_code` | None. |
| `economy_wallet` | `(account_type, account_uuid, currency_id)` | `ON DELETE CASCADE` |
| `economy_transactions` | `transaction_uuid` | `ON DELETE CASCADE` |
| `economy_logs` | `id` | `ON DELETE RESTRICT` |

The account columns have the shared table's types in every account-keyed table: `TEXT` on
SQLite, `VARCHAR(50)` and `VARCHAR(36)` on MySQL, and `VARCHAR(50)` and `UUID` on PostgreSQL.
Before the first wallet, transaction or log write for an account, the backend inserts its
`accounts` row unless it exists. MongoDB has no foreign keys, so it upserts the account's
document in the `accounts` collection (`_id` `{type}_{uuid}`, with `account_type`,
`account_uuid`, `created_at` and `updated_at`) before every account-keyed write. The central
backend leaves its schema to the server.

## Accounts, wallets, and logging

The `MCEconomyProvider` is the central entry point for balance operations: adding, removing,
and setting balances, and transferring between accounts. It holds no logic of its own: the currency cache and
the configured currencies live in `common/currency/CurrencyRegistry`, and every logged balance
change in `common/balance/BalanceLedger`. Amounts are validated (no negatives,
no overdrafts) and every change writes log rows. A transfer debits the sender with a `SEND`
entry and credits the receiver with a `RECEIVE` entry, plus a transaction receipt, and is
rejected when the currency is not transferable. Currencies are configured in
the settings, keyed by system code, each with a display name, a transferable flag, and an
optional head texture.

## Concurrent balance changes

Balances are safe when several threads or servers change them at once. A change is one call to the
backend, which applies it together with its log rows or not at all. A debit is one update that
holds only while the stored balance covers it, and a transfer is one transaction.

| Backend | How a change is applied |
| --- | --- |
| SQLite, MySQL, PostgreSQL | One SQL transaction with conditional updates, wallets always in the same order. |
| MongoDB | One multi-document transaction with conditional updates. Needs a replica set. |
| Central server | One request that the server applies in one transaction. It has an operation id, so the plugin can send it again after a lost answer and the change still happens once. |

The plugin has its own database threads, so a slow database does not hold up other plugins. When the
server stops, the plugin waits up to 10 seconds for changes that are still running. When MySQL or
PostgreSQL loses the connection at the end of a change, the plugin looks up the transaction receipt
before it reports a failure.

An unknown `database.type` stops the plugin with a clear message, so a typing mistake never opens a
second, empty economy.

## Balance GUI

The `/balance` command builds a paged inventory, one custom head per currency. The inventory
height is derived from the currencies on the current page: one content row for every nine
currencies, plus a navigation row only when the currencies span more than one page. Leftover
content slots and the navigation row are padded with a black glass pane whose tooltip is hidden,
so the filler shows no hover text. Because the navigation row moves with the inventory height,
the previous and next arrow slots are stored on the inventory holder and read back by the click
listener, which cancels every interaction and repaginates on an arrow click.
