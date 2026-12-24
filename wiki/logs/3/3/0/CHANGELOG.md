# Changelog: 3.3.0

**Released:** 2026-12-24

MCEconomy can tell you when a newer version exists.

## Added

- `/mceconomy version check` tells you whether a newer version of MCEconomy exists. It needs
  `mcclauneck.mceconomy.command.version`, which operators have by default.
- MCEconomy makes the same check once after every server start and writes the result to the
  server log.

## Changed

- Needs MCLibs 0.5.0 or newer.
- For developers: `getAgentsSettings`, `getAgentsModel` and `getAgentsToken` moved from
  `MCEconomyPlugin` to `MCEconomyProvider`, which the services manager gives.
- For developers: `MCEconomyPlugin#getProvider` is removed. Take `MCEconomyProvider` from the
  services manager.

## Upgrading

Update MCLibs to 0.5.0 or newer together with MCEconomy, then restart. Data and existing commands
and permissions did not change. `config.yml` did not change.
