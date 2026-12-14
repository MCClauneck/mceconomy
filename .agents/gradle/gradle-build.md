---
name: Gradle Build
description: How the mceconomy Gradle build is arranged, covering the MCEngine convention plugin, the published libraries, shading, the jar export, and the build environment variables.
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
  - api/build.gradle
  - common/build.gradle
  - bukkit/build.gradle
  - tools/build.gradle
  - platforms/
updated: 2026-12-04
---

# Gradle Build

The root build applies the shared MCEngine convention plugin; each module adds only what differs. Commands to run the build live in [Build and Test](../skills/build-and-test/SKILL.md).

## The Convention Plugin

- The root `build.gradle` applies `io.github.mcengine.build-logic` version `0.1.0` and sets only `mcengineBuild { pomUrl = 'https://mcclauneck.github.io/website' }`.
- The plugin supplies group and version from `gradle.properties` (`project-group`, `project-version`), Maven Central, the Java 25 toolchain, UTF-8, Shadow, and GitHub Packages publishing.
- `settings.gradle` resolves the plugin from `https://maven.pkg.github.com/MCEngine/gradle-plugin` with `GITHUB_ACTOR` and `GITHUB_TOKEN`, and applies `org.gradle.toolchains.foojay-resolver-convention` `1.0.0`.
- Do not repeat convention-plugin settings in a module. Do not name a Shadow version in a module.

## Published Libraries

| Module | Plugins | artifactId | `archivesName` |
|--------|---------|------------|----------------|
| `api` | `java-library`, `maven-publish` | `mceconomy-api` | `MCEconomyApi` |
| `common` | `java`, `maven-publish` | `mceconomy-common` | `MCEconomyCommon` |
| `bukkit` | `java-library`, `maven-publish` | `mceconomy-bukkit` | `MCEconomyBukkit` |

- Group: `io.github.mcclauneck`. Each library declares its own `mavenJava` publication; the convention plugin turns the Gradle project name into the `mceconomy-{module}` artifactId (comments in each module `build.gradle`).
- Do not rename a module: the project name is part of the artifactId.
- `tools` (`MCEconomyTools`) and the platform modules are never published.

## Shading and the Distributed Jar

- Platform modules (`MCEconomySpigotMC`, `MCEconomyPaperMC`, `MCEconomyFoliaMC`) reference the shared modules `compileOnly`, disable `jar`, and build thin shadow jars.
- `platforms/engine` (`MCEconomy`) shades `api`, `common`, `bukkit`, `tools` and the three platform modules into the universal jar. It compiles against `dev.folia:folia-api` only, because `spigot-api`, `paper-api` and `folia-api` declare the same capability and cannot share a classpath.
- The engine keeps only its own `plugin.yml` and expands `version`, `group` and `name` into it.
- `exportJar` (finalizes `build`) copies the engine jar into the root `build/` directory and, when `ENGINE_PLUGIN_JAR_PATH` names an existing directory, deletes `.jar` files there whose name starts with `rootProject.name` (`mceconomy`, case-sensitive) and copies the jar in. See [[known-issues#^export-jar-cleanup]].

## Configuration Cache

`gradle.properties` enables `org.gradle.configuration-cache`, `org.gradle.parallel` and `org.gradle.caching`. Task actions capture values at configuration time and never close over the `Project`. ^config-cache-rule

## Environment Variables

| Variable | Used for |
|----------|----------|
| `GITHUB_ACTOR`, `GITHUB_TOKEN` | Resolving the convention plugin and publishing to GitHub Packages. |
| `ENGINE_PLUGIN_JAR_PATH` | Optional. `exportJar` also copies the jar into that directory. |

Human-facing details: `wiki/environment.md`.

## Related

- [[module-boundaries|Module Boundaries]]: dependency direction between modules.
- [[release-workflows|Release Workflows]]: how CI publishes the libraries.
