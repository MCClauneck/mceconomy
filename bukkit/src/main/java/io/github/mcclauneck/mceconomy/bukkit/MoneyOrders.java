package io.github.mcclauneck.mceconomy.bukkit;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyTransactionEvent;
import io.github.mcclauneck.mceconomy.bukkit.event.EconomyWalletUpdateEvent;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.MoneyOrderPort;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Moves money for {@code /pay}, {@code /mceconomy give|take|set}, {@code /balance <player>} and their AI tools: checks the
 * names, asks the {@link EconomyTransactionEvent} listeners, changes the wallet and tells the
 * {@link EconomyWalletUpdateEvent} listeners.
 */
// shortcut: only online players, add a lookup of stored player names when operators need offline ones.
public final class MoneyOrders implements MoneyOrderPort {

    private final MCEconomyProvider provider;
    private final PlatformScheduler scheduler;

    /**
     * @param provider  The central economy provider.
     * @param scheduler Runs work off the game threads.
     */
    public MoneyOrders(MCEconomyProvider provider, PlatformScheduler scheduler) {
        this.provider = provider;
        this.scheduler = scheduler;
    }

    @Override
    public CompletableFuture<String> give(String player, String currency, long amount) {
        Player target = online(player);
        Currency money = currency(currency);
        positive(amount);
        allow(target, money, amount, LogScope.RECEIVE);
        return this.provider.addBalance(AccountTypes.PLAYER, target.getUniqueId(), money, amount, LogScope.RECEIVE,
                        UUID.randomUUID(), "admin", "give")
                .thenApply(balance -> announce(target, money, balance,
                        "Gave " + format(amount, money) + " to " + target.getName() + "."));
    }

    @Override
    public CompletableFuture<String> take(String player, String currency, long amount) {
        Player target = online(player);
        Currency money = currency(currency);
        positive(amount);
        allow(target, money, amount, LogScope.SPEND);
        return this.provider.removeBalance(AccountTypes.PLAYER, target.getUniqueId(), money, amount, LogScope.SPEND,
                        UUID.randomUUID(), "admin", "take")
                .exceptionallyCompose(error -> tooLittle(error, target.getName(), money))
                .thenApply(balance -> announce(target, money, balance,
                        "Took " + format(amount, money) + " from " + target.getName() + "."));
    }

    @Override
    public CompletableFuture<String> set(String player, String currency, long amount) {
        Player target = online(player);
        Currency money = currency(currency);
        if (amount < 0) {
            throw new IllegalArgumentException("The amount cannot be negative.");
        }
        return this.provider.setBalance(AccountTypes.PLAYER, target.getUniqueId(), money, amount, LogScope.RECEIVE,
                        UUID.randomUUID(), "admin", "set")
                .thenApply(balance -> announce(target, money, balance,
                        target.getName() + " now has " + format(balance, money) + "."));
    }

    @Override
    public CompletableFuture<String> balances(String player) {
        Player target = online(player);
        List<Currency> currencies = this.provider.getCurrenciesInDisplayOrder();
        List<CompletableFuture<String>> lines = new ArrayList<>();
        for (Currency currency : currencies) {
            lines.add(this.provider.getBalance(AccountTypes.PLAYER, target.getUniqueId(), currency)
                    .thenApply(balance -> "- " + format(balance, currency)));
        }
        return CompletableFuture.allOf(lines.toArray(CompletableFuture[]::new)).thenApply(done -> lines.isEmpty()
                ? "This server's economy has no currencies."
                : "Balances of " + target.getName() + ":\n" + String.join("\n", lines.stream().map(CompletableFuture::join).toList()));
    }

    @Override
    public CompletableFuture<String> pay(UUID from, String player, String currency, long amount) {
        Player payer = Bukkit.getPlayer(from);
        if (payer == null) {
            throw new IllegalArgumentException("Only an online player can pay.");
        }
        Player target = online(player);
        // A hidden player gives the same answer as one who is not there.
        if (!payer.canSee(target)) {
            throw new IllegalArgumentException("Player " + player + " is not online.");
        }
        if (target.getUniqueId().equals(from)) {
            throw new IllegalArgumentException("You cannot pay yourself.");
        }
        Currency money = currency(currency);
        if (!money.transferable()) {
            throw new IllegalArgumentException(money.displayName() + " cannot be transferred.");
        }
        positive(amount);
        allow(payer, money, amount, LogScope.SEND);
        allow(target, money, amount, LogScope.RECEIVE);
        return this.provider.transferBalance(AccountTypes.PLAYER, from, AccountTypes.PLAYER, target.getUniqueId(), money,
                        amount, UUID.randomUUID(), "player_transfer", "pay_command")
                .exceptionallyCompose(error -> tooLittle(error, "You", money))
                .thenApply(done -> {
                    announceNewBalance(from, money);
                    announceNewBalance(target.getUniqueId(), money);
                    target.sendMessage(ChatColor.GREEN + "You received " + format(amount, money) + " from " + payer.getName() + ".");
                    return "You paid " + format(amount, money) + " to " + target.getName() + ".";
                });
    }

    private static Player online(String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            throw new IllegalArgumentException("Player " + name + " is not online.");
        }
        return player;
    }

    private Currency currency(String code) {
        Currency currency = this.provider.getCurrency(code);
        if (currency == null) {
            throw new IllegalArgumentException("Unknown currency: " + code);
        }
        return currency;
    }

    private static void positive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("The amount must be a positive whole number.");
        }
    }

    private static void allow(Player player, Currency currency, long amount, LogScope scope) {
        EconomyTransactionEvent event = new EconomyTransactionEvent(
                AccountTypes.PLAYER, player.getUniqueId(), currency.systemCode(), amount, scope);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            throw new IllegalArgumentException("The change was blocked by another plugin.");
        }
    }

    private static <T> CompletableFuture<T> tooLittle(Throwable error, String who, Currency currency) {
        Throwable cause = error instanceof CompletionException ? error.getCause() : error;
        return CompletableFuture.failedFuture(cause instanceof IllegalStateException
                ? new IllegalArgumentException(who + " does not have enough " + currency.displayName() + ".") : cause);
    }

    private String announce(Player target, Currency currency, long balance, String answer) {
        fireUpdate(target.getUniqueId(), currency, balance);
        return answer;
    }

    private void announceNewBalance(UUID playerUuid, Currency currency) {
        this.provider.getBalance(AccountTypes.PLAYER, playerUuid, currency)
                .thenAccept(balance -> fireUpdate(playerUuid, currency, balance));
    }

    private void fireUpdate(UUID playerUuid, Currency currency, long balance) {
        this.scheduler.runAsync(() -> Bukkit.getPluginManager().callEvent(new EconomyWalletUpdateEvent(
                AccountTypes.PLAYER, playerUuid, currency.systemCode(), balance)));
    }

    private static String format(long amount, Currency currency) {
        return String.format("%,d", amount) + " " + currency.displayName();
    }
}
