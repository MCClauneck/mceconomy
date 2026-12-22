---
name: Gradle Build
description: How the mceconomy Gradle build is arranged, covering the MCEngine convention plugin, the published libraries, and the distributed jar.
tags:
  - agents/domain
  - area/build
related:
  - "[[module-boundaries]]"
  - "[Build and Test](../skills/build-and-test/SKILL.md)"
  - "[[0002-adopt-mcengine-convention-plugin]]"
source-paths:
  - build.gradle
  - settings.gradle
  - gradle.properties
  - common/build.gradle
  - tools/build.gradle
updated: 2026-12-22
---

# Gradle Build

The convention plugin supplies almost everything; a module has a `build.gradle` only when it adds something. Commands live in [Build and Test](../skills/build-and-test/SKILL.md).

## The Convention Plugin

- The root `build.gradle` applies `io.github.mcengine.build-logic` `0.3.0` from the Gradle Plugin Portal and sets `pluginName = 'MCEconomy'` and `packageRepositories = ['MCEngine/plugin-libs']`, which adds the GitHub Packages registry of MCLibs.
- The plugin supplies group and version from `gradle.properties`, the repositories, the Java 25 toolchain, UTF-8, JUnit Jupiter, the server APIs, the dependencies of `bukkit` and `platforms/engine` on the other modules, Shadow, and GitHub Packages publishing.
- Do not repeat its settings in a module.
- Every module that uses MCLibs declares `io.github.mcengine:plugin-libs-*` as `compileOnly`: [[0006-shared-code-from-mclibs]].

## Published Libraries

- `api`, `common` and `bukkit` publish as `io.github.mcclauneck:mceconomy-{module}`. `tools` and `platforms/engine` are never published.
- `common` declares `api project(':api')`, so a consumer of `common` or `bukkit` gets the modules below it.
- Do not rename a module: the project name is part of the artifactId.

## The Distributed Jar

`platforms/engine` bundles `api`, `common`, `tools` and `bukkit` into `platforms/engine/build/libs/MCEconomy-{version}.jar`. It holds `plugin.yml`, where `${name}` and `${version}` are filled in, and `config.yml`. A literal `$` in `plugin.yml` is written `\$`.

## Configuration Cache

`gradle.properties` enables `org.gradle.configuration-cache`, `org.gradle.parallel` and `org.gradle.caching`. ^config-cache-rule

## Related

- [[module-boundaries|Module Boundaries]]: dependency direction between modules.
- [[release-workflows|Release Workflows]]: how CI publishes the libraries.
