package io.github.mcclauneck.mceconomy.common.central;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcclauneck.mceconomy.api.models.Wallet;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.central.CentralServerException;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Remote implementation of the Economy Database backed by the MCEngine
 * server-axum central API.
 * <p>
 * Instead of talking to a local relational store, this backend forwards every
 * operation to the {@code POST /api/economy} endpoint over HTTP. It implements
 * {@link IEconomyDatabase} so it can be used interchangeably with the local
 * database backends through {@link io.github.mcclauneck.mceconomy.common.MCEconomyProvider}.
 */
public class MCEconomyAPI implements IEconomyDatabase {

    /** The one endpoint; the {@code action} field of the body selects the operation. */
    private static final String PATH = "/api/economy";

    private static final int CONFLICT = 409;

    /** How long a stopping server waits for the changes on their way, in seconds. */
    private static final long CLOSE_SECONDS = 10;

    private final CentralHttpClient client;

    /** The balance changes the server has not answered yet. */
    private final Set<CompletableFuture<?>> running = ConcurrentHashMap.newKeySet();

    /**
     * Constructs the central server backend.
     *
     * @param baseUrl        The base URL of the central server (e.g. {@code https://server.com}).
     * @param apiToken       An API key the server issued, which signs each request, or its master key.
     * @param timeoutSeconds The per-request HTTP timeout, in seconds.
     * @throws IllegalArgumentException When the URL is not https, except http to this machine.
     */
    public MCEconomyAPI(String baseUrl, String apiToken, int timeoutSeconds) {
        this.client = new CentralHttpClient(baseUrl, apiToken, Duration.ofSeconds(timeoutSeconds));
    }

    /**
     * Sends a JSON payload to the economy endpoint and returns the parsed response body.
     *
     * @param body The request payload describing the action and its arguments.
     * @return A CompletableFuture containing the parsed JSON response object, failed
     *         with {@link CentralServerException} when the server refuses the request.
     */
    private CompletableFuture<JsonObject> post(JsonObject body) {
        return this.client.send("POST", PATH, body).thenApply(MCEconomyAPI::parse);
    }

    private static JsonObject parse(HttpResponse<String> response) {
        if (response.statusCode() / 100 != 2) {
            throw new CentralServerException("POST", PATH, response.statusCode());
        }
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    /**
     * Parses an {@link Account} from its JSON representation.
     */
    private static Account parseAccount(JsonObject json) {
        return new Account(
                json.get("account_type").getAsString(),
                UUID.fromString(json.get("account_uuid").getAsString()),
                Instant.parse(json.get("created_at").getAsString()),
                Instant.parse(json.get("updated_at").getAsString())
        );
    }

    /**
     * Parses a {@link Currency} from its JSON representation. Responses from
     * servers that predate the transferable flag default to transferable.
     */
    private static Currency parseCurrency(JsonObject json) {
        JsonElement transferable = json.get("is_transferable");
        return new Currency(
                json.get("id").getAsInt(),
                json.get("system_code").getAsString(),
                json.get("display_name").getAsString(),
                transferable == null || transferable.isJsonNull() || transferable.getAsBoolean(),
                Instant.parse(json.get("created_at").getAsString()),
                Instant.parse(json.get("updated_at").getAsString())
        );
    }

    /**
     * Parses a {@link Wallet} from its JSON representation.
     */
    private static Wallet parseWallet(JsonObject json) {
        return new Wallet(
                json.get("account_type").getAsString(),
                UUID.fromString(json.get("account_uuid").getAsString()),
                json.get("currency_id").getAsInt(),
                Long.parseLong(json.get("amount").getAsString()),
                Instant.parse(json.get("created_at").getAsString()),
                Instant.parse(json.get("updated_at").getAsString())
        );
    }

    @Override
    public CompletableFuture<Void> initialize() {
        // The remote server provisions its own schema on startup.
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.allOf(this.running.toArray(CompletableFuture[]::new))
                .orTimeout(CLOSE_SECONDS, TimeUnit.SECONDS)
                .handle((result, failure) -> null)
                .thenRunAsync(this.client::close);
    }

    @Override
    public CompletableFuture<Account> createAccount(String accountType, UUID accountUuid) {
        JsonObject body = new JsonObject();
        body.addProperty("action", "create_account");
        body.addProperty("account_type", accountType);
        body.addProperty("account_uuid", accountUuid.toString());
        return post(body).thenApply(json -> parseAccount(json.getAsJsonObject("account")));
    }

    @Override
    public CompletableFuture<Optional<Account>> getAccount(String accountType, UUID accountUuid) {
        JsonObject body = new JsonObject();
        body.addProperty("action", "get_account");
        body.addProperty("account_type", accountType);
        body.addProperty("account_uuid", accountUuid.toString());
        return post(body).thenApply(json -> {
            JsonElement account = json.get("account");
            if (account == null || account.isJsonNull()) {
                return Optional.empty();
            }
            return Optional.of(parseAccount(account.getAsJsonObject()));
        });
    }

    @Override
    public CompletableFuture<Currency> createCurrency(String systemCode, String displayName, boolean transferable) {
        JsonObject body = new JsonObject();
        body.addProperty("action", "create_currency");
        body.addProperty("system_code", systemCode);
        body.addProperty("display_name", displayName);
        body.addProperty("is_transferable", transferable);
        return post(body).thenApply(json -> parseCurrency(json.getAsJsonObject("currency")));
    }

    @Override
    public CompletableFuture<List<Currency>> getAllCurrencies() {
        JsonObject body = new JsonObject();
        body.addProperty("action", "get_currencies");
        return post(body).thenApply(json -> {
            List<Currency> currencies = new ArrayList<>();
            JsonArray array = json.getAsJsonArray("currencies");
            for (JsonElement element : array) {
                currencies.add(parseCurrency(element.getAsJsonObject()));
            }
            return currencies;
        });
    }

    @Override
    public CompletableFuture<Wallet> getWallet(String accountType, UUID accountUuid, int currencyId) {
        JsonObject body = new JsonObject();
        body.addProperty("action", "get_wallet");
        body.addProperty("account_type", accountType);
        body.addProperty("account_uuid", accountUuid.toString());
        body.addProperty("currency_id", currencyId);
        return post(body).thenApply(json -> parseWallet(json.getAsJsonObject("wallet")));
    }

    /**
     * {@inheritDoc}
     * <p>
     * The server applies the whole request in one transaction. Each call has an
     * operation id of its own, so a repeat after a lost answer changes nothing.
     */
    @Override
    public CompletableFuture<List<Long>> changeBalances(int currencyId, List<BalanceChange> changes, TransactionReference reference) {
        return change(currencyId, changes, changes, reference);
    }

    /** {@inheritDoc} It is sent as a change of 0, which the server logs like any other. */
    @Override
    public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, int currencyId, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        return change(currencyId,
                List.of(new BalanceChange(accountType, accountUuid, scope, 0)),
                List.of(new BalanceChange(accountType, accountUuid, scope, amount)),
                new TransactionReference(transactionUuid, referenceType, referenceId)).thenApply(balances -> null);
    }

