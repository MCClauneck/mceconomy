---
name: Module Boundaries
description: The one-way dependency direction between the mceconomy Gradle modules, the published library contract, and what must never be introduced.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[repository-map]]"
  - "[[gradle-build]]"
  - "[[storage-schema]]"
source-paths:
  - settings.gradle
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
updated: 2026-12-04
---

# Module Boundaries

The Gradle modules form a one-way dependency chain from `api` up to `platforms/engine`. Never reverse it.

## Dependency Direction

```text
api  <-  common  <-  bukkit  <-  platforms/{spigotmc,papermc,foliamc}  <-  platforms/engine
api  <-  tools   <-  bukkit
```

The chain above is declared through `project(':...')` references in each module's `build.gradle`.

## Rules and Invariants

- `api` is pure Java: contracts and immutable models, no platform or database type.
- `common` holds the provider, currencies, ledger and storage backends. It depends on `api` only.
- `tools` holds the MCAgents AI tools in pure Java. It depends on `api` only. See [[mcagents-tools]].
- `bukkit` holds commands, GUI, events, config and bridges. It compiles against `spigot-api`.
- `platforms/*` are thin entry points and the scheduler binding. Put logic in `bukkit` or `common`.

^module-rules

## Published Contract

`api`, `common` and `bukkit` are published libraries that other plugins compile or bind against. A change to a public type in them is a contract change. Publishing details: [[gradle-build]]. Consumers: [[runtime-integrations]].

## What Must Not Be Introduced

- A compile-time dependency on MCAgents, MCMultiverse or MCRealm. See [[0005-bind-mcagents-by-reflection]].
- A second definition of the shared `accounts` table. See [[storage-schema]].
- An `INDEX.md`, anywhere.

^forbidden-additions

## Related

- [[repository-map|Repository Map]]: what each module contains.
- [[gradle-build|Gradle Build]]: how the modules are built, shaded and published.
