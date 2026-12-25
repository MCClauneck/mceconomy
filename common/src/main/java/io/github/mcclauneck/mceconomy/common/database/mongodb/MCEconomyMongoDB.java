package io.github.mcclauneck.mceconomy.common.database.mongodb;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcclauneck.mceconomy.api.models.Wallet;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * MongoDB implementation of the Economy Database.
 * <p>
 * Account documents live in the shared {@value #ACCOUNTS} collection, the
 * MongoDB counterpart of the shared SQL {@code accounts} table: one document
 * per account, keyed {@code {type}_{uuid}}, with {@code account_type},
 * {@code account_uuid}, {@code created_at} and {@code updated_at}. MongoDB has
 * no foreign keys, so every account-keyed write upserts the account first.
 * <p>
 * Balance changes run in transactions, which MongoDB offers only on a replica
 * set or a sharded cluster.
 */
public class MCEconomyMongoDB implements IEconomyDatabase {

    /** The shared collection every account document lives in. */
    static final String ACCOUNTS = "accounts";

    /** How long closing waits for database work that is still queued or running, in seconds. */
    private static final long CLOSE_SECONDS = 10;
    private static final int THREADS = 10;

    private final MongoClient mongoClient;
    private final MongoDatabase database;

    /** Its own threads, so waiting for the database never holds the ones other plugins share. */
    private final ExecutorService threads = Executors.newFixedThreadPool(THREADS,
        Thread.ofPlatform().daemon().name("MCEconomy database ", 1).factory());

    /**
     * Constructs the MongoDB connection.
     *
     * @param uri The MongoDB connection URI.
     * @param dbName The database name.
     */
    public MCEconomyMongoDB(String uri, String dbName) {
        this.mongoClient = MongoClients.create(uri);
        this.database = mongoClient.getDatabase(dbName);
    }

    @Override
    public CompletableFuture<Void> initialize() {
        // MongoDB creates collections lazily.
        return CompletableFuture.runAsync(() -> {
            Document hello = mongoClient.getDatabase("admin").runCommand(new Document("hello", 1));
            if (!hello.containsKey("setName") && !"isdbgrid".equals(hello.getString("msg"))) {
                throw new IllegalStateException("MCEconomy needs MongoDB to run as a replica set, because balance "
                        + "changes use transactions. One member is enough: start mongod with --replSet and run "
                        + "rs.initiate() once.");
            }
            // Two servers that start together must not both create a currency.
            database.getCollection("economy_currency").createIndex(Indexes.ascending("system_code"),
                new IndexOptions().unique(true));
        }, this.threads);
    }

    @Override
    public CompletableFuture<Void> close() {
        this.threads.shutdown();
        return CompletableFuture.runAsync(() -> {
            try {
                this.threads.awaitTermination(CLOSE_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            mongoClient.close();
        });
    }

    @Override
    public CompletableFuture<Account> createAccount(String accountType, UUID accountUuid) {
        return CompletableFuture.supplyAsync(() -> readAccount(ensureAccount(accountType, accountUuid)), this.threads);
    }

    /**
     * Upserts the shared account document, so every account-keyed write that
     * follows has its account.
     *
     * @return The account document after the upsert.
     */
    private Document ensureAccount(String accountType, UUID accountUuid) {
        MongoCollection<Document> accounts = database.getCollection(ACCOUNTS);
        String id = accountType + "_" + accountUuid.toString();
        return accounts.findOneAndUpdate(
            Filters.eq("_id", id),
            Updates.combine(
                Updates.setOnInsert("account_type", accountType),
                Updates.setOnInsert("account_uuid", accountUuid.toString()),
                Updates.setOnInsert("created_at", Instant.now().toString()),
                Updates.set("updated_at", Instant.now().toString())
            ),
            new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
    }

    /** Maps a shared account document to an {@link Account}. */
    private static Account readAccount(Document doc) {
        return new Account(
            doc.getString("account_type"),
            UUID.fromString(doc.getString("account_uuid")),
            Instant.parse(doc.getString("created_at")),
            Instant.parse(doc.getString("updated_at"))
        );
    }

    @Override
    public CompletableFuture<Optional<Account>> getAccount(String accountType, UUID accountUuid) {
        return CompletableFuture.supplyAsync(() -> {
            MongoCollection<Document> accounts = database.getCollection(ACCOUNTS);
            String id = accountType + "_" + accountUuid.toString();
            Document doc = accounts.find(Filters.eq("_id", id)).first();
            return Optional.ofNullable(doc).map(MCEconomyMongoDB::readAccount);
        }, this.threads);
    }

    @Override
    public CompletableFuture<Currency> createCurrency(String systemCode, String displayName, boolean transferable) {
        return CompletableFuture.supplyAsync(() -> {
            MongoCollection<Document> currencies = database.getCollection("economy_currency");
            Document existing = updateCurrency(currencies, systemCode, displayName, transferable);
            if (existing != null) {
                return readCurrency(existing);
            }

            // Generate an auto-incrementing integer ID for compatibility with the API
            MongoCollection<Document> counters = database.getCollection("counters");
            Document counter = counters.findOneAndUpdate(
                Filters.eq("_id", "currency_id"),
                Updates.inc("seq", 1),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
            );
            int newId = counter.getInteger("seq");

            Document doc = new Document("_id", newId)
                .append("system_code", systemCode)
                .append("display_name", displayName)
                .append("is_transferable", transferable)
                .append("created_at", Instant.now().toString())
                .append("updated_at", Instant.now().toString());

            try {
                currencies.insertOne(doc);
                return readCurrency(doc);
            } catch (MongoWriteException e) {
                if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                    throw e;
                }
                // Another server created it in between.
                return readCurrency(updateCurrency(currencies, systemCode, displayName, transferable));
            }
        }, this.threads);
    }

    /** Updates a currency, and returns {@code null} when there is none with this code. */
    private static Document updateCurrency(MongoCollection<Document> currencies, String systemCode, String displayName, boolean transferable) {
        return currencies.findOneAndUpdate(
            Filters.eq("system_code", systemCode),
            Updates.combine(
                Updates.set("display_name", displayName),
                Updates.set("is_transferable", transferable),
                Updates.set("updated_at", Instant.now().toString())
            ),
            new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
    }

    @Override
    public CompletableFuture<List<Currency>> getAllCurrencies() {
        return CompletableFuture.supplyAsync(() -> {
            List<Currency> list = new ArrayList<>();
            MongoCollection<Document> currencies = database.getCollection("economy_currency");
            for (Document doc : currencies.find()) {
                list.add(readCurrency(doc));
            }
            return list;
        }, this.threads);
    }

    /**
     * Maps a {@code economy_currency} document to a {@link Currency}. Documents
     * written before the transferable flag existed default to transferable.
     */
    private static Currency readCurrency(Document doc) {
        Boolean transferable = doc.getBoolean("is_transferable");
        return new Currency(
            doc.getInteger("_id"),
            doc.getString("system_code"),
            doc.getString("display_name"),
            transferable == null || transferable,
            Instant.parse(doc.getString("created_at")),
            Instant.parse(doc.getString("updated_at"))
        );
    }

    @Override
    public CompletableFuture<Wallet> getWallet(String accountType, UUID accountUuid, int currencyId) {
        return CompletableFuture.supplyAsync(() -> {
            Document stored = database.getCollection("economy_wallet")
                .find(Filters.eq("_id", walletId(accountType, accountUuid, currencyId))).first();
            return readWallet(stored != null ? stored : ensureWallet(accountType, accountUuid, currencyId));
        }, this.threads);
    }

    private static String walletId(String accountType, UUID accountUuid, int currencyId) {
        return accountType + "_" + accountUuid + "_" + currencyId;
    }

    /** Creates the account and its wallet at 0 unless they exist, and returns the wallet document. */
    private Document ensureWallet(String accountType, UUID accountUuid, int currencyId) {
        ensureAccount(accountType, accountUuid);
        return database.getCollection("economy_wallet").findOneAndUpdate(
            Filters.eq("_id", walletId(accountType, accountUuid, currencyId)),
            Updates.combine(
                Updates.setOnInsert("account_type", accountType),
                Updates.setOnInsert("account_uuid", accountUuid.toString()),
                Updates.setOnInsert("currency_id", currencyId),
                Updates.setOnInsert("amount", 0L),
                Updates.setOnInsert("created_at", Instant.now().toString()),
                Updates.setOnInsert("updated_at", Instant.now().toString())
            ),
            new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
    }

    /** Maps an {@code economy_wallet} document to a {@link Wallet}. */
    private static Wallet readWallet(Document doc) {
        return new Wallet(
            doc.getString("account_type"),
            UUID.fromString(doc.getString("account_uuid")),
            doc.getInteger("currency_id"),
            doc.getLong("amount"),
            Instant.parse(doc.getString("created_at")),
            Instant.parse(doc.getString("updated_at"))
        );
    }

    /**
     * {@inheritDoc}
     * <p>
     * The balances change in one transaction, which the driver retries when it
     * collides with another one. Each update holds its condition itself.
     */
    @Override
    public CompletableFuture<List<Long>> changeBalances(int currencyId, List<BalanceChange> changes, TransactionReference reference) {
        return CompletableFuture.supplyAsync(() -> {
            // Outside the transaction: documents created here are harmless when the change is refused.
            for (BalanceChange change : changes) {
                ensureWallet(change.accountType(), change.accountUuid(), currencyId);
            }
            try (ClientSession session = mongoClient.startSession()) {
                return session.withTransaction(() -> applyChanges(session, currencyId, changes, reference));
            }
        }, this.threads);
    }

    /** Updates the wallets, then writes the receipt and the log documents. */
    private List<Long> applyChanges(ClientSession session, int currencyId, List<BalanceChange> changes, TransactionReference reference) {
        MongoCollection<Document> wallets = database.getCollection("economy_wallet");
        for (BalanceChange change : changes) {
            long matched = wallets.updateOne(session,
                Filters.and(
                    Filters.eq("_id", walletId(change.accountType(), change.accountUuid(), currencyId)),
                    Filters.gte("amount", change.minimumBalance()),
                    Filters.lte("amount", change.maximumBalance())
                ),
                Updates.combine(
                    Updates.inc("amount", change.amount()),
                    Updates.set("updated_at", Instant.now().toString())
                )
            ).getMatchedCount();
            if (matched == 0) {
                throw change.refusal();
            }
        }

        BalanceChange first = changes.getFirst();
        insertTransaction(session, first.accountType(), first.accountUuid(), reference.transactionUuid());
        List<Long> balances = new ArrayList<>();
        for (BalanceChange change : changes) {
            insertLog(session, change, currencyId, reference);
            String id = walletId(change.accountType(), change.accountUuid(), currencyId);
            balances.add(wallets.find(session, Filters.eq("_id", id)).first().getLong("amount"));
        }
        return balances;
    }

    @Override
    public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, int currencyId, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        return CompletableFuture.runAsync(() -> {
            ensureAccount(accountType, accountUuid);
            try (ClientSession session = mongoClient.startSession()) {
                insertTransaction(session, accountType, accountUuid, transactionUuid);
                insertLog(session, new BalanceChange(accountType, accountUuid, scope, amount), currencyId,
                    new TransactionReference(transactionUuid, referenceType, referenceId));
            }
        }, this.threads);
    }

    /** Creates the receipt log documents refer to unless it exists; does nothing without a transaction. */
    private void insertTransaction(ClientSession session, String accountType, UUID accountUuid, UUID transactionUuid) {
        if (transactionUuid == null) {
            return;
        }
        database.getCollection("economy_transactions").updateOne(session,
            Filters.eq("_id", transactionUuid.toString()),
            Updates.combine(
                Updates.setOnInsert("account_type", accountType),
                Updates.setOnInsert("account_uuid", accountUuid.toString()),
                Updates.setOnInsert("status", "completed"),
                Updates.setOnInsert("created_at", Instant.now().toString())
            ),
            new UpdateOptions().upsert(true)
        );
    }

    private void insertLog(ClientSession session, BalanceChange change, int currencyId, TransactionReference reference) {
        UUID transactionUuid = reference.transactionUuid();
        database.getCollection("economy_logs").insertOne(session, new Document("account_type", change.accountType())
            .append("account_uuid", change.accountUuid().toString())
            .append("scope", change.scope().toString())
            .append("currency_id", currencyId)
            .append("amount", change.amount())
            .append("transaction_uuid", transactionUuid != null ? transactionUuid.toString() : null)
            .append("reference_type", reference.type())
            .append("reference_id", reference.id())
            .append("created_at", Instant.now().toString()));
    }
}
