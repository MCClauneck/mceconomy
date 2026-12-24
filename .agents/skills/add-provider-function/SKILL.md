---
name: add-provider-function
description: Adds one public function to MCEconomyProvider, the API file of MCEconomy, with its test and its user skill. Use when another plugin or a command needs something the provider does not offer yet.
metadata:
  tags: agents/skill area/api
  related: "module-boundaries"
  updated: "2026-12-24"
---

# Add a Provider Function

Outcome: one new function in `MCEconomyProvider` that other plugins and the commands of MCEconomy can call.

## When to Use

- Another plugin needs data or an action of MCEconomy.
- A command, menu, listener or AI tool would otherwise reach the storage or a helper class for something other plugins need too.

Not for something only one internal class uses.

## Steps

1. Pick the class that does the work. The provider only calls it. Paths are under `common/src/main/java/io/github/mcclauneck/mceconomy/common/`.

   | The function | The work goes in |
   |---|---|
   | reads or manages currencies | `currency/CurrencyRegistry` |
   | reads or changes balances | `balance/BalanceLedger`; a change goes only through `IEconomyDatabase.changeBalances` |
   | reads or writes other stored data | a method of `api/.../api/database/IEconomyDatabase` returning a `CompletableFuture`, implemented in `database/sql/AbstractSqlEconomyDatabase`, `database/mongodb/MCEconomyMongoDB` and `central/MCEconomyAPI` |
   | needs a player or a server type | a small interface in `common`, implemented in `bukkit`, given to the constructor |
   | needs a rule or a calculation | a new class in `common` |

2. Add the function to `MCEconomyProvider.java`. At most one guard, then one call, then return. No loop, stream, cache, lock, log, SQL, HTTP or scheduling. Example:
   ```java
   /**
    * Looks up the account of an owner without creating it. Safe on a game thread.
    *
    * @param accountType the kind of owner
    * @param accountUuid the UUID of the owner
    * @return the account, or empty; fails when the storage cannot be read
    */
   public CompletableFuture<Optional<Account>> findAccount(String accountType, UUID accountUuid) {
       return this.database.getAccount(accountType, accountUuid);
   }
   ```
3. Document it there and nowhere else: what it does, each parameter, what the future holds, when it fails, and whether it may be called on a game thread.
4. Never change or remove an existing signature: other plugins are built against it. A new method needs no change to `final`: consumers mock the class.
5. Commands, listeners and tools get the provider through their constructor from `MCEconomyLifecycle`. Replace what they called before.
6. Test the class that does the work in its module. `MCEconomyProviderApiFileTest` reads the provider's source and fails on a loop, stream, lock, thread or static instance.
7. In the same commit, add the function with its exact signature to the `skills/` folder of that job (balances: `mceconomy-{charge-player,reward-player,read-balance,transfer-money,set-balance}`, currencies: `mceconomy-check-currency`, accounts: `mceconomy-create-account`, logs: `mceconomy-log-transaction`), or add `skills/mceconomy-{verb}-{noun}/SKILL.md` for a new job. The website publishes these files: write only what a caller needs and compile each Java example.
8. Update when it applies: `wiki/api.md`, and `wiki/system.md` for a new table. Note the new function for the changelog.

## Verification

- `./gradlew build` ends with `BUILD SUCCESSFUL`. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (a token with `read:packages`), because the MCLibs libraries come from GitHub Packages.
- Every public function of `MCEconomyProvider` appears in a file under `skills/`.
