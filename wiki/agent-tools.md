# MCAgents AI Tools

MCEconomy ships AI tools for the **MCAgents** plugin. When MCAgents is installed,
a player can ask the in-game AI about their own money ("how many coins do I have?") and the AI
answers by calling these tools.

## Who can use them

Every player may read their own balances, list the currencies and pay another player. Giving, taking
and setting money and reading another player's balances are for operators. A person confirms every
call that moves money. A player named in a call has to be online.

## The tools

All tools are filed under the MCAgents category `economy`.

| Tool | Arguments | Returns |
| --- | --- | --- |
| `economy_get_my_balances` | `currency` (optional): a currency code such as `coin` | The balances held by the player's own account, one line per currency (`Coin (coin): 1,234`), or only the requested currency. Same wallets and order as `/balance`. |
| `economy_list_currencies` | none | Every currency on the server: its code, display name, and whether it can be sent with `/pay`. |
| `economy_pay` | `player`, `currency`, `amount` | Sends the caller's money to another player, as `/pay` does. |
| `economy_give_money` | `player`, `currency`, `amount` | Adds money. Also a reward: a plugin such as MCAchievement can run it for a player. |
| `economy_take_money` | `player`, `currency`, `amount` | Takes money; refused when they hold less. |
| `economy_set_money` | `player`, `currency`, `amount` | Sets the balance. |
| `economy_get_player_balances` | `player` | Every balance of that player. |
| `economy_create_currency` | `id`, `display_name`, `transferable`, `texture` | Creates a currency. It counts at once. |
| `economy_edit_currency` | the same | Changes the given values of a currency. |
| `economy_delete_currency` | `id` | Deletes a currency. Nobody can use it any more; the balances stay stored and come back when it is created again. |

Wallets belong to the player (account type `player`, the player UUID), exactly as for
`/balance`. An unknown currency code is answered with the list of known codes.

## MCAgents is optional

MCEconomy runs the same with or without MCAgents. When MCAgents 9.0.0 or newer is installed it
starts first and MCEconomy hands it the tools; otherwise MCEconomy logs one line and carries on.

## Permissions

Every tool has a permission node. MCAgents only offers a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and it checks the node again when the tool runs. The server caller is never
restricted.

| Tool | Node | Default |
|---|---|---|
| `economy_list_currencies` | `mcclauneck.mceconomy.tool.economy_list_currencies` | `true` |
| `economy_get_my_balances` | `mcclauneck.mceconomy.tool.economy_get_my_balances` | `true` |
| `economy_pay` | `mcclauneck.mceconomy.tool.economy_pay` | `true` |
| `economy_give_money` | `mcclauneck.mceconomy.tool.economy_give_money` | `op` |
| `economy_take_money` | `mcclauneck.mceconomy.tool.economy_take_money` | `op` |
| `economy_set_money` | `mcclauneck.mceconomy.tool.economy_set_money` | `op` |
| `economy_get_player_balances` | `mcclauneck.mceconomy.tool.economy_get_player_balances` | `op` |
| `economy_create_currency` | `mcclauneck.mceconomy.tool.economy_create_currency` | `op` |
| `economy_edit_currency` | `mcclauneck.mceconomy.tool.economy_edit_currency` | `op` |
| `economy_delete_currency` | `mcclauneck.mceconomy.tool.economy_delete_currency` | `op` |

`mcclauneck.mceconomy.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.

## Commands for operators

| Command | Node | Does |
|---|---|---|
| `/mceconomy give <player> <currency> <amount>` | `mcclauneck.mceconomy.command.give` | Adds money. |
| `/mceconomy take <player> <currency> <amount>` | `mcclauneck.mceconomy.command.take` | Takes money. |
| `/mceconomy set <player> <currency> <amount>` | `mcclauneck.mceconomy.command.set` | Sets the balance. |
| `/balance <player>` | `mcclauneck.mceconomy.command.balance.others` | Lists every balance of the player. |
