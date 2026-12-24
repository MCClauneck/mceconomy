---
name: mceconomy-set-balance
description: Lets another plugin set the balance of a player to an exact value through MCEconomy, with a log of the difference. Use it for an admin reset, an import or a season wipe.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Set a Balance with MCEconomy

Sets one wallet to an exact value and logs the difference.

## When to Use

- An admin tool of your plugin resets or imports balances.

Not for buying or rewarding: use `removeBalance` or `addBalance`, which cannot overwrite what another plugin did.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- `plugin.yml` of your plugin. MCEconomy needs the plugin MCLibs, and you use types of both:

```yaml
softdepend: [MCLibs, MCEconomy]
```

- MCEconomy runs only with `enable: true` in `plugins/MCEconomy/config.yml`.
- `build.gradle` of your plugin. `GITHUB_ACTOR` and `GITHUB_TOKEN` hold a GitHub account and a token that
  can read packages:

```groovy
repositories {
    mavenCentral()
    maven { url = 'https://hub.spigotmc.org/nexus/content/repositories/snapshots/' }
    maven {
        url = 'https://maven.pkg.github.com/MCClauneck/mceconomy'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/plugin-libs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'org.spigotmc:spigot-api:26.4-R0.1-SNAPSHOT'
    compileOnly 'io.github.mcclauneck:mceconomy-api:3.3.0'
    compileOnly 'io.github.mcclauneck:mceconomy-common:3.3.0'
    compileOnly 'io.github.mcclauneck:mceconomy-bukkit:3.3.0'
    compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.5.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is loaded only when MCEconomy runs, so keep every MCEconomy type inside it.

```java
package com.example.yourplugin;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyWalletUpdateEvent;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcengine.mclibs.api.account.AccountTypes;

import org.bukkit.Bukkit;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Resets wallets. Create it only when MCEconomy runs. */
public final class BalanceReset {

    private final MCEconomyProvider economy;

    public BalanceReset(MCEconomyProvider economy) {
        this.economy = economy;
    }

    public CompletableFuture<Long> reset(UUID player, String currencyCode, long value) {
        Currency currency = economy.getCurrency(currencyCode);
        if (currency == null || value < 0) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Unknown currency or wrong value"));
        }
        return economy.getBalance(AccountTypes.PLAYER, player, currency)
                .thenCompose(old -> economy.setBalance(AccountTypes.PLAYER, player, currency, value,
                        value >= old ? LogScope.RECEIVE : LogScope.SPEND,
                        UUID.randomUUID(), "yourplugin_admin", "reset"))
                .thenApplyAsync(balance -> {
                    Bukkit.getPluginManager().callEvent(new EconomyWalletUpdateEvent(
                            AccountTypes.PLAYER, player, currency.systemCode(), balance));
                    return balance;
                });
    }
}
```

2. Create it in `onEnable` of your plugin:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    var economy = getServer().getServicesManager()
            .load(io.github.mcclauneck.mceconomy.common.MCEconomyProvider.class);
    if (economy != null) {
        this.balanceReset = new BalanceReset(economy);
    }
}
```

3. Check your own permission before you call `reset`. MCEconomy checks none.

4. The function used and its models:

   - `CompletableFuture<Long> setBalance(String accountType, UUID accountUuid, Currency currency, long newBalance, LogScope scope, UUID transactionUuid, String referenceType, String referenceId)`: the new balance. It logs the
     difference under the scope you give, and nothing when the value is already right. A change that another
     caller makes while it runs is kept, so the result can differ from `newBalance`.
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`
   - `io.github.mcclauneck.mceconomy.api.models.LogScope`: `SEND`, `RECEIVE`, `SPEND`, `DONATE`.
   - A player's account is account type `AccountTypes.PLAYER` (`"player"`, class
`io.github.mcengine.mclibs.api.account.AccountTypes`) with the player UUID.

5. Failures:

   - `IllegalArgumentException`, thrown at once: `newBalance` is negative.
   - `IllegalStateException` (cause of the future's failure): another caller took too much in between.
   - Any other cause: the storage failed.

6. Threads. Call it on any thread. It does not block. The future completes on another thread. The provider fires
   no Bukkit event. `EconomyWalletUpdateEvent(String accountType, UUID accountUuid, String currencySystemCode, long newBalance)`
   is asynchronous, so fire it off the server thread, as `thenApplyAsync` does.


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. Reset a wallet to 100: `/balance` shows 100.
2. Remove MCEconomy: your plugin starts with no error.
