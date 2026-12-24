---
name: mceconomy-read-balance
description: Lets another plugin read how much money a player has in MCEconomy and keep working without it. Use it for a scoreboard, a menu, a placeholder or a requirement check.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Read a Balance with MCEconomy

Reads one balance of one account.

## When to Use

- Your plugin shows a balance or unlocks something at a wealth level.

Not to check before a charge: `removeBalance` checks and takes in one step, a read before it can be out of date.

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
    compileOnly 'io.github.mcclauneck:mceconomy-api:3.2.0'
    compileOnly 'io.github.mcclauneck:mceconomy-common:3.2.0'
    compileOnly 'io.github.mcclauneck:mceconomy-bukkit:3.2.0'
    compileOnly 'io.github.mcengine:plugin-libs-api:0.4.0'
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.4.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class. It is loaded only when MCEconomy runs, so keep every MCEconomy type inside it.

```java
package com.example.yourplugin;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Shows a balance. Create it only when MCEconomy runs. */
public final class BalanceView {

    private final MCEconomyProvider economy;
    private final PlatformScheduler scheduler;

    public BalanceView(Plugin plugin, MCEconomyProvider economy) {
        this.economy = economy;
        this.scheduler = PlatformSchedulers.create(plugin);
    }

    public void show(Player player, String currencyCode) {
        Currency currency = economy.getCurrency(currencyCode);
        if (currency == null) {
            player.sendMessage("Unknown currency.");
            return;
        }
        economy.getBalance(AccountTypes.PLAYER, player.getUniqueId(), currency)
                .whenComplete((balance, failure) -> scheduler.runForEntity(player, () -> player.sendMessage(
                        failure == null ? currency.displayName() + ": " + balance
                                : "Could not read your balance.")));
    }
}
```

2. Create it in `onEnable` of your plugin:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    var economy = getServer().getServicesManager()
            .load(io.github.mcclauneck.mceconomy.common.MCEconomyProvider.class);
    if (economy != null) {
        this.balanceView = new BalanceView(this, economy);
    }
}
```

3. The function used and its models:

   - `CompletableFuture<Long> getBalance(String accountType, UUID accountUuid, Currency currency)`. A missing
     account or wallet is created with balance 0, and offline players can be read. A `null` currency gives 0.
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`
   - A player's account is account type `AccountTypes.PLAYER` (`"player"`, class
`io.github.mcengine.mclibs.api.account.AccountTypes`) with the player UUID.

4. Threads. Call it on any thread. It does not block. The future completes on another thread, so go back through
   `PlatformScheduler.runForEntity` before you touch the player, as Folia requires. Each call reads the storage:
   do not call it every tick, keep the last value and refresh it.


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. The message shows the same value as `/balance`.
2. Remove MCEconomy: your plugin starts with no error.
