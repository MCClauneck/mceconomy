---
name: Add a Command
description: Steps for adding a player command declared in plugin.yml and wired by CommandRegistrar with its own permission node
---

# Add a Command

Commands live in `bukkit/.../bukkit/commands/` and are declared in each
`plugin.yml`, so the server registers them before `CommandRegistrar` sets their
executors.

## Steps

1. **Add the permission node.** Add a constant to `CommandPermissions`.
2. **Write the executor.** Create `{Name}Command.java` implementing
   `CommandExecutor`, like `BalanceCommand` and `PayCommand`: check the node with
   `sender.hasPermission(...)` first, act on the sender's own player account
   through `AccountSource`, and keep database work asynchronous through
   `MCEconomyProvider`. Add a `TabCompleter` alongside it when the command takes
   arguments, like `PayTabCompleter`.
3. **Wire it.** In `CommandRegistrar.register`, look the command up with
   `plugin.getCommand("{name}")` and set its executor and tab completer.
4. **Declare it in all four `plugin.yml` files** under
   `platforms/{spigotmc,papermc,foliamc,engine}/src/main/resources/`: a
   `commands:` entry with description, usage and permission, a `permissions:`
   entry with description and default, and a child line under
   `mcclauneck.mceconomy.*`.
5. **Document it.** Add rows to the command table and the permission table in
   `README.md`.
6. **Verify.** Run `./gradlew build`.
