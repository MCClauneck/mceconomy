package io.github.mcclauneck.mceconomy.common;

import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which changes reach the log, and that nothing secret does. */
class EconomyLogEntriesTest {

    private static final UUID PLAYER = new UUID(0, 1);
    private static final UUID OTHER = new UUID(0, 2);

    private final List<String> written = new ArrayList<>();
    private final IEconomyDatabase storage = PluginLog.to(this::write).observe(IEconomyDatabase.class, fake(), new EconomyLogEntries()::describe);
    private Object answer;

    @Test
    void changesAreWrittenAndReadsAreNot() {
        answer = List.of(new Currency(7, "gold", "Gold", true, null, null));
        storage.getAllCurrencies();
        answer = List.of(90L, 110L);
        storage.changeBalances(7, List.of(new BalanceChange("player", PLAYER, LogScope.SPEND, -10),
                new BalanceChange("player", OTHER, LogScope.RECEIVE, 10)),
            new TransactionReference(OTHER, "shop", "sword"));
        answer = null;
        storage.createCurrency("gem", "Gem", false);
        storage.insertLog("player", PLAYER, LogScope.SPEND, 9, 5, OTHER, "shop", "sword");
        answer = new Account("player", PLAYER, Instant.now(), null);
        storage.createAccount("player", PLAYER);
        answer = new Account("player", PLAYER, Instant.EPOCH, null);
        storage.createAccount("player", PLAYER);

        assertEquals(String.join("\n",
            "balance.changed player {scope=spend, currency=gold, amount=-10, balance=90, transaction=00000000-0000-0000-0000-000000000002, reference=shop, reference_id=sword, result=done}",
            "balance.changed other {scope=receive, currency=gold, amount=10, balance=110, transaction=00000000-0000-0000-0000-000000000002, reference=shop, reference_id=sword, result=done}",
            "currency.saved {currency=gem, name=Gem, transferable=false, result=done}",
            "transaction.noted player {scope=spend, currency=9, amount=5, transaction=00000000-0000-0000-0000-000000000002, reference=shop, reference_id=sword, result=done}",
            "account.created player {result=done}"), String.join("\n", written));
    }

    /** A storage that answers every call with {@link #answer}. */
    private IEconomyDatabase fake() {
        return (IEconomyDatabase) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{IEconomyDatabase.class},
            (proxy, method, arguments) -> method.getReturnType() == CompletableFuture.class
                ? CompletableFuture.completedFuture(answer) : answer);
    }

    private void write(LogEntry entry) {
        String player = PLAYER.equals(entry.playerId()) ? " player" : OTHER.equals(entry.playerId()) ? " other" : "";
        written.add(entry.type() + player + " " + entry.attributes());
    }
}
