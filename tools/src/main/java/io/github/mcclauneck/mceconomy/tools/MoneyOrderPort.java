package io.github.mcclauneck.mceconomy.tools;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * What moves money, or reads the money of another player, by the names people type. Every player is named by their
 * player name and has to be online. Each future holds what to tell the one who asked, or fails with a message for them.
 */
public interface MoneyOrderPort {

    /** Adds money to a player. */
    CompletableFuture<String> give(String player, String currency, long amount);

    /** Takes money from a player; fails when they hold less. */
    CompletableFuture<String> take(String player, String currency, long amount);

    /** Sets the balance of a player. */
    CompletableFuture<String> set(String player, String currency, long amount);

    /** Reads every balance of a player. */
    CompletableFuture<String> balances(String player);

    /** Sends money of one online player to another, as {@code /pay} does. */
    CompletableFuture<String> pay(UUID from, String player, String currency, long amount);
}
