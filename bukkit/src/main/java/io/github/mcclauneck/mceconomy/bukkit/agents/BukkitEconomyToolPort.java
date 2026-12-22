package io.github.mcclauneck.mceconomy.bukkit.agents;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.EconomyToolPort;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Serves the AI tools from the live provider.
 *
 * <p>Nothing here touches a player entity: the online check is a lookup in the
 * server's player map and every balance read is the provider's own asynchronous
 * database call, so the tools are safe on Folia from any thread.</p>
 */
public final class BukkitEconomyToolPort implements EconomyToolPort {

    private final Plugin plugin;
    private final MCEconomyProvider provider;

    /**
     * @param plugin   MCEconomy, used for the online check and the enabled state.
     * @param provider The provider the tools read.
     */
    public BukkitEconomyToolPort(Plugin plugin, MCEconomyProvider provider) {
        this.plugin = plugin;
        this.provider = provider;
    }

    @Override
    public boolean isEconomyReady() {
        // MCAgents can still hold the tools after this plugin is disabled.
        return this.plugin.isEnabled();
    }

    @Override
    public boolean isOnlinePlayer(UUID playerUuid) {
        return this.plugin.getServer().getPlayer(playerUuid) != null;
    }

    @Override
    public List<Currency> currencies() {
        return this.provider.getCurrenciesInDisplayOrder();
    }

    @Override
    public CompletableFuture<Long> balance(UUID playerUuid, Currency currency) {
        return this.provider.getBalance(AccountTypes.PLAYER, playerUuid, currency);
    }
}
