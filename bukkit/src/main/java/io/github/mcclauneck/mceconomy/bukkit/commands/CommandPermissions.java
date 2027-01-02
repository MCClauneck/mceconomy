package io.github.mcclauneck.mceconomy.bukkit.commands;

/**
 * The permission nodes MCEconomy's commands check, declared with their
 * descriptions and defaults in every platform {@code plugin.yml}.
 * <p>
 * {@code /balance} and {@code /pay} only touch the sender's own account, so their
 * nodes default to {@code true}; they exist so a server owner can revoke a command
 * from a group. {@code mcclauneck.mceconomy.*} (default {@code op}) grants
 * every node at once.
 */
public final class CommandPermissions {

    /** {@code /balance} — open the sender's own balance GUI. Default {@code true}. */
    public static final String BALANCE = "mcclauneck.mceconomy.command.balance";

    /** {@code /pay} — pay another player from the sender's own account. Default {@code true}. */
    public static final String PAY = "mcclauneck.mceconomy.command.pay";

    /**
     * Check for a newer version with {@code /mceconomy version check}.
     */
    public static final String VERSION = "mcclauneck.mceconomy.command.version";

    /** {@code /balance <player>} — read another player's balances. Default {@code op}. */
    public static final String BALANCE_OTHERS = "mcclauneck.mceconomy.command.balance.others";

    /** {@code /mceconomy give}. Default {@code op}. */
    public static final String GIVE = "mcclauneck.mceconomy.command.give";

    /** {@code /mceconomy take}. Default {@code op}. */
    public static final String TAKE = "mcclauneck.mceconomy.command.take";

    /** {@code /mceconomy set}. Default {@code op}. */
    public static final String SET = "mcclauneck.mceconomy.command.set";

    private CommandPermissions() {
    }
}
