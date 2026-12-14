---
name: build-and-test
description: Builds every mceconomy module, runs the JUnit suites, and produces or exports the universal plugin jar. Use after any code or resource change and before opening a pull request.
metadata:
  tags: agents/skill area/build
  related: "gradle-build"
  updated: "2026-12-14"
---

# Build and Test

Outcome: all modules compile, the tests in `common`, `tools` and `bukkit` pass, and `MCEconomy-{version}.jar` is produced.

## When to Use

- After changing any source, resource, `plugin.yml` or build file.

## Prerequisites

- A JDK the Gradle wrapper can run; the convention plugin requests the Java 25 toolchain, which the foojay resolver downloads when missing.
- `GITHUB_ACTOR` and `GITHUB_TOKEN` set, so `settings.gradle` can resolve `io.github.mcengine.build-logic` from GitHub Packages ([[gradle-build]]).

## Steps

1. Build every module and run the tests (also runs `exportJar`):
   ```bash
   ./gradlew build
   ```
2. Produce only the shaded universal jar:
   ```bash
   ./gradlew :platforms:engine:shadowJar
   ```
3. Copy the jar to the root `build/` directory, and to `ENGINE_PLUGIN_JAR_PATH` when set:
   ```bash
   ./gradlew :platforms:engine:exportJar
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`.
- `build/MCEconomy-{version}.jar` exists, with `{version}` equal to `project-version` in `gradle.properties`.

## Troubleshooting

> [!failure] Plugin `io.github.mcengine.build-logic` not found
> `settings.gradle` reads the plugin from `https://maven.pkg.github.com/MCEngine/gradle-plugin` with `GITHUB_ACTOR` and `GITHUB_TOKEN`. Set both.

## Related

- [[gradle-build|Gradle Build]]: modules, shading, configuration cache.
