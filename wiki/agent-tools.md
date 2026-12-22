# MCAgents AI Tools

MCEconomy ships two read-only AI tools for the **MCAgents** plugin. When MCAgents is installed,
a player can ask the in-game AI about their own money ("how many coins do I have?") and the AI
answers by calling these tools.

## Who can use them

Any normal player — no permission node and no OP is needed, because the tools are read-only and
only ever report the calling player's own data. They fail closed: when the caller is not an online,
in-game player (for example the console or a server-side call), the tool answers
`Error: ... only available to an in-game player.` and reads nothing. No tool takes a player name,
so a player can never read another player's wallet, and no tool changes any balance.

## The tools

All tools are filed under the MCAgents category `economy`.

| Tool | Arguments | Returns |
| --- | --- | --- |
| `economy_get_my_balances` | `currency` (optional): a currency code such as `coin` | The balances held by the player's own account, one line per currency (`Coin (coin): 1,234`), or only the requested currency. Same wallets and order as `/balance`. |
| `economy_list_currencies` | none | Every currency on the server: its code, display name, and whether it can be sent with `/pay`. |

Wallets belong to the player (account type `player`, the player UUID), exactly as for
`/balance`. An unknown currency code is answered with the list of known codes.

## MCAgents is optional

MCEconomy runs the same with or without MCAgents. When MCAgents 7.0.0 or newer is installed it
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

`mcclauneck.mceconomy.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.
