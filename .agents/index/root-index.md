---
name: Root Index
description: Router for the mceconomy agent set, listing every index and the scope each one owns
---

# Root Index

This file lists indexes only. Read one branch per task, plus `memory-index.md`.

| Index | Scope | Load when |
|---|---|---|
| [`agents-index.md`](agents-index.md) | `.agents/rules/` | You need a rule specific to this repository. |
| [`skills-index.md`](skills-index.md) | `.agents/skills/` | You are doing a repeatable task such as adding a tool, backend or command. |
| [`agent-wiki-index.md`](agent-wiki-index.md) | `.agents/wiki/` | You need orientation written for agents. |
| [`project-wiki-index.md`](project-wiki-index.md) | `wiki/` | You need the human documentation: requirements, API, system, currencies, AI tools, environment. |
| [`memory-index.md`](memory-index.md) | `.agents/memory/` | Every session, to continue earlier work instead of restarting it. |
