---
name: add-command
description: Adds a player command declared in plugin.yml and wired by CommandRegistrar, guarded by its own permission node. Use when a new slash command is needed.
metadata:
  tags: agents/skill area/commands
  related: "repository-map"
  updated: "2026-12-24"
---

# Add a Command

Outcome: a new command registered on every platform, guarded by a namespaced permission node.

## When to Use

- A new player command is needed in `bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/commands/`.

## Prerequisites

- Commands are declared in `plugin.yml`, so the server registers them before `CommandRegistrar` sets their executors.

## Steps

1. Add the permission node as a constant in `bukkit/.../bukkit/commands/CommandPermissions.java`.
2. Create `bukkit/.../bukkit/commands/{Name}Command.java` implementing `CommandExecutor`, like `BalanceCommand` and `PayCommand`: check the node with `sender.hasPermission(...)` first, act on the sender's own account (`AccountTypes.PLAYER` and the player UUID), and reach money only through `MCEconomyProvider` (given to the constructor), and keep its futures asynchronous. The provider fires no Bukkit event, so fire `EconomyTransactionEvent` before a change and `EconomyWalletUpdateEvent` off the server thread after it, as `PayCommand` does. Add a `TabCompleter` alongside it when the command takes arguments, like `PayTabCompleter`.
3. In `CommandRegistrar.register`, look the command up with `plugin.getCommand("{name}")` and set its executor and tab completer.
4. Declare it in `bukkit/src/main/resources/plugin.yml`: a `commands:` entry with description, usage and permission (the server prints the usage to everyone, so it names no subcommand); a `permissions:` entry with description and default; and a child line under `mcclauneck.mceconomy.*`.
5. Add rows to the command table and the permission table in `README.md`.

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (a token with `read:packages`), because the MCLibs libraries come from GitHub Packages.
- Add the node to `PluginDescriptorTest` in `bukkit`.

## Related

- Commands belong in `bukkit`, never in `bukkit` ([[module-boundaries|Module Boundaries]]).
