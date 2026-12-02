---
name: Repository Rules
description: The mceconomy module boundaries and the things that must never be introduced into this repository
---

# Repository Rules

## Module boundaries

Dependency direction is one-way and never reversed:

```
api  <-  common  <-  bukkit  <-  platforms/{spigotmc,papermc,foliamc}  <-  platforms/engine
api  <-  tools   <-  bukkit
```

* `api` is pure Java: contracts and immutable models, no platform or database
  type.
* `common` holds the provider, currencies, ledger and storage backends. It
  depends on `api` only.
* `tools` holds the MCAgents AI tools in pure Java. It depends on `api` only.
* `bukkit` holds commands, GUI, events, config and bridges. It compiles against
  `spigot-api`.
* `platforms/*` are thin entry points and the scheduler binding. Logic belongs
  in `bukkit` or `common`.

## Published contract

`api`, `common` and `bukkit` are published libraries that other plugins
compile or bind against. A change to a public type in them is a contract change;
see [`gradle-build.md`](gradle-build.md).

## What must not be introduced

* A compile-time dependency on MCAgents, MCMultiverse or MCRealm.
* A second definition of the shared `accounts` table; see
  [`storage-schema.md`](storage-schema.md).
* An `INDEX.md`, anywhere.
