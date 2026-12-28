---
name: Command Visibility
description: Players are told only about the commands they may use.
tags:
  - agents/history
date: 2026-12-28
---

# Command Visibility

The owner reported that the plugins told players about operator commands. Bukkit prints the `usage` of `plugin.yml` to
everyone, whatever they may do, and sends a command without a `permission` to every client.

- The server no longer prints the operator commands of MCEconomy to every player: the usage line of `/mceconomy` only points to `/mceconomy help`, which lists what the reader may use.

## Tests

- `CommandVisibilityTest` fails when a command has no declared node or its `usage` names subcommands.

## Verification

- `./gradlew build` passed on 2026-12-28. Not run on a live server.
