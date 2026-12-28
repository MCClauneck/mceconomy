# MCEconomy

**MCEconomy** is a multi-currency economy plugin for SpigotMC, PaperMC and Folia, shipped as one
universal jar. Other plugins build on its published libraries.

All modules share the group `io.github.mcclauneck` and one Semantic Version
(`Major.Minor.Patch`), defined once in [`gradle.properties`](gradle.properties).

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCClauneck](https://github.com/MCClauneck)
* **Repository:** [mceconomy](https://github.com/MCClauneck/mceconomy)

## Modules

| Module | Published as | Description |
| --- | --- | --- |
| [`api`](api) | `io.github.mcclauneck:mceconomy-api` | Contracts and immutable models. No server or database dependency. |
| [`common`](common) | `io.github.mcclauneck:mceconomy-common` | The central `MCEconomyProvider` and the SQLite, MySQL, PostgreSQL, MongoDB and central server backends. |
| [`tools`](tools) | — | Read-only MCAgents AI tools for players' own balances; see [`wiki/agent-tools.md`](wiki/agent-tools.md). |
| [`bukkit`](bukkit) | `io.github.mcclauneck:mceconomy-bukkit` | The plugin itself: commands, GUI, events, listeners and configuration. Holds `plugin.yml` and `settings.yml`, and builds the server jar. |

Dependency direction: `api` ← `common` ← `bukkit`, and `api` ← `tools` ← `bukkit`.

## Building

The project uses the Gradle wrapper.

```bash
./gradlew build                          # build and test every module
./gradlew :bukkit:shadowJar    # only the universal jar
```

The jar is `build/libs/MCEconomy-<version>.jar`. The same jar runs on SpigotMC,
PaperMC and Folia.

## Publishing

Only the three reusable libraries publish to GitHub Packages
(`https://maven.pkg.github.com/MCClauneck/mceconomy`):

```bash
./gradlew :api:publish
./gradlew :common:publish
./gradlew :bukkit:publish
```

`tools` is not published.

## Accounts

Every wallet belongs to the player: account type `player` (`AccountTypes.PLAYER`) and the
player's UUID, created by `PlayerAccountListener` when the player joins. Since MCIdentity 5.0.0
a player has one character whatever profession they wear, so MCEconomy does not depend on
MCIdentity at all. The `(account_type, account_uuid)` pair stays the key, so other
plugins can add their own account types.

Account rows live in the shared `accounts` table (the `accounts` collection on MongoDB), the
same table MCMultiverse, MCRealm and the other account-keyed plugins use, and every wallet,
transaction and log row references it. See [`wiki/system.md`](wiki/system.md#storage).

## Developer API

Third-party plugins integrate with MCEconomy through the published `api`, `common`, and
`bukkit` libraries. `MCEconomyProvider`, loaded from Bukkit's services manager, is the whole API. See the developer guide in
[`wiki/api.md`](wiki/api.md) for dependency setup, the provider method reference, and the
Bukkit events (including how to cancel giving money to a player).

## Skills

[`skills/`](skills/) holds one self-contained guide per job another plugin has with MCEconomy, such as
[charging a player](skills/mceconomy-charge-player/SKILL.md). Skills for changing this repository are in
[`.agents/skills/`](.agents/skills/).

## Commands

`/balance` and `/pay` are available to every player by default, and both operate on the
player's own account:

| Command | Permission | Description |
| --- | --- | --- |
| `/balance` | `mcclauneck.mceconomy.command.balance` | Opens a paged GUI showing the account's balance for every currency, one custom head per currency (texture configurable per currency). The window sizes itself to the currencies on the page, growing one row for every nine currencies and padding leftover slots with a black glass pane. |
| `/pay <player> <currency> <amount>` | `mcclauneck.mceconomy.command.pay` | Pays another player's account. The transfer is atomic and fully logged (`send` and `receive` log rows plus a transaction receipt), and non-transferable currencies are rejected. |
| `/mceconomy version check` | `mcclauneck.mceconomy.command.version` | Checks for a newer version, see [Version check](#version-check). |

### Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/mceconomy ask <text>` | `mcclauneck.mceconomy.command.ask` | Asks the AI one question or gives it one task. |
| `/mceconomy chat [text]` | `mcclauneck.mceconomy.command.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Everyone has both permissions.
Changing settings also needs `mcclauneck.mceconomy.command.settings`, which operators have.

### Event and audit log

MCEconomy writes what happens to the log of MCLibs. `/mceconomy log events` shows it, and `/mceconomy log audit` shows who changed what.
Both need `mcclauneck.mceconomy.command.log`, which operators have. Whoever has it can also ask the AI, with `/mceconomy ask`.

| Entry | Log | What it says |
| --- | --- | --- |
| `balance.changed` | audit | A balance went up or down: the scope, the currency, the amount, the new balance and what it was for. A transfer writes one entry for each of the two players. |
| `transaction.noted` | audit | A plugin noted a transaction without moving money. |
| `currency.saved` | audit | A currency was created or changed. |
| `account.created` | event | A player got a wallet. |

Every use of a command, every menu a player opens, every use of an AI tool, each changed setting, failed and slow
database calls, warnings, the start and the stop are written too. The log never holds chat, passwords, tokens, keys,
addresses, coordinates or items. [The log of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/logs.md)
explains the filters and how long entries are kept.

### Permissions

Every node is declared in `plugin.yml`. MCEconomy has no administrative
command: no command can touch another player's balance beyond the sender's own payment.

| Node | Default | Grants |
| --- | --- | --- |
| `mcclauneck.mceconomy.command.balance` | `true` | `/balance` — the sender's own balances. Revoke it to hide the GUI from a group. |
| `mcclauneck.mceconomy.command.pay` | `true` | `/pay` and its tab completion — paying from the sender's own account. Revoke it to stop a group from sending money. |
| `mcclauneck.mceconomy.command.version` | `op` | `/mceconomy version check`. |
| `mcclauneck.mceconomy.*` | `op` | Every node above. |

### Version check

`/mceconomy version check` compares the running version with the newest `v{version}` tag of
[MCClauneck/mceconomy](https://github.com/MCClauneck/mceconomy) and tells you the result. The plugin does the same
once after every server start, and writes the result to the server log. A `/reload` does not
repeat it. The command needs `mcclauneck.mceconomy.command.version`, which operators have by default.

## Configuration

MCEconomy has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCEconomy runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/mceconomy chat` or `/mceconomy ask <text>`, such as "add a currency named gems". This needs MCAgents and
  MCAgentsChat, and the node `mcclauneck.mceconomy.command.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCEconomy <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCEconomy` shows every setting. A password, token or key is set with `/mclibs settings secret MCEconomy <setting>`: you type it
  after the command, when you are asked. This needs MCLibs 0.14.0 or newer, which ignores a `config.yml` in the folder of a plugin.

A change counts after a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database that MCEconomy supports, MCEconomy keeps its data there too. Set `database.type` only when MCEconomy should use
another one.

Currencies are configured as a section keyed by system code:

```yaml
currencies:
  coin:
    display_name: Coin
    transferable: true       # false locks the currency to the account that earned it
    texture: <base64>        # head texture shown in the /balance GUI (optional)
```

The defaults have the four base coins (`coin`, `copper`, `silver`, `gold`), the top-up
currency `credit`, and two example custom currencies (`point`, `token`). What each is for, why
100 coin is not 1 copper, and what to think about before adding a currency of your own are in [`wiki/currencies.md`](wiki/currencies.md).

### AI agent model and key

```yaml
agents:
  token: global
  text: global
  image: global
  video: global
  speech: global
  decisions: global
  embeddings: global
  rerank: global
  transcription: global
  audio: global
```

`token` is an API key, and the other nine keys each name a model of OpenRouter, or `{provider}:{model}` for another provider
of MCAgents. `global`,
the value of every key by default, means "whatever MCAgents is configured with" and needs MCAgents
9.0.0 or newer. Any other value is used as written. The resolved pair is exposed as
`getAgentsModel()` and `getAgentsToken()` on `MCEconomyProvider`; the key is never logged. The AI
tools run inside MCAgents, so this block does not affect them.

## Versioning

Versions follow Semantic Versioning (`Major.Minor.Patch`, optionally `-{type}` such as
`1.0.0-beta`). `project-version` in [`gradle.properties`](gradle.properties) is the single
source of truth for every module.

## Requirements

- **Build tool:** the bundled Gradle wrapper (Gradle 9.9.4). No system Gradle required.
- **JDK:** a **Java 25** toolchain. Gradle auto-provisions it via the foojay resolver if it is
  not already installed; otherwise install a JDK 25 locally.
- **Minecraft server:** a SpigotMC, PaperMC, or Folia server on `api-version` `1.20` or newer.
  The single universal jar detects the server automatically, so the same jar runs on all three.
- **[MCLibs](https://github.com/MCEngine/mclibs):** 0.14.0 or newer, required.
- **MCAgents (optional):** 9.0.0 or newer, for the read-only AI tools and `global` agent settings.
- **MCMultiverse and MCRealm (optional):** MCEconomy also soft-depends on both
  (`softdepend: [MCAgents, MCMultiverse, MCRealm]`), so it loads after them when they are
  installed and finds the shared `accounts` table they created. It calls no API of either and
  creates the table itself when neither is installed.
- **Runtime libraries:** MCLibs brings HikariCP and the SQLite, MySQL, PostgreSQL and MongoDB
  drivers.
- **Credentials (GitHub Packages):** `GITHUB_ACTOR` and `GITHUB_TOKEN`, with the `read:packages`
  scope to build and `write:packages` to publish.

## Documentation

Detailed documentation lives in the [`wiki/`](wiki/) directory:

- [`wiki/requirements.md`](wiki/requirements.md) — functional and non functional requirements.
- [`wiki/api.md`](wiki/api.md) — developer API guide for third party plugins.
- [`wiki/environment.md`](wiki/environment.md) — build and publish environment variables and infrastructure examples.
- [`wiki/system.md`](wiki/system.md) — system architecture and runtime behavior.
- [`wiki/currencies.md`](wiki/currencies.md) — the base coins, credit, and what to plan before adding a currency.

## License

MCEconomy is open core. You may use, change and sell it under the
[MCClauneck Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCClauneck/mceconomy>.
[Read what this means](https://mcengine.github.io/license/).
