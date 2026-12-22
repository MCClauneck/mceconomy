# Requirements

This document lists the functional and non functional requirements of MCEconomy. It is a
plugin extension for the Bukkit family of Minecraft servers, not a standalone application.

## Runtime requirements

- A **Java 25** runtime on the server that runs the plugin.
- A **SpigotMC**, **PaperMC**, or **Folia** server on `api-version` `1.20` or newer. The
  same jar runs on all three.
- The **MCLibs** plugin, 0.1.0 or newer.
- **MCAgents** 7.0.0 or newer, only for the AI tools and `global` agent settings.
- Runtime database drivers, declared in `plugin.yml` and downloaded by the server
  (HikariCP and the SQLite, MySQL, PostgreSQL and MongoDB drivers).
- A database backend. **SQLite** is the default and needs no external service. **MySQL**,
  **PostgreSQL**, **MongoDB**, and the **central** backend are used only when selected.
  MongoDB must run as a replica set; one member is enough.

## Build requirements

- The bundled **Gradle wrapper** (Gradle 9.5.0). No system Gradle is required.
- A **Java 25** toolchain. Gradle auto provisions it through the foojay resolver when it is not
  already installed.
- **GitHub Packages credentials**, to resolve the MCLibs libraries and to publish. See
  [`environment.md`](environment.md).

## Functional requirements

- **Per player accounts.** Economy data is bound to the player UUID with account type
  `player` (`AccountTypes.PLAYER`). Each player keeps one set of wallets and transaction logs,
  whichever MCIdentity profession they wear. Joining ensures the account exists.
- **Balance queries.** The `/balance` command opens a paged GUI, one custom head per currency,
  behind `mcclauneck.mceconomy.command.balance` (default `true`). The inventory sizes itself to
  the currencies on the page (one row for every nine currencies) and pads leftover slots, and
  the navigation row when a second page exists, with a black glass pane.
- **Transfers.** The `/pay <player> <currency> <amount>` command pays another player's account,
  behind `mcclauneck.mceconomy.command.pay` (default `true`). The transfer is atomic
  on every backend except `central` and fully logged (`send` and `receive` rows plus a transaction receipt). Non transferable
  currencies are rejected.
- **Currency model.** Currencies are configured in `config.yml`, keyed by system code,
  each with a display name, a transferable flag, and an optional head texture. In the shipped
  configuration point, credit, and token are non transferable.
- **Balance operations.** The provider adds, removes, and sets balances, rejecting negative
  amounts and insufficient funds, and logs every change. A balance change and its log rows are
  written together or not at all, also when several servers share one database.

## Non functional requirements

- **Multi platform.** One shared implementation targets SpigotMC, PaperMC, and Folia. The
  build produces one universal jar; only `api`, `common`, and `bukkit` publish as libraries.
- **Single source of truth for versions.** `project-version` in
  [`gradle.properties`](../gradle.properties) defines one Semantic Version for every module.
- **Thread safety.** Inventory and player operations run on the thread that owns the player (the
  main thread on Spigot and Paper, the region thread on Folia) through the MCLibs scheduler.
- **Auditability.** Every balance change writes log rows so transactions can be reconstructed.
- **Extensibility.** The published libraries and the `MCEconomyProvider`, plus Bukkit events,
  let third party plugins integrate. See [`api.md`](api.md).
