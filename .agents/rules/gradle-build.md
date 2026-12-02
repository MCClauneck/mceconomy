---
name: Gradle Build
description: How the mceconomy Gradle build is arranged, covering the convention plugin, the published libraries, shading, and the jar export
---

# Gradle Build

## The convention plugin

The root `build.gradle` applies `io.github.mcengine.build-logic` and sets only
`mcengineBuild { pomUrl = ... }`. The plugin supplies group and version from
`gradle.properties`, Maven Central, the Java 25 toolchain, UTF-8, Shadow, and
GitHub Packages publishing. `settings.gradle` resolves it from
`https://maven.pkg.github.com/MCEngine/gradle-plugin` with `GITHUB_ACTOR` and
`GITHUB_TOKEN`. Do not repeat those settings in a module.

## Published libraries

| Module | Plugin | Artifact | `archivesName` |
|---|---|---|---|
| `api` | `java-library` + `maven-publish` | `io.github.mcclauneck:api` | `MCEconomyApi` |
| `common` | `java` + `maven-publish` | `io.github.mcclauneck:common` | `MCEconomyCommon` |
| `bukkit` | `java-library` + `maven-publish` | `io.github.mcclauneck:bukkit` | `MCEconomyBukkit` |

The Gradle project names are the Maven artifactIds. Do not rename a module.
`tools` (`MCEconomyTools`) and the platform modules are never published.

## Shading and the distributed jar

* Platform modules (`MCEconomySpigotMC`, `MCEconomyPaperMC`, `MCEconomyFoliaMC`)
  reference the shared modules `compileOnly` and build thin shadow jars.
* `platforms/engine` (`MCEconomy`) shades `api`, `common`, `bukkit`, `tools`
  and the three platform modules into the universal jar. It compiles against
  `folia-api` as its only server API, because `spigot-api`, `paper-api` and `folia-api` cannot
  share a classpath.
* `exportJar` copies the engine jar into the root `build/` directory and, when
  `ENGINE_PLUGIN_JAR_PATH` is set, into that directory too.
* The configuration cache is on (`gradle.properties`). Task actions capture
  values at configuration time and never close over the `Project`.
