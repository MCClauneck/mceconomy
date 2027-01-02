package io.github.mcclauneck.mceconomy.bukkit.commands;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.bukkit.gui.BalanceGui;
import io.github.mcclauneck.mceconomy.bukkit.gui.CurrencyBalanceEntry;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.MoneyOrderPort;
import io.github.mcengine.mclibs.api.account.AccountTypes;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code /balance} — opens the paged balance GUI for the sender's own account.
 * Requires
 * {@link CommandPermissions#BALANCE}, which every player has by default.
 * <p>
 * It reads one wallet per cached currency asynchronously before opening the
 * GUI on the player's thread.
 */
public class BalanceCommand implements CommandExecutor {

    private final MCEconomyProvider provider;

    /**
     * Base64 head textures per currency system code, from the settings.
     */
    private final Supplier<Map<String, String>> currencyTextures;

    private final BalanceGui gui;

    private final MoneyOrderPort orders;

    /**
     * Logger used to report failures while assembling the GUI data.
     */
    private final Logger logger;

    /** The players whose balances are being read. Repeating the command starts no second read. */
    private final Set<UUID> loading = ConcurrentHashMap.newKeySet();

    /**
     * Constructs the command.
     * @param provider The central economy provider.
     * @param currencyTextures Base64 head textures keyed by currency system code.
     * @param gui The balance GUI.
     * @param orders Reads the balances of another player.
     * @param logger The plugin logger for error reporting.
     */
    public BalanceCommand(MCEconomyProvider provider, Supplier<Map<String, String>> currencyTextures,
                          BalanceGui gui, MoneyOrderPort orders, Logger logger) {
        this.provider = provider;
        this.currencyTextures = currencyTextures;
        this.gui = gui;
        this.orders = orders;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(CommandPermissions.BALANCE)) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }
        if (args.length > 0 && sender.hasPermission(CommandPermissions.BALANCE_OTHERS)) {
            CommandAnswers.send(sender, this.logger, () -> this.orders.balances(args[0]));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the balance GUI.");
            return true;
        }

        openFor(player);
        return true;
    }

    /**
     * Reads every currency balance of the player and opens the GUI.
     */
    private void openFor(Player player) {
        UUID playerUuid = player.getUniqueId();
        if (!this.loading.add(playerUuid)) {
            return;
        }
        List<Currency> currencies = this.provider.getCurrenciesInDisplayOrder();
        Map<String, String> textures = this.currencyTextures.get();
        List<CompletableFuture<CurrencyBalanceEntry>> rows = new ArrayList<>(currencies.size());
        for (Currency currency : currencies) {
            rows.add(provider.getBalance(AccountTypes.PLAYER, playerUuid, currency)
                    .thenApply(balance -> new CurrencyBalanceEntry(
                            currency.systemCode(),
                            currency.displayName(),
                            currency.transferable(),
                            textures.get(currency.systemCode().toLowerCase()),
                            balance)));
        }

        CompletableFuture.allOf(rows.toArray(new CompletableFuture[0]))
                .whenComplete((done, failure) -> this.loading.remove(playerUuid))
                .thenAccept(ignored -> {
                    List<CurrencyBalanceEntry> entries = rows.stream().map(CompletableFuture::join).toList();
                    this.gui.open(player, entries, 0);
                })
                .exceptionally(throwable -> {
                    this.logger.log(Level.SEVERE, "Failed to load balances for player " + playerUuid, throwable);
                    player.sendMessage(ChatColor.RED + "Could not load your balance. Try again later.");
                    return null;
                });
    }
}
