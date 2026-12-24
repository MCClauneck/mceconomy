---
name: mceconomy-transfer-money
description: Lets another plugin move money from one player to another through MCEconomy in one step, and keep working without it. Use it for trades, auctions, player shops and bounties.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Transfer Money with MCEconomy

Moves an amount from one account to another. Both sides change or neither.

## When to Use

- One player pays another through your plugin.

Not for currencies that are not transferable: MCEconomy refuses those.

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

/** Pays one player from another. Create it only when MCEconomy runs. */
public final class TradePayment {

    private final MCEconomyProvider economy;
    private final PlatformScheduler scheduler;

    public TradePayment(Plugin plugin, MCEconomyProvider economy) {
        this.economy = economy;
        this.scheduler = PlatformSchedulers.create(plugin);
    }

    /** Call on the thread of the buyer, such as in a command or a click. */
    public void pay(Player buyer, Player seller, String currencyCode, long amount) {
        Currency currency = economy.getCurrency(currencyCode);
        UUID from = buyer.getUniqueId();
        UUID to = seller.getUniqueId();
        if (currency == null || !currency.transferable() || amount <= 0 || from.equals(to)) {
            buyer.sendMessage("This payment is not possible.");
            return;
        }
        EconomyTransactionEvent debit = new EconomyTransactionEvent(
                AccountTypes.PLAYER, from, currency.systemCode(), amount, LogScope.SEND);
        EconomyTransactionEvent credit = new EconomyTransactionEvent(
                AccountTypes.PLAYER, to, currency.systemCode(), amount, LogScope.RECEIVE);
        Bukkit.getPluginManager().callEvent(debit);
        Bukkit.getPluginManager().callEvent(credit);
        if (debit.isCancelled() || credit.isCancelled()) {
            buyer.sendMessage("Another plugin blocked the payment.");
            return;
        }
        economy.transferBalance(AccountTypes.PLAYER, from, AccountTypes.PLAYER, to,
                        currency, amount, UUID.randomUUID(), "yourplugin_trade", "sale")
                .whenComplete((done, failure) -> {
                    if (failure == null) {
                        announce(from, currency);
                        announce(to, currency);
                    }
                    scheduler.runForEntity(buyer, () -> buyer.sendMessage(failure == null ? "Paid."
                            : failure.getCause() instanceof IllegalStateException
                                    ? "You do not have enough." : "The payment failed."));
                });
    }

    private void announce(UUID uuid, Currency currency) {
        economy.getBalance(AccountTypes.PLAYER, uuid, currency).thenAcceptAsync(balance ->
                Bukkit.getPluginManager().callEvent(new EconomyWalletUpdateEvent(
                        AccountTypes.PLAYER, uuid, currency.systemCode(), balance)));
    }
}
```

2. Create it in `onEnable` of your plugin:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    var economy = getServer().getServicesManager()
            .load(io.github.mcclauneck.mceconomy.common.MCEconomyProvider.class);
    if (economy != null) {
        this.tradePayment = new TradePayment(this, economy);
    }
}
```

3. Hand over the goods only when the future succeeds.

4. The functions used and their models:

   - `CompletableFuture<Boolean> transferBalance(String fromAccountType, UUID fromAccountUuid, String toAccountType, UUID toAccountUuid, Currency currency, long amount, UUID transactionUuid, String referenceType, String referenceId)`:
     `true`. It writes a `send` log row and a `receive` log row.
   - `CompletableFuture<Long> getBalance(String accountType, UUID accountUuid, Currency currency)`
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`
   - A player's account is account type `AccountTypes.PLAYER` (`"player"`, class
`io.github.mcengine.mclibs.api.account.AccountTypes`) with the player UUID.

5. Failures:

   - `IllegalStateException` (cause of the future's failure): not enough money, or a currency that is not transferable.
   - `ArithmeticException`: the receiver would pass `Long.MAX_VALUE`.
   - `IllegalArgumentException`, thrown at once: `amount` is 0 or less.
   - Any other cause: the storage failed. On the `central` storage two game servers can break the all-or-nothing rule.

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

1. Pay between two players: both balances change by the amount.
2. Pay more than the balance: neither changes.
3. Remove MCEconomy: your plugin starts with no error.
