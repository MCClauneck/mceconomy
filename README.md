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
| [`bukkit`](bukkit) | `io.github.mcclauneck:mceconomy-bukkit` | The plugin itself: commands, GUI, events, listeners and configuration. |
| [`platforms/engine`](platforms/engine) | — | Bundles every module into the one jar servers install. |

Dependency direction: `api` ← `common` ← `bukkit` ← `engine`, and `api` ← `tools` ← `bukkit`.

## Building

The project uses the Gradle wrapper.

```bash
./gradlew build                          # build and test every module
./gradlew :platforms:engine:shadowJar    # only the universal jar
```

The jar is `platforms/engine/build/libs/MCEconomy-<version>.jar`. The same jar runs on SpigotMC,
PaperMC and Folia.

## Publishing

Only the three reusable libraries publish to GitHub Packages
(`https://maven.pkg.github.com/MCClauneck/mceconomy`):

```bash
./gradlew :api:publish
./gradlew :common:publish
./gradlew :bukkit:publish
```

`tools` and `platforms/engine` are not published.

## Accounts

Every wallet belongs to the player: account type `player` (`AccountTypes.PLAYER`) and the
player's UUID, created by `PlayerAccountListener` when the player joins. Since MCIdentity 5.0.0
a player has one character whatever profession they wear, so MCEconomy does not depend on
MCIdentity at all. The commands and AI tools resolve the account through `AccountSource`
(`api/host/AccountSource`), and the `(account_type, account_uuid)` pair stays the key, so other
plugins can add their own account types.

Account rows live in the shared `accounts` table (the `accounts` collection on MongoDB), the
same table MCMultiverse, MCRealm and the other account-keyed plugins use, and every wallet,
transaction and log row references it. See [`wiki/system.md`](wiki/system.md#storage).

## Developer API

Third-party plugins integrate with MCEconomy through the published `api`, `common`, and
`bukkit` libraries and the `MCEconomyProvider`. See the developer guide in
[`wiki/api.md`](wiki/api.md) for dependency setup, the provider method reference, and the
Bukkit events (including how to cancel giving money to a player).

## Commands

Both commands are available to every player by default, and both operate on the player's own
account:

| Command | Permission | Description |
| --- | --- | --- |
| `/balance` | `mcclauneck.mceconomy.command.balance` | Opens a paged GUI showing the account's balance for every currency, one custom head per currency (texture configurable per currency). The window sizes itself to the currencies on the page, growing one row for every nine currencies and padding leftover slots with a black glass pane. |
| `/pay <player> <currency> <amount>` | `mcclauneck.mceconomy.command.pay` | Pays another player's account. The transfer is atomic and fully logged (`send` and `receive` log rows plus a transaction receipt), and non-transferable currencies are rejected. |

### Permissions

Every node is declared in `plugin.yml`. MCEconomy has no administrative
command: neither command can touch another player's balance beyond the sender's own payment.

| Node | Default | Grants |
| --- | --- | --- |
| `mcclauneck.mceconomy.command.balance` | `true` | `/balance` — the sender's own balances. Revoke it to hide the GUI from a group. |
| `mcclauneck.mceconomy.command.pay` | `true` | `/pay` and its tab completion — paying from the sender's own account. Revoke it to stop a group from sending money. |
| `mcclauneck.mceconomy.*` | `op` | Every node above. |

## Configuration

The first start writes `plugins/MCEconomy/config.yml`. Set `enable: true` to activate
and choose a `database.type`. Currencies are configured as a section keyed by system code:

```yaml
currencies:
  coin:
    display_name: Coin
    transferable: true       # false locks the currency to the account that earned it
    texture: <base64>        # head texture shown in the /balance GUI (optional)
```

The legacy list format (`- coin,Coin,true`) is still accepted. The default config ships the four
base coins (`coin`, `copper`, `silver`, `gold`), the top-up currency `credit`, and two example
custom currencies (`point`, `token`). What each is for, why 100 coin is not 1 copper, and what
to think about before adding a currency of your own are in [`wiki/currencies.md`](wiki/currencies.md).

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

The nine modality keys (`text`, `image`, `video`, `speech`, `decisions`, `embeddings`,
`rerank`, `transcription`, `audio`) ship as `global`. Each is read on its own:
`global` resolves the same key from MCAgents (6.3.0 or later; an older MCAgents
resolves only the text model), and any other value is an OpenRouter model id. An
`agents.model` left over from an older `config.yml` is read as the text model.

The `agents` block picks the OpenRouter model and API key MCEconomy's agent work runs on.
`global` means "whatever MCAgents is configured with": MCEconomy reads `agents.model` and
`agents.token` from `plugins/MCAgents/config.yml` at runtime, through MCAgents'
`getAgentsModel()` and `getAgentsToken()` (MCAgents 6.2.0; an older MCAgents answers with its
provider's default model and server key). Any other value is used as written — an OpenRouter
model id such as `openrouter/free`, or an OpenRouter API key — so MCEconomy can run on its own
model or key while the rest of the server shares MCAgents'. Model ids are lower-cased, and a
blank or missing value counts as `global`. When a value is `global` and MCAgents is absent, it
resolves blank.

The resolved pair is exposed as `getAgentsModel()` and `getAgentsToken()` on
`AbstractMCEconomyPlugin`; the enable log names the model (or `global (MCAgents)`) and never
the key. MCEconomy's read-only AI tools are called by MCAgents on the player's behalf, so they
are not affected by this block.

## Versioning

Versions follow Semantic Versioning (`Major.Minor.Patch`, optionally `-{type}` such as
`1.0.0-beta`). `project-version` in [`gradle.properties`](gradle.properties) is the single
source of truth for every module.

## Requirements

- **Build tool:** the bundled Gradle wrapper (Gradle 9.5.0). No system Gradle required.
- **JDK:** a **Java 25** toolchain. Gradle auto-provisions it via the foojay resolver if it is
  not already installed; otherwise install a JDK 25 locally.
- **Minecraft server:** a SpigotMC, PaperMC, or Folia server on `api-version` `1.20` or newer.
  The single universal jar detects the server automatically, so the same jar runs on all three.
- **MCAgents (optional):** MCEconomy soft-depends on MCAgents to offer its read-only AI tools.
- **MCMultiverse and MCRealm (optional):** MCEconomy also soft-depends on both
  (`softdepend: [MCAgents, MCMultiverse, MCRealm]`), so it loads after them when they are
  installed and finds the shared `accounts` table they created. It calls no API of either and
  creates the table itself when neither is installed. It needs no other plugin.
- **Runtime libraries:** `plugin.yml` declares the database drivers the server
  downloads at runtime (`com.zaxxer:HikariCP`, `org.mongodb:mongodb-driver-sync`).
- **Credentials (GitHub Packages):** only **publishing** needs them — a token with the
  `write:packages` scope, resolved from `GITHUB_ACTOR`/`GITHUB_TOKEN`. Building, including
  the `bukkit` module, needs no credentials at all.

## Documentation

Detailed documentation lives in the [`wiki/`](wiki/) directory:

- [`wiki/requirements.md`](wiki/requirements.md) — functional and non functional requirements.
- [`wiki/api.md`](wiki/api.md) — developer API guide for third party plugins.
- [`wiki/environment.md`](wiki/environment.md) — build and publish environment variables and infrastructure examples.
- [`wiki/system.md`](wiki/system.md) — system architecture and runtime behavior.
- [`wiki/currencies.md`](wiki/currencies.md) — the base coins, credit, and what to plan before adding a currency.

## License

See [LICENSE](LICENSE).
