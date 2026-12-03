---
name: Add a Storage Backend
description: Steps for adding an economy storage backend behind IEconomyDatabase and selecting it from database.type
---

# Add a Storage Backend

Tables, keys and the shared `accounts` table are defined in
[Storage Schema](../../rules/storage-schema.md). `common` is a published library;
see [Repository Rules](../../rules/repository.md).

## Steps

1. **Implement the contract.** Create
   `common/src/main/java/io/github/mcclauneck/mceconomy/common/database/{name}/MCEconomy{Name}.java`.
   A SQL dialect extends `database/sql/AbstractSqlEconomyDatabase` and supplies
   `createSchema` and the dialect SQL methods, like `MCEconomyMySQL`. Anything
   else implements `api/.../api/database/IEconomyDatabase` directly, like
   `MCEconomyMongoDB`, and upserts the account document before every
   account-keyed write.
2. **Share the `accounts` table (SQL only).** Add a `SharedAccounts` constant for
   the dialect, copy the canonical statement to
   `common/src/main/resources/schema/accounts/{dialect}.sql`, and pin its SHA-256
   in `SharedAccountsTest`.
3. **Add the driver.** Declare it `compileOnly` in `common/build.gradle` and,
   when the server must download it, add it to `libraries` in all four
   `plugin.yml` files.
4. **Select it.** Add a `case` for the new `database.type` value in
   `bukkit/.../bukkit/database/EconomyDatabaseFactory.create`, reading its
   settings under `database.{name}.*` with defaults.
5. **Add the defaults.** Add the `database.{name}` block to `config.yml` in
   `platforms/{spigotmc,papermc,foliamc}`.
6. **Test it.** Add a test under `common/src/test/java` like
   `MCEconomySQLiteTest`.
7. **Document it.** Update the backend list in `common/README.md`,
   `bukkit/README.md`, the Storage section of `wiki/system.md`, the
   external database examples in `wiki/environment.md`, and
   [Storage Schema](../../rules/storage-schema.md).
8. **Verify.** Run `./gradlew build`.
