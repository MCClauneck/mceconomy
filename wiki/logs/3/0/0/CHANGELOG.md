# Changelog — 3.0.0

**Released:** 2026-12-22

A safer and smaller MCEconomy. Balance changes no longer lose or create money when several
players, plugins or servers act at once, and the code it shared with other MCEngine family
plugins now comes from the MCLibs plugin. This is a major version because MCLibs is required,
MongoDB needs a replica set, and the published libraries lose classes.

## Added

- The economy API is registered with Bukkit's services manager:
  `Bukkit.getServicesManager().load(MCEconomyProvider.class)`.

## Changed

- MCEconomy needs the MCLibs plugin, 0.1.0 or newer.
- MCAgents stays optional. The AI tools and `global` agent settings need MCAgents 7.0.0 or newer.
- MongoDB must run as a replica set. One member is enough. MCEconomy refuses to start on a
  standalone MongoDB server.
- Storage that cannot be opened is logged and disables the plugin.
- An account type must be lower snake_case of at most 50 characters on SQLite, MySQL and
  PostgreSQL.
- `setBalance` applies the difference to the balance it read, so a change made by someone else
  at the same moment is kept.
- For plugin developers: the plugin class on every server is
  `io.github.mcclauneck.mceconomy.bukkit.MCEconomyPlugin`. `addBalance`, `removeBalance`,
  `transferBalance`, `setBalance`, `getBalance`, `getCurrency`, `getCurrencies`, the events and
  `getProvider()` keep their signatures.
- The build uses `io.github.mcengine.build-logic` 0.3.0 from the Gradle Plugin Portal.

## Removed

- The list form of `currencies` (`- coin,Coin,true`). Use the section form.
- The `agents.model` key of old `config.yml` files is no longer read. Use `agents.text`.
- The PostgreSQL `archive_economy_*` tables are no longer created. Nothing used them. Existing
  ones are left alone and can be dropped.
- Upgrading the tables of versions before the transferable flag.
- Library classes and methods: `AbstractMCEconomyPlugin` (use `MCEconomyPlugin`),
  `AccountTypes`, `AgentsSettings`, `SharedAccounts`, the schedulers and `SkullTextures` (use
  the MCLibs classes), `AccountSource` and `getAccounts()` (use `AccountTypes.PLAYER` with the
  player UUID), `hasAccount`, `hasBalance` (use `getBalance`, or call `removeBalance` and handle
  the failure), `insertTransaction`, `getManagedCurrencies`, `parseCurrencyList`,
  `getHttpClient()`, and `IEconomyDatabase.setWalletBalance` (use `changeBalances`).
- The `exportJar` task and `ENGINE_PLUGIN_JAR_PATH`. Download the jar from the GitHub release,
  or take it from `platforms/engine/build/libs/` after a build.

## Fixed

- Two balance changes of one account at the same moment, on one server or on several, could
  overwrite each other or spend the same money twice.
- A transfer that failed after the sender was charged kept the money. Both sides are now written
  together or not at all.
- A balance could change without its log row.
- A balance could wrap around to a negative number when it grew too large.
- PostgreSQL did not start on servers that do not ship its driver.
- On SQLite, account, wallet and currency timestamps were off by the server's UTC offset.
- An error answer of the central server was reported as a parsing error instead of its status.

## Known limits

- With `database.type: central`, two game servers that change the same wallet at the same moment
  can still lose one of the changes, because the central server has no conditional update. Use
  MySQL, PostgreSQL or MongoDB when players move money on several servers.

## Security

- The central server token is only ever sent to the configured server, never to the target of a
  redirect.

## Upgrading

1. Install MCLibs 0.1.0 or newer. If you use the AI tools, install MCAgents 7.0.0 or newer.
2. If `currencies` in `config.yml` is a list, rewrite it as a section, as in the `README.md`.
   A list is now ignored, and the built-in currencies are used instead.
3. If `config.yml` still has `agents.model`, move its value to `agents.text`.
4. If you use MongoDB, turn it into a replica set: start `mongod` with `--replSet rs0`, run
   `rs.initiate()` once, and add `?replicaSet=rs0` to `database.mongodb.uri`.
5. Replace the MCEconomy jar on every server that shares the database, then restart. A server on
   an older version still overwrites balances. Tables, commands and permission nodes are
   unchanged.
6. Plugins built against MCEconomy: use the 3.0.0 libraries and the replacements above.
