---
name: build-and-test
description: Builds every mceconomy module, runs the JUnit suites, and produces the universal plugin jar. Use after any code or resource change and before opening a pull request.
metadata:
  tags: agents/skill area/build
  related: "gradle-build"
  updated: "2026-12-22"
---

# Build and Test

Outcome: all modules compile, the tests in every module pass, and `MCEconomy-{version}.jar` is produced.

## When to Use

- After changing any source, resource, `plugin.yml` or build file.

## Prerequisites

- A JDK the Gradle wrapper can run; the convention plugin requests the Java 25 toolchain, which the foojay resolver downloads when missing.
- `GITHUB_ACTOR` and `GITHUB_TOKEN`, a token with `read:packages`: the MCLibs libraries come from GitHub Packages ([[gradle-build]]).

## Steps

1. Build every module and run the tests:
   ```bash
   ./gradlew build
   ```
2. Produce only the shaded universal jar:
   ```bash
   ./gradlew :platforms:engine:shadowJar
   ```

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`.
- `platforms/engine/build/libs/MCEconomy-{version}.jar` exists, with `{version}` equal to `project-version` in `gradle.properties`.

## Related

- [[gradle-build|Gradle Build]]: modules, shading, configuration cache.
