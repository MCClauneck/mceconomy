# Changelog — 3.1.0

**Released:** 2026-12-24

A release for developers of other plugins. No function of the published libraries was removed or changed.

## Added

- A description of every function of `MCEconomyProvider` in its own Javadoc.
- Skills under `skills/` that show another plugin how to use MCEconomy, one for each job.

## Changed

- `MCEconomyProvider` refuses a `null` database when it is created.
- MCEconomy unregisters the provider from the services manager before it closes the storage.
