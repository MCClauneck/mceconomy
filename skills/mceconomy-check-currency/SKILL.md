---
name: mceconomy-check-currency
description: Lets another plugin find and list the currencies of MCEconomy, to validate a configured currency code or offer a choice. Use it before any call that needs a Currency.
metadata:
  tags: agents/skill plugin/mceconomy
  updated: "2026-12-24"
---

# Check a Currency of MCEconomy

Looks up the currencies the server has. Every money function takes one of these.

## When to Use

- Your config names a currency and you want to check it.
- You list currencies in a menu or a tab completion.

Not for creating currencies: the server owner does that in `config.yml` of MCEconomy.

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

import java.util.List;

/** Answers questions about currencies. Create it only when MCEconomy runs. */
public final class Currencies {

    private final MCEconomyProvider economy;

    public Currencies(MCEconomyProvider economy) {
        this.economy = economy;
    }

    public boolean exists(String code) {
        return economy.getCurrency(code) != null;
    }

    public int count() {
        return economy.getCurrencies().size();
    }

    public List<String> transferableCodes() {
        return economy.getCurrenciesInDisplayOrder().stream()
                .filter(Currency::transferable)
                .map(Currency::systemCode)
                .toList();
    }
}
```

2. Create it in `onEnable` of your plugin:

```java
if (getServer().getPluginManager().isPluginEnabled("MCEconomy")) {
    var economy = getServer().getServicesManager()
            .load(io.github.mcclauneck.mceconomy.common.MCEconomyProvider.class);
    if (economy != null) {
        this.currencies = new Currencies(economy);
    }
}
```

3. The functions used and their models:

   - `Currency getCurrency(String systemCode)`: any case, `null` when unknown. A `null` code throws `NullPointerException`.
   - `List<Currency> getCurrencies()`: all, in no order.
   - `List<Currency> getCurrenciesInDisplayOrder()`: the order of MCEconomy's config, then the others by code.
   - `io.github.mcclauneck.mceconomy.api.models.Currency(int id, String systemCode, String displayName,
boolean transferable, Instant createdAt, Instant updatedAt)`

4. These read memory, so you may call them on a game thread, also on Folia. Do not keep a `Currency` over a
   restart, keep its system code.

5. MCEconomy calls these itself when it starts and stops. Do not call them: `loadCurrencies()`,
   `ensureDefaultCurrencies()`, `shutdown()` and the constructors `MCEconomyProvider(IEconomyDatabase)` and
   `MCEconomyProvider(IEconomyDatabase, Map<String, CurrencyDefinition>)`. The constant `DEFAULT_CURRENCIES`
   (`Map<String, CurrencyDefinition>`: `coin`, `copper`, `silver`, `gold`, `credit`, `point`, `token`) is only the
   fallback for an empty config. The server may have others, so ask `getCurrency`.
   `CurrencyDefinition(String systemCode, String displayName, boolean transferable)`.


## Without the Plugin

The class is never created, so it is never loaded and your plugin runs as before. Decide what your
feature does then, for example hide it or give it for free. The provider is also absent while `enable`
is `false` in MCEconomy's `config.yml` or when its storage could not be opened.

## Verification

1. `exists("coin")` is `true` on a default server.
2. `exists("nothing")` is `false`.
3. Remove MCEconomy: your plugin starts with no error.
