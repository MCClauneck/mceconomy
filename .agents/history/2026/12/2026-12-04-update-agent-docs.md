---
name: 2026-12-04 Update Agent Docs
description: Rebuilt AGENTS.md and .agents/ into the domain, skills, state, history and decisions layout.
tags:
  - agents/history
  - area/agent-docs
date: 2026-12-04
related:
  - "[[maintain-agent-docs]]"
  - "[[decisions-index]]"
---

# 2026-12-04 Update Agent Docs

## Summary

Reorganized the agent docs into domain folders, skills, state, history and decisions. `AGENTS.md` is now the entry index. The old `.agents/index/` files were removed. Documentation only: no code, version or build change.

## Changes

- `.gitignore`: added `.agents/plans/`.
- `AGENTS.md`: rewritten as the entry index.

## Agent Docs Updated

- Created: [[module-boundaries]], [[runtime-integrations]], [[release-workflows]], [[gradle-build]], [[0001-bind-mcagents-by-reflection]], [[0002-adopt-mcengine-convention-plugin]], [[0003-name-a-permission-node-per-tool]], [[0004-key-wallets-by-player]], [[0005-share-canonical-accounts-table]], [[decisions-index]], [[history-index]], [[maintain-agent-docs]], [[build-and-test]], [[release-a-version]], [[project-status]], [[open-work]], [[known-issues]], [[storage-schema]], [[mcagents-tools]].
- Updated: [[add-command]], [[add-storage-backend]], [[add-ai-tool]].
- Moved: `.agents/wiki/context/repository-map.md` to [[repository-map]] under `.agents/architecture/`; `.agents/memory/tasks/*.md` to `.agents/history/2026/` entries ([[2026-10-28-plugin-refactor]], [[2026-11-08-gradle-plugin-adoption]], [[2026-11-12-tool-permissions]], [[2026-11-14-profession-wearing]], [[2026-11-14-shared-accounts]]).
- Removed: `.agents/index/*.md` (replaced by `AGENTS.md`), `.agents/rules/gradle-build.md`, `.agents/rules/repository.md` and `.agents/rules/storage-schema.md` (content merged into [[gradle-build]], [[repository-map]], [[module-boundaries]] and [[storage-schema]]).

## Verification

- Frontmatter, duplicate-name and wikilink checks over `.agents/` and `AGENTS.md`: pass.
- `./gradlew build`: not run.
