# Changelog: 3.7.0

**Released:** 2026-12-28

MCEconomy keeps an event log and an audit log.

## Added

- `/mceconomy log events` shows what happened, and `/mceconomy log audit` who changed what, with filters for the player, the type, the severity, the time and the server. Both need `mcclauneck.mceconomy.command.log`, which operators have. Whoever has it can also ask the AI, with `/mceconomy ask`.
- Entries of MCEconomy itself:
  - `balance.changed`: A balance went up or down: the scope, the currency, the amount, the new balance and what it was for. A transfer writes one entry for each of the two players.
  - `transaction.noted`: A plugin noted a transaction without moving money.
  - `currency.saved`: A currency was created or changed.
  - `account.created`: A player got a wallet.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, the start and the stop are recorded too.

The log never holds chat, passwords, tokens, keys, addresses, coordinates or items.

## Upgrading

Stop the server, update MCLibs to 0.14.0 or newer, replace the jar and start the server. Permissions you set stay as they are. With `database.type: central` in MCLibs, the central server needs 1.8.0 or newer.
