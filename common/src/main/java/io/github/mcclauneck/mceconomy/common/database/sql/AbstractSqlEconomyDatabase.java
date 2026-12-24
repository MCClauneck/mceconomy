package io.github.mcclauneck.mceconomy.common.database.sql;

import com.zaxxer.hikari.HikariDataSource;
import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcclauneck.mceconomy.api.models.Wallet;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * The JDBC plumbing the SQL backends share: the Hikari pool, the asynchronous
 * wrapping, and every query whose text is the same in each dialect.
 * <p>
 * A dialect supplies its schema, the statements whose syntax differs (the
 * "insert if absent" and upsert forms and the log insert), and how it binds and reads UUIDs, booleans and timestamps.
 */
public abstract class AbstractSqlEconomyDatabase implements IEconomyDatabase {

    /** Database work on one open connection. */
    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection conn) throws SQLException;
    }

    /** How long closing waits for database work that is still queued or running, in seconds. */
    private static final long CLOSE_SECONDS = 10;

    private final HikariDataSource dataSource;

    /** One thread per connection, so waiting for the database never holds the threads other plugins share. */
    private final ExecutorService threads;

    /** The dialect of the shared {@code accounts} table every account row lives in. */
    private final SharedAccounts accounts;

    /**
     * @param dataSource The configured connection pool.
     * @param accounts   The dialect of the shared {@code accounts} table.
     */
    protected AbstractSqlEconomyDatabase(HikariDataSource dataSource, SharedAccounts accounts) {
        this.dataSource = dataSource;
        this.threads = Executors.newFixedThreadPool(dataSource.getMaximumPoolSize(),
                Thread.ofPlatform().daemon().name("MCEconomy database ", 1).factory());
        this.accounts = accounts;
    }

    /**
     * Creates every economy table (and type) the dialect needs, if it is
     * missing. The shared {@code accounts} table already exists when this runs.
     *
     * @param stmt A statement on an open connection.
     * @throws SQLException When a statement fails.
     */
    protected abstract void createSchema(Statement stmt) throws SQLException;

    /** @return The insert that creates a wallet row at 0 unless it exists (type, uuid, currency id). */
    protected abstract String insertWalletIfAbsentSql();

    /** @return The insert that records a transaction receipt unless it exists (tx uuid, type, uuid). */
    protected abstract String insertTransactionIfAbsentSql();

    /** @return The currency upsert (system code, display name, transferable). */
    protected abstract String upsertCurrencySql();

    /**
     * @return The log insert (type, uuid, scope, currency id, amount, tx uuid,
     *         reference type, reference id).
     */
    protected String insertLogSql() {
        return "INSERT INTO economy_logs (account_type, account_uuid, scope, currency_id, amount, transaction_uuid, reference_type, reference_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    }

    /**
     * Binds a UUID, or SQL {@code NULL} for {@code null}. Stored as text by default.
     */
    protected void bindUuid(PreparedStatement ps, int index, UUID uuid) throws SQLException {
        ps.setString(index, uuid != null ? uuid.toString() : null);
    }

    /** Reads a UUID column. Stored as text by default. */
    protected UUID readUuid(ResultSet rs, String column) throws SQLException {
        return UUID.fromString(rs.getString(column));
    }

    /** Binds a boolean. A native boolean by default. */
    protected void bindBoolean(PreparedStatement ps, int index, boolean value) throws SQLException {
        ps.setBoolean(index, value);
    }

    /** Reads a boolean column. A native boolean by default. */
    protected boolean readBoolean(ResultSet rs, String column) throws SQLException {
        return rs.getBoolean(column);
    }

    /** Reads a timestamp column. A native timestamp by default. */
    protected Instant readInstant(ResultSet rs, String column) throws SQLException {
        return rs.getTimestamp(column).toInstant();
    }

    /** Runs work on a pooled connection, off the calling thread. */
    private <T> CompletableFuture<T> async(SqlWork<T> work) {
        try {
            return CompletableFuture.supplyAsync(() -> {
                try (Connection conn = this.dataSource.getConnection()) {
                    return work.run(conn);
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }, this.threads);
        } catch (RejectedExecutionException e) {
            return CompletableFuture.failedFuture(new IllegalStateException("The economy storage is closed", e));
        }
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return async(conn -> {
            this.accounts.createTable(conn);
            try (Statement stmt = conn.createStatement()) {
                createSchema(stmt);
            }
            return null;
        });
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
            this.dataSource.close();
        });
    }

    @Override
    public CompletableFuture<Account> createAccount(String accountType, UUID accountUuid) {
        return async(conn -> {
            ensureAccount(conn, accountType, accountUuid);
            return findAccount(conn, accountType, accountUuid).orElseThrow();
        });
    }

    /**
     * Inserts the shared {@code accounts} row unless it exists, so every
     * account-keyed write that follows satisfies its foreign key.
     */
    private void ensureAccount(Connection conn, String accountType, UUID accountUuid) throws SQLException {
        this.accounts.ensure(conn, new io.github.mcengine.mclibs.api.account.Account(accountType, accountUuid));
    }

    @Override
    public CompletableFuture<Optional<Account>> getAccount(String accountType, UUID accountUuid) {
        return async(conn -> findAccount(conn, accountType, accountUuid));
    }

    private Optional<Account> findAccount(Connection conn, String accountType, UUID accountUuid) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM accounts WHERE account_type = ? AND account_uuid = ?")) {
            ps.setString(1, accountType);
            bindUuid(ps, 2, accountUuid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new Account(rs.getString("account_type"), readUuid(rs, "account_uuid"),
                                readInstant(rs, "created_at"), readInstant(rs, "updated_at")))
                        : Optional.empty();
            }
        }
    }

    @Override
    public CompletableFuture<Currency> createCurrency(String systemCode, String displayName, boolean transferable) {
        return async(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(upsertCurrencySql())) {
                ps.setString(1, systemCode);
                ps.setString(2, displayName);
                bindBoolean(ps, 3, transferable);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM economy_currency WHERE system_code = ?")) {
                ps.setString(1, systemCode);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return readCurrency(rs);
                    }
                }
            }
            throw new SQLException("Failed to fetch currency.");
        });
    }

    @Override
    public CompletableFuture<List<Currency>> getAllCurrencies() {
        return async(conn -> {
            List<Currency> currencies = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM economy_currency"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    currencies.add(readCurrency(rs));
                }
            }
            return currencies;
        });
    }

    /**
     * Maps the current {@code economy_currency} result-set row to a {@link Currency}.
     */
    private Currency readCurrency(ResultSet rs) throws SQLException {
        return new Currency(rs.getInt("id"), rs.getString("system_code"), rs.getString("display_name"),
                readBoolean(rs, "is_transferable"),
                readInstant(rs, "created_at"), readInstant(rs, "updated_at"));
    }

    @Override
    public CompletableFuture<Wallet> getWallet(String accountType, UUID accountUuid, int currencyId) {
        return async(conn -> {
            Optional<Wallet> stored = readWallet(conn, accountType, accountUuid, currencyId);
            if (stored.isPresent()) {
                return stored.get();
            }
            ensureWallet(conn, accountType, accountUuid, currencyId);
            return readWallet(conn, accountType, accountUuid, currencyId).orElseThrow();
        });
    }

    /** Creates the account and its wallet at 0 unless they exist. */
    private void ensureWallet(Connection conn, String accountType, UUID accountUuid, int currencyId) throws SQLException {
        ensureAccount(conn, accountType, accountUuid);
        try (PreparedStatement ps = conn.prepareStatement(insertWalletIfAbsentSql())) {
            bindWalletKey(ps, 1, accountType, accountUuid, currencyId);
            ps.executeUpdate();
        }
    }

    private Optional<Wallet> readWallet(Connection conn, String accountType, UUID accountUuid, int currencyId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM economy_wallet WHERE account_type = ? AND account_uuid = ? AND currency_id = ?")) {
            bindWalletKey(ps, 1, accountType, accountUuid, currencyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(new Wallet(rs.getString("account_type"), readUuid(rs, "account_uuid"),
                                rs.getInt("currency_id"), rs.getLong("amount"),
                                readInstant(rs, "created_at"), readInstant(rs, "updated_at")))
                        : Optional.empty();
            }
        }
    }

    private void bindWalletKey(PreparedStatement ps, int index, String accountType, UUID accountUuid, int currencyId) throws SQLException {
        ps.setString(index, accountType);
        bindUuid(ps, index + 1, accountUuid);
        ps.setInt(index + 2, currencyId);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The balances change in one transaction. Each update holds its condition
     * itself, so the database decides on the balance it has locked, and wallets
     * are updated in one fixed order, so two opposite transfers cannot deadlock.
     */
    @Override
    public CompletableFuture<List<Long>> changeBalances(int currencyId, List<BalanceChange> changes, TransactionReference reference) {
        return async(conn -> {
            // Outside the transaction: rows created here are harmless when the change is refused.
            for (BalanceChange change : changes) {
                ensureWallet(conn, change.accountType(), change.accountUuid(), currencyId);
            }

            // Without the commit, the pool rolls back when the connection returns to it.
            conn.setAutoCommit(false);
            Applied applied = applyChanges(conn, currencyId, changes, reference);
            try {
                conn.commit();
                return CompletableFuture.completedFuture(applied.balances());
            } catch (SQLException e) {
                if (!applied.newReceipt()) {
                    throw e;
                }
                return balancesIfStored(applied.balances(), reference.transactionUuid(), e);
            }
        }).thenCompose(balances -> balances);
    }

    /**
     * What a transaction did before its commit.
     *
     * @param newReceipt Whether it created the receipt, which then proves that it was stored.
     */
    private record Applied(List<Long> balances, boolean newReceipt) {
    }

    /** Looks on another connection whether a commit whose answer was lost had reached the database. */
    private CompletableFuture<List<Long>> balancesIfStored(List<Long> balances, UUID transactionUuid, SQLException failure) {
        return async(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM economy_transactions WHERE transaction_uuid = ?")) {
                bindUuid(ps, 1, transactionUuid);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw failure;
                    }
                    return balances;
                }
            }
        });
    }

    /** Updates the wallets, then writes the receipt and the log rows. */
    private Applied applyChanges(Connection conn, int currencyId, List<BalanceChange> changes, TransactionReference reference) throws SQLException {
        List<BalanceChange> ordered = new ArrayList<>(changes);
        ordered.sort(Comparator.comparing(BalanceChange::accountType).thenComparing(BalanceChange::accountUuid));
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE economy_wallet SET amount = amount + ?, updated_at = CURRENT_TIMESTAMP "
                        + "WHERE account_type = ? AND account_uuid = ? AND currency_id = ? AND amount BETWEEN ? AND ?")) {
            for (BalanceChange change : ordered) {
                ps.setLong(1, change.amount());
                bindWalletKey(ps, 2, change.accountType(), change.accountUuid(), currencyId);
                ps.setLong(5, change.minimumBalance());
                ps.setLong(6, change.maximumBalance());
                if (ps.executeUpdate() == 0) {
                    throw change.refusal();
                }
            }
        }

        BalanceChange first = changes.getFirst();
        boolean newReceipt = insertTransaction(conn, first.accountType(), first.accountUuid(), reference.transactionUuid());
        List<Long> balances = new ArrayList<>();
        for (BalanceChange change : changes) {
            insertLog(conn, change, currencyId, reference);
            balances.add(readWallet(conn, change.accountType(), change.accountUuid(), currencyId).orElseThrow().amount());
        }
        return new Applied(balances, newReceipt);
    }

    @Override
    public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, int currencyId, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        return async(conn -> {
            ensureAccount(conn, accountType, accountUuid);

            insertTransaction(conn, accountType, accountUuid, transactionUuid);
            insertLog(conn, new BalanceChange(accountType, accountUuid, scope, amount), currencyId,
                    new TransactionReference(transactionUuid, referenceType, referenceId));
            return null;
        });
    }

    /**
     * Creates the receipt log rows refer to unless it exists; does nothing without a transaction.
     *
     * @return Whether the receipt is new.
     */
    private boolean insertTransaction(Connection conn, String accountType, UUID accountUuid, UUID transactionUuid) throws SQLException {
        if (transactionUuid == null) {
            return false;
        }
        try (PreparedStatement ps = conn.prepareStatement(insertTransactionIfAbsentSql())) {
            bindUuid(ps, 1, transactionUuid);
            ps.setString(2, accountType);
            bindUuid(ps, 3, accountUuid);
            return ps.executeUpdate() > 0;
        }
    }

    private void insertLog(Connection conn, BalanceChange change, int currencyId, TransactionReference reference) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(insertLogSql())) {
            ps.setString(1, change.accountType());
            bindUuid(ps, 2, change.accountUuid());
            ps.setString(3, change.scope().toString());
            ps.setInt(4, currencyId);
            ps.setLong(5, change.amount());
            bindUuid(ps, 6, reference.transactionUuid());
            ps.setString(7, reference.type());
            ps.setString(8, reference.id());
            ps.executeUpdate();
        }
    }
}
