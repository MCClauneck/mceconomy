---
name: mceconomy-listen-transactions
description: Lets another plugin block a money change of MCEconomy before it happens and react after it, through its two Bukkit events. Use it for limits, frozen accounts, quests or live displays.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Listen to Transactions of MCEconomy

`EconomyTransactionEvent` comes before a change and can cancel it. `EconomyWalletUpdateEvent` comes after.

## When to Use

- You forbid some money changes, or react when a balance changes.

Not a complete audit: the events are fired by `/pay` and by plugins that follow this convention. A plugin that calls the provider without firing them is not seen.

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

import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyTransactionEvent;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyWalletUpdateEvent;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Stops frozen accounts from spending. Register it only when MCEconomy runs. */
public final class FrozenAccounts implements Listener {

    private final Set<UUID> frozen = ConcurrentHashMap.newKeySet();

    public void freeze(UUID account) {
        frozen.add(account);
    }

    @EventHandler(ignoreCancelled = true)
    public void beforeChange(EconomyTransactionEvent event) {
        boolean debit = event.getScope() != LogScope.RECEIVE;
        if (debit && frozen.contains(event.getAccountUuid())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void afterChange(EconomyWalletUpdateEvent event) {
        if (event.getNewBalance() == 0) {
            org.bukkit.Bukkit.getLogger().info(event.getAccountType() + " " + event.getAccountUuid()
                    + " has no " + event.getCurrencySystemCode() + " left");
        }
    }
}
```

2. Register it in `onEnable`, only when MCEconomy runs:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    getServer().getPluginManager().registerEvents(new FrozenAccounts(), this);
}
```

3. What the events give you:

   - `EconomyTransactionEvent` (cancellable): `String getAccountType()`, `UUID getAccountUuid()`,
     `String getCurrencySystemCode()`, `long getAmount()` (never negative), `LogScope getScope()`
     (`SEND`, `RECEIVE`, `SPEND`, `DONATE`), `boolean isCancelled()`, `void setCancelled(boolean)`.
   - `EconomyWalletUpdateEvent`: `String getAccountType()`, `UUID getAccountUuid()`,
     `String getCurrencySystemCode()`, `long getNewBalance()`.
   - A player's account type is `"player"` and the UUID is the player UUID.

4. Threads. `EconomyWalletUpdateEvent` is always asynchronous. `EconomyTransactionEvent` is asynchronous when the
   caller is not on the server thread. Keep handlers thread safe, do not block, and use the scheduler of the
   entity before you touch a player, as Folia requires.


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. Freeze your own UUID, then `/pay` another player: the payment is blocked.
2. Spend your last coin with `/pay`: the log line appears.
3. Remove MCEconomy: your plugin starts with no error.
