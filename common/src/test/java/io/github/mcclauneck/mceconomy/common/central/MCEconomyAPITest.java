package io.github.mcclauneck.mceconomy.common.central;

import com.google.gson.JsonElement;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks the balance changes against a stand-in for the central server that applies each operation id once. */
class MCEconomyAPITest {

    private static final String NOW = "2026-12-22T00:00:00.000Z";
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();
    private static final Currency COIN = new Currency(1, "coin", "Coin", true, Instant.EPOCH, Instant.EPOCH);

    private final Map<String, Long> wallets = new HashMap<>();
    private final List<String> operations = new ArrayList<>();
    private final List<JsonObject> logs = new ArrayList<>();
    /** The statuses of the next answers, given after the change was applied. */
    private final List<Integer> lostAnswers = new ArrayList<>();
    private int requests;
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
    void aTransferIsOneRequestWithItsLogs() {
        this.wallets.put(ALICE.toString(), 50L);

        this.ledger.transfer("player", ALICE, "player", BOB, COIN, 10, UUID.randomUUID(), "test", "transfer").join();

        assertEquals(1, this.requests);
        assertEquals(40L, this.wallets.get(ALICE.toString()));
        assertEquals(10L, this.wallets.get(BOB.toString()));
        assertEquals(List.of("send", "receive"), this.logs.stream().map(log -> log.get("scope").getAsString()).toList());
    }

    @Test
    void aChangeWhoseAnswerWasLostIsSentAgainAndAppliedOnce() {
        this.lostAnswers.add(500);

        assertEquals(10L, add(10));

        assertEquals(2, this.requests);
        assertEquals(1, this.operations.size());
        assertEquals(10L, this.wallets.get(ALICE.toString()));
        // The next change is not a repeat of this one.
        assertEquals(20L, add(10));
    }

    @Test
    void aRefusedDebitIsNotSentAgain() {
        CompletionException failure = assertThrows(CompletionException.class, () -> this.ledger.remove(
                "player", ALICE, COIN, 10, LogScope.SPEND, null, "test", "debit").join());

        assertInstanceOf(IllegalStateException.class, failure.getCause());
        assertEquals(1, this.requests);
    }

    @Test
    void aWrongKeyFailsAtOnce() {
        this.lostAnswers.add(401);

        CompletionException failure = assertThrows(CompletionException.class, () -> add(10));

        assertEquals(401, assertInstanceOf(CentralServerException.class, failure.getCause()).status());
        assertEquals(1, this.requests);
    }

    @Test
    void aLogAloneChangesNoBalance() {
        this.database.insertLog("player", ALICE, LogScope.DONATE, 1, 7, null, "test", "log").join();

        assertEquals(0L, this.wallets.get(ALICE.toString()));
        assertEquals("7", this.logs.getFirst().get("amount").getAsString());
    }

    private long add(long amount) {
        return this.ledger.add("player", ALICE, COIN, amount, LogScope.RECEIVE, null, "test", "credit").join();
    }

    private synchronized void answer(HttpExchange exchange) throws IOException {
        JsonObject request = JsonParser.parseString(
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        this.requests++;
        assertEquals("change_balances", request.get("action").getAsString());
        int status = apply(request);
        if (!this.lostAnswers.isEmpty()) {
            status = this.lostAnswers.removeFirst();
        }
        List<String> answered = new ArrayList<>();
        for (JsonElement change : request.getAsJsonArray("changes")) {
            String account = change.getAsJsonObject().get("account_uuid").getAsString();
            answered.add("{\"account_type\":\"player\",\"account_uuid\":\"" + account + "\",\"currency_id\":1,\"amount\":\""
                    + this.wallets.getOrDefault(account, 0L) + "\",\"created_at\":\"" + NOW + "\",\"updated_at\":\"" + NOW + "\"}");
        }
        String body = status == 200 ? "{\"applied\":true,\"wallets\":" + answered + "}"
                : "{\"error\":{\"code\":\"" + (status == 409 ? "balance_refused" : "internal") + "\",\"message\":\"\"}}";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /** Applies an operation it does not know yet, all of it or nothing. */
    private int apply(JsonObject request) {
        String operation = request.get("operation_id").getAsString();
        if (this.operations.contains(operation)) {
            return 200;
        }
        Map<String, Long> after = new HashMap<>(this.wallets);
        for (JsonElement element : request.getAsJsonArray("changes")) {
            JsonObject change = element.getAsJsonObject();
            if (after.merge(change.get("account_uuid").getAsString(), change.get("amount").getAsLong(), Long::sum) < 0) {
                return 409;
            }
        }
        this.wallets.putAll(after);
        this.operations.add(operation);
        request.getAsJsonArray("logs").forEach(log -> this.logs.add(log.getAsJsonObject()));
        return 200;
    }
}
