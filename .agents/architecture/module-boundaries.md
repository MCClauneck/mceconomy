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
updated: 2026-12-24
---

# Module Boundaries

The Gradle modules form a one-way dependency chain from `api` up to `platforms/engine`. Never reverse it.

## Dependency Direction

```text
api  <-  common  <-  bukkit  <-  platforms/engine
api  <-  tools   <-  bukkit
```

The chain above is declared by the convention plugin and in `common/build.gradle` and `tools/build.gradle`.

## Rules and Invariants

- `api` is pure Java: contracts and immutable models, no platform or database type.
- `common` holds the provider, currencies, ledger and storage backends. It depends on `api` only.
- `tools` holds the MCAgents AI tools in pure Java. It depends on `api` only. See [[mcagents-tools]].
- `bukkit` holds commands, GUI, events, config and the entry point. It compiles against `spigot-api`.
- `platforms/engine` holds only `plugin.yml`, `config.yml` and a test of `plugin.yml`. Put code in `bukkit` or `common`.
- Shared code comes from MCLibs, `compileOnly`, never copied or shaded: [[0006-shared-code-from-mclibs]].

- `MCEconomyProvider` is an API file: each function has at most one guard and one delegation, and `MCEconomyProviderApiFileTest` fails on loops, streams, locks, threads and a static instance. See [[0008-one-api-file]].

^module-rules

## Published Contract

`api`, `common` and `bukkit` are published libraries that other plugins compile or bind against. A change to a public type in them is a contract change. Publishing details: [[gradle-build]]. Consumers: [[runtime-integrations]].

## What Must Not Be Introduced

- A compile-time dependency on MCAgents, MCMultiverse or MCRealm. See [[0006-shared-code-from-mclibs]].
- A second definition of the shared `accounts` table. See [[storage-schema]].
- An `INDEX.md`, anywhere.

^forbidden-additions

## Related

- [[repository-map|Repository Map]]: what each module contains.
- [[gradle-build|Gradle Build]]: how the modules are built, shaded and published.
