---
name: MCLibs Name
description: Builds with the mclibs artifacts, because the MCLibs repository is renamed.
tags:
  - agents/history
date: 2026-12-25
---

# MCLibs Name

- The owner renames `MCEngine/plugin-libs` to `MCEngine/mclibs`. The build uses the artifacts `mclibs-*` 0.8.0, and every page links the new address.
- The build plugin is 0.5.1, which looks up libraries of the family only in GitHub Packages.

Checked: `./gradlew build` passes. Not run on a live server.
