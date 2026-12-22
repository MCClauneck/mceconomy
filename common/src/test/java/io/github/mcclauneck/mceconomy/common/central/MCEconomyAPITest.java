package io.github.mcclauneck.mceconomy.common.central;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.common.balance.BalanceLedger;
import io.github.mcengine.mclibs.common.central.CentralServerException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks the balance changes of one game server against a central server that only stores absolute balances. */
class MCEconomyAPITest {

    private static final String NOW = "2026-12-22T00:00:00.000Z";
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();
    private static final Currency COIN = new Currency(1, "coin", "Coin", true, Instant.EPOCH, Instant.EPOCH);

    private final Map<String, Long> wallets = new ConcurrentHashMap<>();
    private volatile String refusedAccount = "";
    private HttpServer server;
    private MCEconomyAPI database;
    private BalanceLedger ledger;

    @BeforeEach
    void open() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.createContext("/api/economy", this::answer);
        this.server.start();
        this.database = new MCEconomyAPI("http://127.0.0.1:" + this.server.getAddress().getPort(), "token", 5);
        this.ledger = new BalanceLedger(this.database);
    }

    @AfterEach
    void close() {
        this.database.close().join();
        this.server.stop(0);
    }

    @Test
    void concurrentDebitsOfOneServerNeverOverspend() {
        this.wallets.put(ALICE.toString(), 50L);

        List<CompletableFuture<Long>> debits = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            debits.add(this.ledger.remove("player", ALICE, COIN, 10, LogScope.SPEND, UUID.randomUUID(), "test", "debit"));
        }
        long succeeded = debits.stream().filter(debit -> debit.handle((balance, failure) -> failure == null).join()).count();

        assertEquals(5, succeeded);
        assertEquals(0L, this.wallets.get(ALICE.toString()));
    }

    @Test
    void failedCreditGivesTheDebitBack() {
        this.wallets.put(ALICE.toString(), 50L);
        this.refusedAccount = BOB.toString();

        CompletionException failure = assertThrows(CompletionException.class, () -> this.ledger.transfer(
                "player", ALICE, "player", BOB, COIN, 10, UUID.randomUUID(), "test", "transfer").join());

        assertEquals(500, assertInstanceOf(CentralServerException.class, failure.getCause()).status());
        assertEquals(50L, this.wallets.get(ALICE.toString()));
    }

    /** Plays the central server: refuses to store a balance of {@link #refusedAccount}. */
    private void answer(HttpExchange exchange) throws IOException {
        JsonObject request = JsonParser.parseString(
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        String account = request.get("account_uuid").getAsString();
        String action = request.get("action").getAsString();
        int status = 200;
        if (action.equals("set_wallet")) {
            if (account.equals(this.refusedAccount)) {
                status = 500;
            } else {
                this.wallets.put(account, Long.parseLong(request.get("amount").getAsString()));
            }
        }
        String body = status != 200 ? "{\"error\":{\"code\":\"internal\",\"message\":\"refused\"}}"
                : "{\"wallet\":{\"account_type\":\"player\",\"account_uuid\":\"" + account + "\",\"currency_id\":1,\"amount\":\""
                        + this.wallets.getOrDefault(account, 0L) + "\",\"created_at\":\"" + NOW + "\",\"updated_at\":\"" + NOW + "\"}}";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
