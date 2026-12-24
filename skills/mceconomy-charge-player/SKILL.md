---
name: mceconomy-charge-player
description: Lets another plugin take money from a player through MCEconomy, refuse when the balance is too low, and keep working without MCEconomy. Use it when your plugin sells something.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Charge a Player with MCEconomy

Takes money from the wallet of a player. The balance never goes below 0.

## When to Use

- Your plugin sells something for a currency of the server.

Not for paying one player from another: that is one transfer, not a charge plus a reward.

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
    compileOnly 'org.spigotmc:spigot-api:26.3-R0.1-SNAPSHOT'
    compileOnly 'io.github.mcclauneck:mceconomy-api:3.1.0'
    compileOnly 'io.github.mcclauneck:mceconomy-common:3.1.0'
    compileOnly 'io.github.mcclauneck:mceconomy-bukkit:3.1.0'
    compileOnly 'io.github.mcengine:plugin-libs-api:0.1.0'
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.1.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is loaded only when MCEconomy runs, so keep every MCEconomy type inside it.

```java
package com.example.yourplugin;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyTransactionEvent;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyWalletUpdateEvent;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/** Takes money from a player. Create it only when MCEconomy runs. */
public final class ShopCharge {

    private final MCEconomyProvider economy;
    private final PlatformScheduler scheduler;

    public ShopCharge(Plugin plugin, MCEconomyProvider economy) {
        this.economy = economy;
        this.scheduler = PlatformSchedulers.create(plugin);
    }

    /** Call on the thread of the player, such as in a command or a click. */
    public void charge(Player player, String currencyCode, long amount) {
        Currency currency = economy.getCurrency(currencyCode);
        if (currency == null || amount <= 0) {
            player.sendMessage("Unknown currency or wrong amount.");
            return;
        }
        UUID uuid = player.getUniqueId();
        EconomyTransactionEvent event = new EconomyTransactionEvent(
                AccountTypes.PLAYER, uuid, currency.systemCode(), amount, LogScope.SPEND);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            player.sendMessage("Another plugin blocked this.");
            return;
        }
        economy.removeBalance(AccountTypes.PLAYER, uuid, currency, amount, LogScope.SPEND,
                        UUID.randomUUID(), "yourplugin_shop", "upgrade")
                .whenCompleteAsync((balance, failure) -> {
                    if (failure == null) {
                        Bukkit.getPluginManager().callEvent(new EconomyWalletUpdateEvent(
                                AccountTypes.PLAYER, uuid, currency.systemCode(), balance));
                    }
                    scheduler.runForEntity(player, () -> {
                        if (failure == null) {
                            player.sendMessage("You paid " + amount + " " + currency.displayName());
                        } else if (failure.getCause() instanceof IllegalStateException) {
                            player.sendMessage("You do not have enough.");
                        } else {
                            player.sendMessage("The economy failed. Try again later.");
                        }
                    });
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
        this.shopCharge = new ShopCharge(this, economy);
    }
}
```

3. Give the thing the player bought only in the success branch.

4. The function used and its models:

   - `CompletableFuture<Long> removeBalance(String accountType, UUID accountUuid, Currency currency, long amount, LogScope scope, UUID transactionUuid, String referenceType, String referenceId)`: the new balance.
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`
   - `io.github.mcclauneck.mceconomy.api.models.LogScope`: `SEND`, `RECEIVE`, `SPEND`, `DONATE`.
   - A player's account is account type `AccountTypes.PLAYER` (`"player"`, class
`io.github.mcengine.mclibs.api.account.AccountTypes`) with the player UUID.

5. Failures:

   - `IllegalStateException` (cause of the future's failure): the balance is too low. Nothing changed.
   - `IllegalArgumentException`, thrown at once: `amount` is negative.
   - Any other cause: the storage failed. On the `central` storage, which is not atomic across game servers, a
     failure can leave a partial change.
   - A second call takes the money again. The transaction UUID only groups log rows.

6. Threads and events:

- Call the provider on any thread. It does not block. The future completes on a thread that is not the
  player's, so go back through `PlatformScheduler.runForEntity` before you touch the player. This is
  required on Folia. The task is dropped when the player has left.
- The provider fires no Bukkit event. Fire them as the class does, so other plugins can veto and react.
  `EconomyTransactionEvent` goes before the change. `EconomyWalletUpdateEvent` is asynchronous: Bukkit
  refuses it on the server thread, so fire it from `thenAcceptAsync` or `runAsync`.
- `new EconomyTransactionEvent(String accountType, UUID accountUuid, String currencySystemCode, long amount, LogScope scope)`,
  `boolean isCancelled()`
- `new EconomyWalletUpdateEvent(String accountType, UUID accountUuid, String currencySystemCode, long newBalance)`


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. Charge less than the balance: the success message shows and `/balance` shows the lower value.
2. Charge more than the balance: the refusal shows and the balance is unchanged.
3. Remove MCEconomy: your plugin starts with no error.
