---
name: mceconomy-reward-player
description: Lets another plugin give money to a player through MCEconomy and keep working without MCEconomy. Use it for job pay, quest rewards, mob drops or a daily gift.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Reward a Player with MCEconomy

Adds money to the wallet of a player.

## When to Use

- Your plugin pays a player for something.

Not for moving money between players: that is a transfer.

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

/** Gives money to a player. Create it only when MCEconomy runs. */
public final class QuestReward {

    private final MCEconomyProvider economy;
    private final PlatformScheduler scheduler;

    public QuestReward(Plugin plugin, MCEconomyProvider economy) {
        this.economy = economy;
        this.scheduler = PlatformSchedulers.create(plugin);
    }

    /** Call on the thread of the player, such as in a command or a click. */
    public void reward(Player player, String currencyCode, long amount) {
        Currency currency = economy.getCurrency(currencyCode);
        if (currency == null || amount <= 0) {
            player.sendMessage("Unknown currency or wrong amount.");
            return;
        }
        UUID uuid = player.getUniqueId();
        EconomyTransactionEvent event = new EconomyTransactionEvent(
                AccountTypes.PLAYER, uuid, currency.systemCode(), amount, LogScope.RECEIVE);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            player.sendMessage("Another plugin blocked this.");
            return;
        }
        economy.addBalance(AccountTypes.PLAYER, uuid, currency, amount, LogScope.RECEIVE,
                        UUID.randomUUID(), "yourplugin_shop", "upgrade")
                .whenCompleteAsync((balance, failure) -> {
                    if (failure == null) {
                        Bukkit.getPluginManager().callEvent(new EconomyWalletUpdateEvent(
                                AccountTypes.PLAYER, uuid, currency.systemCode(), balance));
                    }
                    scheduler.runForEntity(player, () -> {
                        if (failure == null) {
                            player.sendMessage("You received " + amount + " " + currency.displayName());
                        } else if (failure.getCause() instanceof ArithmeticException) {
                            player.sendMessage("Your wallet is full.");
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
        this.questReward = new QuestReward(this, economy);
    }
}
```

3. The function used and its models:

   - `CompletableFuture<Long> addBalance(String accountType, UUID accountUuid, Currency currency, long amount, LogScope scope, UUID transactionUuid, String referenceType, String referenceId)`: the new balance. A missing wallet is created.
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`
   - `io.github.mcclauneck.mceconomy.api.models.LogScope`: `SEND`, `RECEIVE`, `SPEND`, `DONATE`.
   - A player's account is account type `AccountTypes.PLAYER` (`"player"`, class
`io.github.mcengine.mclibs.api.account.AccountTypes`) with the player UUID.

4. Failures:

   - `ArithmeticException` (cause of the future's failure): the balance would pass `Long.MAX_VALUE`. Nothing changed.
   - `IllegalArgumentException`, thrown at once: `amount` is negative.
   - Any other cause: the storage failed.
   - A second call pays again. Keep your own record when a reward must be given once.

5. Threads and events:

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

1. Reward a player: the message shows and `/balance` shows the higher value.
2. Remove MCEconomy: your plugin starts with no error.
