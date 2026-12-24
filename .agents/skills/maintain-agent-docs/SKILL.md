---
name: maintain-agent-docs
description: How the mceconomy agent docs (AGENTS.md and .agents/) are organized and kept current. Use at the start and end of every task that changes the repository.
metadata:
  tags: agents/skill area/agent-docs
  related: "project-status history-index decisions-index"
  updated: "2026-12-24"
---

# Maintain Agent Docs

Outcome: `AGENTS.md` and `.agents/**` stay accurate after every change to this repository.

## Audience and Scope

- `AGENTS.md` and everything under `.agents/` are written for AI agents. Human documentation lives in `README.md` and `wiki/`; reference it by path, never copy it.
- These docs describe only this repository. Other plugins (MCAgents, MCMultiverse, MCRealm, library consumers) are documented only at the contract level, without links into their repositories.
- `.agents/plans/` holds untracked working plans and is ignored by `.gitignore`.

## Folder Map

| Folder | Holds |
|--------|-------|
| `.agents/architecture/` | Module boundaries, repository map, runtime integrations. |
| `.agents/gradle/` | The Gradle build (named `gradle`, because `.gitignore` ignores every `build/` folder). |
| `.agents/storage/` | Tables, backends, the shared `accounts` table. |
| `.agents/tools/` | The `tools` module and the MCAgents bridge. |
| `.agents/ci/` | GitHub Actions workflows. |
| `.agents/skills/{skill-name}/SKILL.md` | Procedures, one folder per skill. |
| `.agents/state/` | `project-status.md`, `open-work.md`, `known-issues.md`. |
| `.agents/history/{YYYY}/{MM}/` | Append-only change records, plus `history-index.md`. |
| `.agents/decisions/` | `{NNNN}-{slug}.md` records, plus `decisions-index.md`. |

`skills/{skill-id}/SKILL.md` at the root holds the public skills for developers of other plugins. The website publishes them.

## Skills

- Every skill, in `skills/` and `.agents/skills/`, does one job and stands alone: inline the facts it needs; links are only optional extras.
- When a provider function or a Bukkit event changes, the `skills/` file that shows it changes in the same commit.

## Naming and Links

- File names are lowercase kebab-case `.md` and unique across all of `.agents/`.
- History entries: `.agents/history/{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md`. Decisions: `.agents/decisions/{NNNN}-{slug}.md`, numbered sequentially, never reused.
- Inside `.agents/`, link with wikilinks by file name only: `[[gradle-build]]`, `[[storage-schema#^shared-accounts-rules]]`. In tables escape the pipe: `[[gradle-build\|Text]]`.
- `AGENTS.md` uses relative Markdown links only, such as `[Gradle Build](.agents/gradle/gradle-build.md)`.

## Frontmatter

- Every file starts on line 1 with YAML frontmatter: `name` (Title Case title), then `description` (one or two sentences).
- Optional keys: `tags`, `aliases`, `related` (quoted wikilinks), `updated`, `date`, `status`, `source-paths`.
- Exactly one type tag: `agents/entry`, `agents/overview`, `agents/domain`, `agents/skill`, `agents/state`, `agents/history`, `agents/decision`.

## Steps

1. Before the task, read `AGENTS.md`, [[project-status]], [[open-work]] and [[known-issues]], then the docs whose `source-paths` cover the paths you will touch.
2. While working, update the owning doc as soon as it becomes inaccurate: module or path changes go to the domain doc and the `AGENTS.md` Repository Map; command or workflow changes go to the owning skill; dependency or version changes go to [[project-status]].
3. Record unfinished work in [[open-work]] and bugs or limitations in [[known-issues]]; remove items once done or fixed.
4. Record a significant technical choice as a new decision and add it to [[decisions-index]]; supersede, never edit, an old decision.
5. When an agent file is created, renamed or removed, update `AGENTS.md` and every wikilink to it.
6. At the end, add `.agents/history/{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md` and list it at the top of [[history-index]].
7. Update [[project-status]] (snapshot, health, Last Change) and the `updated` date of every file you changed or re-verified.
8. Check from the repository root that both commands print nothing:
   ```bash
   find .agents -name '*.md' -exec basename {} \; | sort | uniq -d
   for f in AGENTS.md $(find .agents -name '*.md' -not -path '.agents/plans/*'); do head -n1 "$f" | grep -qx -- '---' || echo "$f"; done
   ```
