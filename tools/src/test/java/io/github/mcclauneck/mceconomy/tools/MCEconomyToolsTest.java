package io.github.mcclauneck.mceconomy.tools;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the read-only economy tools.
 */
class MCEconomyToolsTest {

    private static final UUID ONLINE = UUID.randomUUID();
    private static final ToolCaller ME = ToolCaller.player(ONLINE);
    private static final Currency COIN = new Currency(1, "coin", "Coin", true, Instant.EPOCH, Instant.EPOCH);
    private static final Currency GEM = new Currency(2, "gem", "Gem", false, Instant.EPOCH, Instant.EPOCH);

    /** In-memory economy: one online player with their own account. */
    private static final class StubPort implements EconomyToolPort {
        final Map<String, Long> balances = new HashMap<>(Map.of("coin", 1234L, "gem", 5L));
        final Set<UUID> balanceReads = new java.util.HashSet<>();

        @Override public boolean isEconomyReady() { return true; }
        @Override public boolean isOnlinePlayer(UUID playerUuid) { return ONLINE.equals(playerUuid); }

        @Override public List<Currency> currencies() { return List.of(COIN, GEM); }

        @Override
        public CompletableFuture<Long> balance(UUID playerUuid, Currency currency) {
            this.balanceReads.add(playerUuid);
            return CompletableFuture.completedFuture(this.balances.get(currency.systemCode()));
        }
    }

    @Test
    @DisplayName("the balance tool answers from the caller's own wallet")
    void readsOwnWallet() {
        StubPort port = new StubPort();

        String result = new GetMyBalancesTool(port).execute(Map.of(), ME).join();
        assertTrue(result.contains("Coin (coin): 1,234"), result);
        assertTrue(result.contains("Gem (gem): 5"), result);
        assertEquals(Set.of(ONLINE), port.balanceReads, "balances are read from the player's own wallet only");
    }

    @Test
    @DisplayName("the balance tool narrows to one currency and rejects unknown codes")
    void balanceFilter() {
        AgentTool tool = new GetMyBalancesTool(new StubPort());

        String one = tool.execute(Map.of("currency", "GEM"), ME).join();
        assertTrue(one.contains("Gem (gem): 5"), one);
        assertFalse(one.contains("Coin"), one);

        String unknown = tool.execute(Map.of("currency", "dollar"), ME).join();
        assertTrue(unknown.startsWith("Error: Unknown currency 'dollar'"), unknown);
    }

    @Test
    @DisplayName("every tool fails closed for a caller that is not an online player")
    void rejectsNonPlayers() {
        StubPort port = new StubPort();
        for (AgentTool tool : EconomyTools.create(port)) {
            for (ToolCaller caller : List.of(
                    new ToolCaller("server", ONLINE.toString()),
                    ToolCaller.player(UUID.randomUUID()),
                    new ToolCaller("player", "not-a-uuid"),
                    new ToolCaller(null, null))) {
                String result = tool.execute(Map.of(), caller).join();
                assertTrue(result.startsWith("Error:") && result.endsWith("only available to an in-game player."),
                        tool.getName() + " -> " + result);
            }
        }
        assertTrue(port.balanceReads.isEmpty(), "no wallet is read for a refused caller");
    }

    @Test
    @DisplayName("the currency tool lists codes, names, and transferability")
    void listsCurrencies() {
        String result = new ListCurrenciesTool(new StubPort()).execute(Map.of(), ME).join();
        assertTrue(result.contains("coin: Coin (transferable with /pay)"), result);
        assertTrue(result.contains("gem: Gem (not transferable)"), result);
    }

    @Test
    @DisplayName("every tool has a snake_case name and a schema that is a valid JSON object")
    void schemasAreValidJson() {
        for (AgentTool tool : EconomyTools.create(new StubPort())) {
            assertTrue(tool.getName().matches("[a-z]+(_[a-z]+)*"), tool.getName());
            assertEquals("mcclauneck.mceconomy.tool." + tool.getName(), tool.getPermission());
            String schema = tool.getParametersJsonSchema();
            assertTrue(schema.trim().startsWith("{"), schema);
            assertTrue(new JsonChecker(schema).valid(), schema);
        }
    }

    @Test
    @DisplayName("giving money is a confirmed reward that refuses a wrong amount")
    void giveIsAReward() {
        List<String> given = new java.util.ArrayList<>();
        MoneyOrderPort port = new MoneyOrderPort() {
            public CompletableFuture<String> give(String player, String currency, long amount) {
                given.add(player + " " + currency + " " + amount);
                return CompletableFuture.completedFuture("ok");
            }
            public CompletableFuture<String> take(String player, String currency, long amount) { return null; }
            public CompletableFuture<String> set(String player, String currency, long amount) { return null; }
            public CompletableFuture<String> balances(String player) { return null; }
            public CompletableFuture<String> pay(UUID from, String player, String currency, long amount) { return null; }
        };
        AgentTool give = EconomyTools.orders(port).getFirst();
        assertTrue(give.needsConfirmation());
        assertEquals(List.of("economy", "reward"), give.getCategories());
        assertEquals("ok", give.execute(Map.of("player", "Steve", "currency", "coin", "amount", 5.0), ToolCaller.SERVER).join());
        assertTrue(give.execute(Map.of("player", "Steve", "currency", "coin", "amount", "1.5"), ToolCaller.SERVER).join()
                .startsWith("Error:"));
        assertEquals(List.of("Steve coin 5"), given);
        for (AgentTool tool : EconomyTools.orders(port)) {
            assertTrue(new JsonChecker(tool.getParametersJsonSchema()).valid(), tool.getName());
            assertEquals("mcclauneck.mceconomy.tool." + tool.getName(), tool.getPermission());
        }
    }

    /** Minimal strict JSON syntax checker, so the test needs no JSON library. */
    private static final class JsonChecker {
        private final String s;
        private int i;

        JsonChecker(String s) { this.s = s; }

        boolean valid() {
            try {
                value();
                ws();
                return i == s.length();
            } catch (RuntimeException e) {
                return false;
            }
        }

        private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

        private void expect(char c) { ws(); if (s.charAt(i++) != c) throw new IllegalStateException(); }

        private void value() {
            ws();
            char c = s.charAt(i);
            if (c == '{') {
                i++; ws();
                if (s.charAt(i) == '}') { i++; return; }
                do { ws(); string(); expect(':'); value(); ws(); } while (s.charAt(i++) == ',');
                if (s.charAt(i - 1) != '}') throw new IllegalStateException();
            } else if (c == '[') {
                i++; ws();
                if (s.charAt(i) == ']') { i++; return; }
                do { value(); ws(); } while (s.charAt(i++) == ',');
                if (s.charAt(i - 1) != ']') throw new IllegalStateException();
            } else if (c == '"') {
                string();
            } else if (s.startsWith("true", i) || s.startsWith("null", i)) {
                i += 4;
            } else if (s.startsWith("false", i)) {
                i += 5;
            } else {
                int start = i;
                while (i < s.length() && "-+.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
                if (start == i) throw new IllegalStateException();
            }
        }

        private void string() {
            if (s.charAt(i++) != '"') throw new IllegalStateException();
            while (s.charAt(i) != '"') { if (s.charAt(i) == '\\') i++; i++; }
            i++;
        }
    }
}
