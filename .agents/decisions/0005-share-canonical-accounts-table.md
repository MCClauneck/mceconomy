---
name: 0005 Share the Canonical Accounts Table
description: The SQL backends create the shared accounts table from canonical per-dialect files pinned by SHA-256, replacing economy_account.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[storage-schema]]"
  - "[[2026-11-14-shared-accounts]]"
---

# 0005 Share the Canonical Accounts Table

## Context

MCMultiverse and MCRealm create a shared `accounts` table that every account-keyed plugin on the same database can reference. MCEconomy's private `economy_account` had the same columns under another name.

## Decision

- Copy the canonical DDL byte for byte to `common/src/main/resources/schema/accounts/{sqlite,mysql,postgresql}.sql`, read through `SharedAccounts`, and pin each SHA-256 in `SharedAccountsTest`.
- Drop `economy_account` and `archive_economy_account`; every account-keyed table references `accounts (account_type, account_uuid)`, PostgreSQL archives with `ON DELETE RESTRICT`.
- MongoDB keeps an `accounts` collection; the `central` backend is untouched.
- Soft depend on MCMultiverse and MCRealm. Released as 2.1.0.

## Consequences

- The schema files change only together with the canonical source. Since [[0006-shared-code-from-mclibs]] MCLibs holds them, and the copies and their test are gone from this repository.
- MCEconomy never creates `account_property`.

## Evidence

- Commits `feat(database): adopt the shared accounts table` and `chore(plugin): soft depend on MCMultiverse and MCRealm` (2026-11-14).
- [[2026-11-14-shared-accounts]]
