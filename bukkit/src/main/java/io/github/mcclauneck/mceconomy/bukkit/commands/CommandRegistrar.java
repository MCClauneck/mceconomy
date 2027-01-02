package io.github.mcclauneck.mceconomy.bukkit.commands;

import io.github.mcclauneck.mceconomy.bukkit.gui.BalanceGui;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.MoneyOrderPort;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Wires the {@code /balance}, {@code /pay} and {@code /mceconomy} executors declared in
 * {@code plugin.yml}.
 */
public final class CommandRegistrar {

    private CommandRegistrar() {
    }

    /**
     * @param plugin           The plugin whose {@code plugin.yml} declares the commands.
     * @param provider         The central economy provider.
     * @param currencyTextures Base64 head textures keyed by currency system code.
     * @param gui              The balance GUI.
     * @param orders           Moves money.
     * @param logger           The plugin logger for error reporting.
     */
    public static void register(JavaPlugin plugin, MCEconomyProvider provider,
                                Supplier<Map<String, String>> currencyTextures, BalanceGui gui,
                                MoneyOrderPort orders, Logger logger) {
        PluginCommand balance = plugin.getCommand("balance");
        if (balance != null) {
            balance.setExecutor(new BalanceCommand(provider, currencyTextures, gui, orders, logger));
        }
        PluginCommand pay = plugin.getCommand("pay");
        if (pay != null) {
            pay.setExecutor(new PayCommand(orders, logger));
            pay.setTabCompleter(new PayTabCompleter(provider));
        }
        PluginCommand money = plugin.getCommand("mceconomy");
        if (money != null) {
            MoneyCommand command = new MoneyCommand(orders, provider, logger);
            money.setExecutor(command);
            money.setTabCompleter(command);
        }
    }
}
