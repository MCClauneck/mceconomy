package io.github.mcclauneck.mceconomy.common.database.sql;

import com.zaxxer.hikari.HikariDataSource;
import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.Wallet;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The JDBC plumbing the SQL backends share: the Hikari pool, the asynchronous
 * wrapping, and every query whose text is the same in each dialect.
 * <p>
 * A dialect supplies its schema, the statements whose syntax differs (the
 * "insert if absent" and upsert forms, the log insert, the wallet update), and
 * how it binds and reads UUIDs, booleans and timestamps.
 */
public abstract class AbstractSqlEconomyDatabase implements IEconomyDatabase {

    /** Database work on one open connection. */
    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection conn) throws SQLException;
    }

    private final HikariDataSource dataSource;

    /** The dialect of the shared {@code accounts} table every account row lives in. */
    private final SharedAccounts accounts;

    /**
     * @param dataSource The configured connection pool.
     * @param accounts   The dialect of the shared {@code accounts} table.
     */
    protected AbstractSqlEconomyDatabase(HikariDataSource dataSource, SharedAccounts accounts) {
        this.dataSource = dataSource;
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

    /** @return The update that sets a wallet's amount (amount, type, uuid, currency id). */
    protected abstract String updateWalletSql();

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
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = this.dataSource.getConnection()) {
                return work.run(conn);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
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
        return CompletableFuture.runAsync(dataSource::close);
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
            ensureWallet(conn, accountType, accountUuid, currencyId);
            return readWallet(conn, accountType, accountUuid, currencyId);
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

    private Wallet readWallet(Connection conn, String accountType, UUID accountUuid, int currencyId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM economy_wallet WHERE account_type = ? AND account_uuid = ? AND currency_id = ?")) {
            bindWalletKey(ps, 1, accountType, accountUuid, currencyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Wallet(rs.getString("account_type"), readUuid(rs, "account_uuid"),
                            rs.getInt("currency_id"), rs.getLong("amount"),
                            readInstant(rs, "created_at"), readInstant(rs, "updated_at"));
                }
                throw new SQLException("Wallet retrieval failed.");
            }
        }
    }

    private void bindWalletKey(PreparedStatement ps, int index, String accountType, UUID accountUuid, int currencyId) throws SQLException {
        ps.setString(index, accountType);
        bindUuid(ps, index + 1, accountUuid);
        ps.setInt(index + 2, currencyId);
    }

    @Override
    public CompletableFuture<Wallet> setWalletBalance(String accountType, UUID accountUuid, int currencyId, long newAmount) {
        return async(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(updateWalletSql())) {
                ps.setLong(1, newAmount);
                bindWalletKey(ps, 2, accountType, accountUuid, currencyId);
                ps.executeUpdate();
            }
            ensureWallet(conn, accountType, accountUuid, currencyId);
            return readWallet(conn, accountType, accountUuid, currencyId);
        });
    }

    @Override
    public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, int currencyId, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        return async(conn -> {
            ensureAccount(conn, accountType, accountUuid);

            // The log row references the transaction receipt, if one is given
            if (transactionUuid != null) {
                try (PreparedStatement ps = conn.prepareStatement(insertTransactionIfAbsentSql())) {
                    bindUuid(ps, 1, transactionUuid);
                    ps.setString(2, accountType);
                    bindUuid(ps, 3, accountUuid);
                    ps.executeUpdate();
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insertLogSql())) {
                ps.setString(1, accountType);
                bindUuid(ps, 2, accountUuid);
                ps.setString(3, scope.toString());
                ps.setInt(4, currencyId);
                ps.setLong(5, amount);
                bindUuid(ps, 6, transactionUuid);
                ps.setString(7, referenceType);
                ps.setString(8, referenceId);
                ps.executeUpdate();
            }
            return null;
        });
    }
}
