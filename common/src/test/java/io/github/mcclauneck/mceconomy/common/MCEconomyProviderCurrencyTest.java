package io.github.mcclauneck.mceconomy.common;

import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.CurrencyDefinition;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcclauneck.mceconomy.api.models.Wallet;
import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the configuration-to-database currency reconciliation and the
 * non-transferable currency guard.
 */
class MCEconomyProviderCurrencyTest {

    private static final AgentAccess NO_AGENTS =
            new AgentAccess(new AgentsSettings(null, null), Optional::empty);

    /**
     * In-memory {@link IEconomyDatabase} stub recording currency writes and
     * serving wallets from a map.
     */
    private static class StubDatabase implements IEconomyDatabase {

        final Map<String, Currency> currencies = new HashMap<>();
        final List<String> createCurrencyCalls = new ArrayList<>();
        final Map<String, Long> balances = new HashMap<>();
        int nextId = 1;

        @Override
        public CompletableFuture<Void> initialize() {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> close() {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Account> createAccount(String accountType, UUID accountUuid) {
            return CompletableFuture.completedFuture(
                    new Account(accountType, accountUuid, Instant.now(), Instant.now()));
        }

        @Override
        public CompletableFuture<Optional<Account>> getAccount(String accountType, UUID accountUuid) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        @Override
        public CompletableFuture<Currency> createCurrency(String systemCode, String displayName, boolean transferable) {
            createCurrencyCalls.add(systemCode);
            Currency existing = currencies.get(systemCode);
            int id = existing != null ? existing.id() : nextId++;
            Currency saved = new Currency(id, systemCode, displayName, transferable, Instant.now(), Instant.now());
            currencies.put(systemCode, saved);
            return CompletableFuture.completedFuture(saved);
        }

        @Override
        public CompletableFuture<List<Currency>> getAllCurrencies() {
            return CompletableFuture.completedFuture(new ArrayList<>(currencies.values()));
        }

        @Override
        public CompletableFuture<Wallet> getWallet(String accountType, UUID accountUuid, int currencyId) {
            long amount = balances.getOrDefault(accountType + accountUuid + currencyId, 0L);
            return CompletableFuture.completedFuture(
                    new Wallet(accountType, accountUuid, currencyId, amount, Instant.now(), Instant.now()));
        }

        @Override
        public CompletableFuture<List<Long>> changeBalances(int currencyId, List<BalanceChange> changes, TransactionReference reference) {
            return CompletableFuture.completedFuture(changes.stream().map(change -> balances.merge(
                    change.accountType() + change.accountUuid() + currencyId, change.amount(), Long::sum)).toList());
        }

        @Override
        public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, int currencyId,
                                                 long amount, UUID transactionUuid, String referenceType, String referenceId) {
            return CompletableFuture.completedFuture(null);
        }
    }

    /** The configured currencies, keyed by system code in the given order. */
    private static Map<String, CurrencyDefinition> definitions(CurrencyDefinition... currencies) {
        Map<String, CurrencyDefinition> definitions = new LinkedHashMap<>();
        for (CurrencyDefinition currency : currencies) {
            definitions.put(currency.systemCode(), currency);
        }
        return definitions;
    }

    @Test
    @DisplayName("built-in defaults keep gold, point, and token non-transferable")
    void testDefaultCurrencies() {
        assertTrue(MCEconomyProvider.DEFAULT_CURRENCIES.get("coin").transferable());
        assertTrue(MCEconomyProvider.DEFAULT_CURRENCIES.get("copper").transferable());
        assertTrue(MCEconomyProvider.DEFAULT_CURRENCIES.get("silver").transferable());
        assertFalse(MCEconomyProvider.DEFAULT_CURRENCIES.get("gold").transferable());
        assertFalse(MCEconomyProvider.DEFAULT_CURRENCIES.get("point").transferable());
        assertFalse(MCEconomyProvider.DEFAULT_CURRENCIES.get("token").transferable());
    }

