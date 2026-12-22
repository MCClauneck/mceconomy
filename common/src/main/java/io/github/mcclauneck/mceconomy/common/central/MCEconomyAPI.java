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

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Remote implementation of the Economy Database backed by the MCEngine
 * server-expressjs central API.
 * <p>
 * Instead of talking to a local relational store, this backend forwards every
 * operation to the {@code POST /api/economy} endpoint over HTTP. It implements
 * {@link IEconomyDatabase} so it can be used interchangeably with the local
 * database backends through {@link io.github.mcclauneck.mceconomy.common.MCEconomyProvider}.
 */
public class MCEconomyAPI implements IEconomyDatabase {

    /** The one endpoint; the {@code action} field of the body selects the operation. */
    private static final String PATH = "/api/economy";

    /** One account's wallet in the currency being changed. */
    private record WalletKey(String accountType, UUID accountUuid) {
        static WalletKey of(BalanceChange change) {
            return new WalletKey(change.accountType(), change.accountUuid());
        }
    }

    private final CentralHttpClient client;

    /** The last balance change sent, which the next one waits for. Guarded by {@code this}. */
    private CompletableFuture<?> lastChange = CompletableFuture.completedFuture(null);

    /**
     * Constructs the central server backend.
     *
     * @param baseUrl        The base URL of the central server (e.g. {@code https://server.com}).
     * @param apiToken       The Bearer token used to authenticate against the server.
     * @param timeoutSeconds The per-request HTTP timeout, in seconds.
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
        return this.client.send("POST", PATH, body).thenApply(response -> {
            if (response.statusCode() / 100 != 2) {
                throw new CentralServerException("POST", PATH, response.statusCode());
            }
            return JsonParser.parseString(response.body()).getAsJsonObject();
        });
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
    public synchronized CompletableFuture<Void> close() {
        // A change already on its way finishes first; the request timeout bounds the wait.
        return this.lastChange.handle((result, failure) -> null).thenRunAsync(this.client::close);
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
     * The server has no action that changes a balance conditionally or two
     * wallets at once. The changes of this server therefore run one after the
     * other, funds are checked before anything is written, and a failure on the
     * way writes the old balances back. A change another game server makes to the
     * same wallet between the read and the write is still overwritten.
     */
    @Override
    public synchronized CompletableFuture<List<Long>> changeBalances(int currencyId, List<BalanceChange> changes, TransactionReference reference) {
        CompletableFuture<List<Long>> result = this.lastChange.handle((previous, failure) -> null)
                .thenCompose(ignored -> applyChanges(currencyId, changes, reference));
        this.lastChange = result;
        return result;
    }

    private CompletableFuture<List<Long>> applyChanges(int currencyId, List<BalanceChange> changes, TransactionReference reference) {
        Map<WalletKey, Long> before = new LinkedHashMap<>();
        CompletableFuture<Void> read = CompletableFuture.completedFuture(null);
        for (BalanceChange change : changes) {
            read = read.thenCompose(ignored -> getWallet(change.accountType(), change.accountUuid(), currencyId))
                    .thenAccept(wallet -> before.put(WalletKey.of(change), wallet.amount()));
        }

        return read.thenCompose(ignored -> {
            Map<WalletKey, Long> after = new LinkedHashMap<>(before);
            for (BalanceChange change : changes) {
                long balance = after.get(WalletKey.of(change));
                if (balance < change.minimumBalance() || balance > change.maximumBalance()) {
                    throw change.refusal();
                }
                after.put(WalletKey.of(change), balance + change.amount());
            }

            CompletableFuture<Void> write = setWallets(currencyId, after);
            for (BalanceChange change : changes) {
                write = write.thenCompose(done -> insertLog(change.accountType(), change.accountUuid(), change.scope(),
                        currencyId, change.amount(), reference.transactionUuid(), reference.type(), reference.id()));
            }
            return write
                    .exceptionallyCompose(failure -> setWallets(currencyId, before).handle((done, restoreFailure) -> {
                        if (restoreFailure != null) {
                            failure.addSuppressed(restoreFailure);
                        }
                        throw failure instanceof CompletionException e ? e : new CompletionException(failure);
                    }))
                    .thenApply(done -> changes.stream().map(change -> after.get(WalletKey.of(change))).toList());
        });
    }

    /** Writes absolute balances, one after the other. */
    private CompletableFuture<Void> setWallets(int currencyId, Map<WalletKey, Long> balances) {
        CompletableFuture<Void> written = CompletableFuture.completedFuture(null);
        for (Map.Entry<WalletKey, Long> wallet : balances.entrySet()) {
            written = written.thenCompose(ignored -> setWallet(wallet.getKey(), currencyId, wallet.getValue()));
        }
        return written;
    }

    private CompletableFuture<Void> setWallet(WalletKey wallet, int currencyId, long newAmount) {
        JsonObject body = new JsonObject();
        body.addProperty("action", "set_wallet");
        body.addProperty("account_type", wallet.accountType());
        body.addProperty("account_uuid", wallet.accountUuid().toString());
        body.addProperty("currency_id", currencyId);
        body.addProperty("amount", Long.toString(newAmount));
        return post(body).thenApply(json -> null);
    }

    @Override
    public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, int currencyId, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        JsonObject body = new JsonObject();
        body.addProperty("action", "insert_log");
        body.addProperty("account_type", accountType);
        body.addProperty("account_uuid", accountUuid.toString());
        body.addProperty("scope", scope.toString());
        body.addProperty("currency_id", currencyId);
        body.addProperty("amount", Long.toString(amount));
        body.addProperty("transaction_uuid", transactionUuid != null ? transactionUuid.toString() : null);
        body.addProperty("reference_type", referenceType);
        body.addProperty("reference_id", referenceId);
        return post(body).thenApply(json -> null);
    }
}
