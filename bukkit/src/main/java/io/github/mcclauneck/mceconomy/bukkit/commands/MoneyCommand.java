package io.github.mcclauneck.mceconomy.bukkit.commands;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.MoneyOrderPort;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * {@code /mceconomy give|take|set <player> <currency> <amount>}, for operators. Each has its own node, and a sender
 * without it is not told about it. The other subcommands of {@code /mceconomy} come from MCLibs.
 */
public final class MoneyCommand implements TabExecutor {

    private static final Map<String, String> NODES = new LinkedHashMap<>();

    static {
        NODES.put("give", CommandPermissions.GIVE);
        NODES.put("take", CommandPermissions.TAKE);
        NODES.put("set", CommandPermissions.SET);
    }

    private final MoneyOrderPort orders;
    private final MCEconomyProvider provider;
    private final Logger logger;

    /**
     * @param orders   Moves the money.
     * @param provider Lists the currencies for tab completion.
     * @param logger   The plugin logger.
     */
    public MoneyCommand(MoneyOrderPort orders, MCEconomyProvider provider, Logger logger) {
        this.orders = orders;
        this.provider = provider;
        this.logger = logger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("help")) {
            allowed(sender).forEach(action -> sender.sendMessage(
                    ChatColor.GRAY + "  /" + label + " " + action + " <player> <currency> <amount>"));
            return true;
        }
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        String node = NODES.get(action);
        if (node == null) {
            return false;
        }
        if (!sender.hasPermission(node)) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }
        if (args.length != 4 || !args[3].matches("\\d{1,18}")) {
            sender.sendMessage(ChatColor.RED + "Usage: /" + label + " " + action + " <player> <currency> <amount>");
            return true;
        }
        long amount = Long.parseLong(args[3]);
        CommandAnswers.send(sender, this.logger, () -> switch (action) {
            case "give" -> this.orders.give(args[1], args[2], amount);
            case "take" -> this.orders.take(args[1], args[2], amount);
            default -> this.orders.set(args[1], args[2], amount);
        });
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return starting(allowed(sender), args[0]);
        }
        String node = NODES.get(args[0].toLowerCase(Locale.ROOT));
        if (node == null || !sender.hasPermission(node)) {
            return List.of();
        }
        return switch (args.length) {
            case 2 -> starting(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
            case 3 -> starting(this.provider.getCurrencies().stream().map(Currency::systemCode).toList(), args[2]);
            case 4 -> List.of("1", "10", "100");
            default -> List.of();
        };
    }

    private static List<String> allowed(CommandSender sender) {
        Predicate<String> may = action -> sender.hasPermission(NODES.get(action));
        return NODES.keySet().stream().filter(may).toList();
    }

    private static List<String> starting(List<String> words, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return words.stream().filter(word -> word.toLowerCase(Locale.ROOT).startsWith(prefix)).sorted().toList();
    }
}