    @Test
    @DisplayName("ensureDefaultCurrencies creates missing currencies and syncs changed flags")
    void testEnsureDefaultCurrencies() {
        StubDatabase database = new StubDatabase();
        // "gold" already exists but is transferable in the database, while the
        // configuration now locks it; "coin" matches; "token" is missing.
        database.currencies.put("gold", new Currency(1, "gold", "Gold", true, Instant.now(), Instant.now()));
        database.currencies.put("coin", new Currency(2, "coin", "Coin", true, Instant.now(), Instant.now()));
        database.nextId = 3;

        Map<String, CurrencyDefinition> managed = definitions(
                new CurrencyDefinition("coin", "Coin", true),
                new CurrencyDefinition("gold", "Gold", false),
                new CurrencyDefinition("token", "Token", false));
        MCEconomyProvider provider = new MCEconomyProvider(database, managed, NO_AGENTS);

        provider.loadCurrencies().join();
        provider.ensureDefaultCurrencies().join();

        assertEquals(Arrays.asList("gold", "token"), database.createCurrencyCalls,
                "only the out-of-date and missing currencies are written");
        assertFalse(provider.getCurrency("gold").transferable(), "changed flag is applied and re-cached");
        assertFalse(provider.getCurrency("token").transferable());

        // A second run is a no-op.
        database.createCurrencyCalls.clear();
        provider.ensureDefaultCurrencies().join();
        assertTrue(database.createCurrencyCalls.isEmpty());
    }

    @Test
    void testCurrenciesInDisplayOrder() {
        StubDatabase database = new StubDatabase();
        database.currencies.put("zinc", new Currency(1, "zinc", "Zinc", true, Instant.now(), Instant.now()));
        database.currencies.put("gold", new Currency(2, "gold", "Gold", true, Instant.now(), Instant.now()));
        database.currencies.put("amber", new Currency(3, "amber", "Amber", true, Instant.now(), Instant.now()));
        database.currencies.put("coin", new Currency(4, "coin", "Coin", true, Instant.now(), Instant.now()));

        MCEconomyProvider provider = new MCEconomyProvider(database,
                definitions(
                new CurrencyDefinition("gold", "Gold", true), new CurrencyDefinition("coin", "Coin", true)), NO_AGENTS);
        provider.loadCurrencies().join();

        assertEquals(List.of("gold", "coin"), codes(provider), "only configured currencies, in configuration order");

        provider.saveCurrency(new CurrencyDefinition("zinc", "Zinc Bar", false)).join();
        provider.removeCurrency("Gold");
        assertEquals(List.of("coin", "zinc"), codes(provider));
        assertEquals("Zinc Bar", provider.getCurrency("zinc").displayName());
        assertNull(provider.getCurrency("gold"));
        provider.loadCurrencies().join();
        assertEquals(List.of("coin", "zinc"), codes(provider), "a deleted currency does not come back from the storage");
    }

    private static List<String> codes(MCEconomyProvider provider) {
        return provider.getCurrenciesInDisplayOrder().stream().map(Currency::systemCode).toList();
    }

    @Test
    @DisplayName("transferBalance rejects non-transferable currencies without touching balances")
    void testTransferGuard() {
        StubDatabase database = new StubDatabase();
        MCEconomyProvider provider = new MCEconomyProvider(database, null, NO_AGENTS);
        Currency gold = new Currency(1, "gold", "Gold", false, Instant.now(), Instant.now());

        UUID sender = UUID.randomUUID();
        UUID receiver = UUID.randomUUID();
        database.balances.put("player" + sender + gold.id(), 500L);

        CompletionException thrown = assertThrows(CompletionException.class, () ->
                provider.transferBalance("player", sender, "player", receiver,
                        gold, 100, UUID.randomUUID(), "test", "transfer").join());
        assertInstanceOf(IllegalStateException.class, thrown.getCause());

        assertEquals(500L, provider.getBalance("player", sender, gold).join(), "sender balance is untouched");
        assertEquals(0L, provider.getBalance("player", receiver, gold).join(), "receiver balance is untouched");
    }

    @Test
    @DisplayName("transferBalance still moves transferable currencies")
    void testTransferAllowed() {
        StubDatabase database = new StubDatabase();
        MCEconomyProvider provider = new MCEconomyProvider(database, null, NO_AGENTS);
        Currency coin = new Currency(1, "coin", "Coin", true, Instant.now(), Instant.now());

        UUID sender = UUID.randomUUID();
        UUID receiver = UUID.randomUUID();
        database.balances.put("player" + sender + coin.id(), 500L);

        assertTrue(provider.transferBalance("player", sender, "player", receiver,
                coin, 100, UUID.randomUUID(), "test", "transfer").join());
        assertEquals(400L, provider.getBalance("player", sender, coin).join());
        assertEquals(100L, provider.getBalance("player", receiver, coin).join());
    }
}
