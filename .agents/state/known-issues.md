---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mceconomy repository.
tags:
  - agents/state
updated: 2026-12-04
---

# Known Issues

## Stale Published Coordinates in Human Docs ^stale-coordinates

- **Where:** `README.md` (Modules table), the header comment in `settings.gradle`.
- **Symptom:** they name `io.github.mcclauneck:api`, `:common`, `:bukkit`, while the convention plugin publishes `mceconomy-api`, `mceconomy-common`, `mceconomy-bukkit` (comments in each module `build.gradle`, and [[2026-11-08-gradle-plugin-adoption]]).
- **Workaround:** trust [[gradle-build]] for the artifactIds.
- **Evidence:** `README.md`, `settings.gradle`, `api/build.gradle`.

## exportJar Cleanup Never Matches the Jar Name ^export-jar-cleanup

- **Where:** `exportJar` in `platforms/engine/build.gradle`.
- **Symptom:** old jars in `ENGINE_PLUGIN_JAR_PATH` are deleted only when their name starts with `rootProject.name` (`mceconomy`), but the jar is named `MCEconomy-{version}.jar` and `startsWith` is case-sensitive, so older versions are not removed.
- **Workaround:** remove older `MCEconomy-*.jar` files from that directory by hand.
- **Evidence:** `platforms/engine/build.gradle` (`projectName = rootProject.name`, `base.archivesName = "MCEconomy"`), `settings.gradle` (`rootProject.name = 'mceconomy'`).
