package io.github.mcclauneck.mceconomy.bukkit.commands;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyTransactionEvent;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyWalletUpdateEvent;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code /pay <player> <currency> <amount>} — moves money from the sender's
 * account to the target player's account.
 * <p>
 * The transfer is
 * atomic and fully logged: the shared provider writes a {@code send} log row
 * for the paying account, a {@code receive} row for the receiving account,
 * and a transaction receipt
 * row keyed by a fresh transaction UUID. Non-transferable currencies are
 * rejected before any balance is touched, and the
 * {@link EconomyTransactionEvent} veto convention is honored for both sides.
 * <p>
 * Requires {@link CommandPermissions#PAY}, which every player has by default.
 */
public class PayCommand implements CommandExecutor {

    /** Reference identifiers stored with each pay-command log row. */
    private static final String REFERENCE_TYPE = "player_transfer";
    private static final String REFERENCE_ID = "pay_command";

    private final MCEconomyProvider provider;

    /** Fires the wallet event off the game threads, where Bukkit refuses it. */
    private final PlatformScheduler scheduler;

    /**
     * Logger used to report unexpected transfer failures.
     */
    private final Logger logger;

    /**
     * Constructs the command.
     * @param provider The central economy provider.
     * @param scheduler Runs work off the game threads.
     * @param logger The plugin logger for error reporting.
     */
    public PayCommand(MCEconomyProvider provider, PlatformScheduler scheduler, Logger logger) {
        this.provider = provider;
        this.scheduler = scheduler;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(CommandPermissions.PAY)) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can pay another player.");
            return true;
        }
        if (args.length != 3) {
            player.sendMessage(ChatColor.RED + "Usage: /" + label + " <player> <currency> <amount>");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        // A hidden player gives the same answer as one who is not there.
        if (target == null || !player.canSee(target)) {
            player.sendMessage(ChatColor.RED + "Player " + args[0] + " is not online.");
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You cannot pay yourself.");
            return true;
        }

        Currency currency = provider.getCurrency(args[1]);
        if (currency == null) {
            player.sendMessage(ChatColor.RED + "Unknown currency: " + args[1]);
            return true;
        }
        if (!currency.transferable()) {
            player.sendMessage(ChatColor.RED + currency.displayName() + " cannot be transferred.");
            return true;
        }

        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            amount = -1;
        }
        if (amount <= 0) {
            player.sendMessage(ChatColor.RED + "The amount must be a positive whole number.");
            return true;
        }

        pay(player, target, currency, amount);
        return true;
    }

    /**
     * Honors the transaction veto events, then runs the logged transfer.
     */
    private void pay(Player player, Player target, Currency currency, long amount) {
        UUID from = player.getUniqueId();
        UUID to = target.getUniqueId();

        // Honor the shared veto convention for both the debit and the credit.
        EconomyTransactionEvent debit = new EconomyTransactionEvent(
                AccountTypes.PLAYER, from, currency.systemCode(), amount, LogScope.SEND);
        Bukkit.getPluginManager().callEvent(debit);
        EconomyTransactionEvent credit = new EconomyTransactionEvent(
                AccountTypes.PLAYER, to, currency.systemCode(), amount, LogScope.RECEIVE);
        Bukkit.getPluginManager().callEvent(credit);
        if (debit.isCancelled() || credit.isCancelled()) {
            player.sendMessage(ChatColor.RED + "The payment was blocked by another plugin.");
            return;
        }

        UUID transactionUuid = UUID.randomUUID();
        provider.transferBalance(
                        AccountTypes.PLAYER, from,
                        AccountTypes.PLAYER, to,
                        currency, amount, transactionUuid, REFERENCE_TYPE, REFERENCE_ID)
                .thenAccept(success -> {
                    announceNewBalance(from, currency);
                    announceNewBalance(to, currency);
                    String formatted = String.format("%,d", amount) + " " + currency.displayName();
                    player.sendMessage(ChatColor.GREEN + "You paid " + formatted + " to " + target.getName() + ".");
                    target.sendMessage(ChatColor.GREEN + "You received " + formatted + " from " + player.getName() + ".");
                })
                .exceptionally(throwable -> {
                    Throwable cause = throwable instanceof CompletionException ? throwable.getCause() : throwable;
                    if (cause instanceof IllegalStateException) {
                        player.sendMessage(ChatColor.RED + "You do not have enough " + currency.displayName() + ".");
                    } else {
                        this.logger.log(Level.SEVERE, "Failed to transfer " + amount + " " + currency.systemCode()
                                + " from player " + from + " to player " + to, throwable);
                        player.sendMessage(ChatColor.RED + "The payment failed. Try again later.");
                    }
                    return null;
                });
    }

    /**
     * Fires the {@link EconomyWalletUpdateEvent} notification with the
     * player's fresh balance, so other plugins can react to the payment.
     */
    private void announceNewBalance(UUID playerUuid, Currency currency) {
        provider.getBalance(AccountTypes.PLAYER, playerUuid, currency).thenAccept(balance ->
                this.scheduler.runAsync(() -> Bukkit.getPluginManager().callEvent(new EconomyWalletUpdateEvent(
                        AccountTypes.PLAYER, playerUuid, currency.systemCode(), balance))));
    }
}
