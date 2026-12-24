---
name: mceconomy-log-transaction
description: Lets another plugin write its own row to the transaction log of MCEconomy without changing a balance. Use it to record a deal that moved no MCEconomy money at that moment.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Log a Transaction in MCEconomy

Writes one row to the economy log. No balance changes.

## When to Use

- Your plugin records an action for the audit trail, such as a free redemption.

Not after `addBalance`, `removeBalance`, `setBalance` or `transferBalance`: they log by themselves.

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
    compileOnly 'io.github.mcclauneck:mceconomy-api:3.3.1'
    compileOnly 'io.github.mcclauneck:mceconomy-common:3.3.1'
    compileOnly 'io.github.mcclauneck:mceconomy-bukkit:3.3.1'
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
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcengine.mclibs.api.account.AccountTypes;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Writes audit rows. Create it only when MCEconomy runs. */
public final class EconomyAudit {

    private final MCEconomyProvider economy;

    public EconomyAudit(MCEconomyProvider economy) {
        this.economy = economy;
    }

    public CompletableFuture<Void> record(UUID player, String currencyCode, long amount) {
        Currency currency = economy.getCurrency(currencyCode);
        if (currency == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Unknown currency"));
        }
        return economy.insertLog(AccountTypes.PLAYER, player, LogScope.RECEIVE, currency, amount,
                UUID.randomUUID(), "yourplugin_voucher", "welcome");
    }
}
```

2. Create it in `onEnable` of your plugin:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    var economy = getServer().getServicesManager()
            .load(io.github.mcclauneck.mceconomy.common.MCEconomyProvider.class);
    if (economy != null) {
        this.economyAudit = new EconomyAudit(economy);
    }
}
```

3. The function used and its models:

   - `CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, Currency currency, long amount, UUID transactionUuid, String referenceType, String referenceId)`.
     `amount` is signed and stored as given. `transactionUuid` may be `null`.
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`
   - `io.github.mcclauneck.mceconomy.api.models.LogScope`: `SEND`, `RECEIVE`, `SPEND`, `DONATE`.
   - A player's account is account type `AccountTypes.PLAYER` (`"player"`, class
`io.github.mcengine.mclibs.api.account.AccountTypes`) with the player UUID.

4. Call it on any thread. It does not block. The future completes on another thread and fails when the storage
   cannot be written. It fires no Bukkit event. There is no function to read the log.


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. The future completes without a failure.
2. The balance is unchanged.
3. Remove MCEconomy: your plugin starts with no error.