    private CompletableFuture<List<Long>> change(int currencyId, List<BalanceChange> changes, List<BalanceChange> logs, TransactionReference reference) {
        JsonArray changeRows = new JsonArray();
        changes.forEach(change -> changeRows.add(walletAmount(currencyId, change)));
        JsonArray logRows = new JsonArray();
        logs.forEach(log -> logRows.add(logRow(currencyId, log, reference)));

        JsonObject body = new JsonObject();
        body.addProperty("action", "change_balances");
        body.addProperty("operation_id", UUID.randomUUID().toString());
        body.add("changes", changeRows);
        body.add("logs", logRows);
        return track(RepeatedChange.send(() -> this.client.send("POST", PATH, body)
                .thenApply(response -> readBalances(response, changes))));
    }

    /** A wallet and a signed amount. Without other limits the server keeps a balance from 0 to the largest long. */
    private static JsonObject walletAmount(int currencyId, BalanceChange change) {
        JsonObject entry = new JsonObject();
        entry.addProperty("account_type", change.accountType());
        entry.addProperty("account_uuid", change.accountUuid().toString());
        entry.addProperty("currency_id", currencyId);
        entry.addProperty("amount", Long.toString(change.amount()));
        return entry;
    }

    private static JsonObject logRow(int currencyId, BalanceChange change, TransactionReference reference) {
        JsonObject log = walletAmount(currencyId, change);
        log.addProperty("scope", change.scope().toString());
        log.addProperty("transaction_uuid", reference.transactionUuid() != null ? reference.transactionUuid().toString() : null);
        log.addProperty("reference_type", reference.type());
        log.addProperty("reference_id", reference.id());
        return log;
    }

    private static List<Long> readBalances(HttpResponse<String> response, List<BalanceChange> changes) {
        if (response.statusCode() == CONFLICT && response.body().contains("balance_refused")) {
            // The server does not name the wallet. A debit without funds is the usual reason.
            throw changes.stream().filter(change -> change.amount() < 0).findFirst().orElse(changes.getFirst()).refusal();
        }
        List<Long> balances = new ArrayList<>();
        for (JsonElement wallet : parse(response).getAsJsonArray("wallets")) {
            balances.add(parseWallet(wallet.getAsJsonObject()).amount());
        }
        return balances;
    }

    /** Remembers a change until it ends, so {@link #close()} can wait for it. */
    private <T> CompletableFuture<T> track(CompletableFuture<T> change) {
        this.running.add(change);
        change.whenComplete((result, failure) -> this.running.remove(change));
        return change;
    }
}
