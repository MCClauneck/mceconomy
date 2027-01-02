package io.github.mcclauneck.mceconomy.bukkit.commands;

import io.github.mcclauneck.mceconomy.tools.MoneyOrderPort;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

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

    private final MoneyOrderPort orders;

    /**
     * Logger used to report unexpected transfer failures.
     */
    private final Logger logger;

    /**
     * Constructs the command.
     * @param orders Moves the money.
     * @param logger The plugin logger for error reporting.
     */
    public PayCommand(MoneyOrderPort orders, Logger logger) {
        this.orders = orders;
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

        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            amount = -1;
        }
        long sum = amount;
        CommandAnswers.send(sender, this.logger, () -> this.orders.pay(player.getUniqueId(), args[0], args[1], sum));
        return true;
    }
}
