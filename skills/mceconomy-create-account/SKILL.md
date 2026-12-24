---
name: mceconomy-create-account
description: Lets another plugin create an MCEconomy account for something that is not a player, such as a clan, town or bank. Use it when money belongs to a group.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Create an Account in MCEconomy

Creates the account of an owner that your plugin defines.

## When to Use

- A clan, guild or town of your plugin has its own money.

Not needed for players: MCEconomy creates their account when they join, and reading or changing a balance creates a missing one.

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

import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Accounts of clans. Create it only when MCEconomy runs. */
public final class ClanAccounts {

    /** Your account type. Lower case, never another plugin's, never changed later. */
    public static final String TYPE = "clan";

    private final MCEconomyProvider economy;

    public ClanAccounts(MCEconomyProvider economy) {
        this.economy = economy;
    }

    public CompletableFuture<Account> create(UUID clan) {
        return economy.createAccount(TYPE, clan);
    }
}
```

2. Create it in `onEnable` of your plugin:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    var economy = getServer().getServicesManager()
            .load(io.github.mcclauneck.mceconomy.common.MCEconomyProvider.class);
    if (economy != null) {
        this.clanAccounts = new ClanAccounts(economy);
    }
}
```

3. Use `ClanAccounts.TYPE` and the clan UUID wherever a balance function asks for an account. Do not key group
   money by a player UUID: members change.

4. The function used and its model:

   - `CompletableFuture<Account> createAccount(String accountType, UUID accountUuid)`: returns the existing
     account when there is one, so it is safe to call again.
   - `io.github.mcclauneck.mceconomy.api.models.Account(String accountType, UUID accountUuid, Instant createdAt, Instant updatedAt)`

5. Call it on any thread. It does not block. The future completes on another thread and fails when the storage
   cannot be written. It fires no Bukkit event.


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. `create(uuid)` twice returns the same `createdAt`.
2. Remove MCEconomy: your plugin starts with no error.
