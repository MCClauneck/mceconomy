---
name: add-command
description: Adds a player command declared in every plugin.yml and wired by CommandRegistrar, guarded by its own permission node. Use when a new slash command is needed.
metadata:
  tags: agents/skill area/commands
  related: "repository-map build-and-test"
  updated: "2026-12-14"
---

# Add a Command

Outcome: a new command registered on every platform, guarded by a namespaced permission node.

## When to Use

- A new player command is needed in `bukkit/src/main/java/io/github/mcclauneck/mceconomy/bukkit/commands/`.

## Prerequisites

- Commands are declared in each `plugin.yml`, so the server registers them before `CommandRegistrar` sets their executors.

## Steps

1. Add the permission node as a constant in `bukkit/.../bukkit/commands/CommandPermissions.java`.
2. Create `bukkit/.../bukkit/commands/{Name}Command.java` implementing `CommandExecutor`, like `BalanceCommand` and `PayCommand`: check the node with `sender.hasPermission(...)` first, act on the sender's own player account through `AccountSource`, and keep database work asynchronous through `MCEconomyProvider`. Add a `TabCompleter` alongside it when the command takes arguments, like `PayTabCompleter`.
3. In `CommandRegistrar.register`, look the command up with `plugin.getCommand("{name}")` and set its executor and tab completer.
4. Declare it in all four `plugin.yml` files under `platforms/{spigotmc,papermc,foliamc,engine}/src/main/resources/`: a `commands:` entry with description, usage and permission; a `permissions:` entry with description and default; and a child line under `mcclauneck.mceconomy.*`.
5. Add rows to the command table and the permission table in `README.md`.

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md); it must pass.
- Grep the four `plugin.yml` files for the new node; it must appear in each.

## Related

- [[module-boundaries|Module Boundaries]]: commands belong in `bukkit`, never in `platforms/*`.
