package io.github.mcclauneck.mceconomy.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * The MCEconomy tool set and the MCAgents category it is filed under.
 */
public final class EconomyTools {

    /**
     * The MCAgents category id every MCEconomy tool belongs to.
     */
    public static final String CATEGORY = "economy";

    /**
     * The category description MCAgents shows the AI when it picks categories.
     */
    public static final String CATEGORY_DESCRIPTION =
            "MCEconomy money: balances, the server's currencies, paying, and for operators giving, taking and setting money.";

    /**
     * Every tool's permission node is this followed by the tool's name.
     */
    static final String PERMISSION_PREFIX = "mcclauneck.mceconomy.tool.";

    private EconomyTools() {
    }

    /**
     * Builds every MCEconomy tool over one economy view.
     *
     * @param port The economy view the tools read through.
     * @return The tools, in a stable order.
     */
    public static List<AgentTool> create(EconomyToolPort port) {
        return List.of(new GetMyBalancesTool(port), new ListCurrenciesTool(port));
    }

    /**
     * Builds the tools that move money or read another player's money.
     *
     * @param port What does it.
     * @return The tools, in a stable order. Giving money is also a reward.
     */
    public static List<AgentTool> orders(MoneyOrderPort port) {
        return List.of(
                order("economy_give_money", "Give money to an online player.", true,
                        List.of(CATEGORY, AgentTool.REWARD_CATEGORY),
                        (arguments, caller) -> port.give(player(arguments), currency(arguments), amount(arguments))),
                order("economy_take_money", "Take money from an online player.", true, List.of(CATEGORY),
                        (arguments, caller) -> port.take(player(arguments), currency(arguments), amount(arguments))),
                order("economy_set_money", "Set the balance of an online player.", true, List.of(CATEGORY),
                        (arguments, caller) -> port.set(player(arguments), currency(arguments), amount(arguments))),
                order("economy_pay", "Send money of the calling player to another online player, as /pay does.", true,
                        List.of(CATEGORY),
                        (arguments, caller) -> port.pay(
                                caller.playerUuid().orElseThrow(() -> new IllegalArgumentException("Only a player can pay.")),
                                player(arguments), currency(arguments), amount(arguments))),
                new MoneyTool("economy_get_player_balances", "Read every balance of an online player.",
                        "{\"type\":\"object\",\"properties\":{" + PLAYER + "},\"required\":[\"player\"]}", List.of(CATEGORY), false,
                        (arguments, caller) -> port.balances(player(arguments))));
    }

    private static final String PLAYER = "\"player\":{\"type\":\"string\",\"description\":\"The name of the player.\"}";

    private static AgentTool order(String name, String description, boolean confirmed, List<String> categories,
                                   BiFunction<Map<String, Object>, ToolCaller, CompletableFuture<String>> work) {
        return new MoneyTool(name, description, "{\"type\":\"object\",\"properties\":{" + PLAYER + ","
                + "\"currency\":{\"type\":\"string\",\"description\":\"The currency code.\"},"
                + "\"amount\":{\"type\":\"integer\",\"description\":\"A whole number.\"}},"
                + "\"required\":[\"player\",\"currency\",\"amount\"]}", categories, confirmed, work);
    }

    private static String player(Map<String, Object> arguments) {
        return ToolArguments.text(arguments, "player");
    }

    private static String currency(Map<String, Object> arguments) {
        return ToolArguments.text(arguments, "currency");
    }

    /** A missing or wrong number is refused, never guessed. */
    private static long amount(Map<String, Object> arguments) {
        try {
            return new BigDecimal(ToolArguments.text(arguments, "amount")).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("The amount must be a whole number.");
        }
    }
}
