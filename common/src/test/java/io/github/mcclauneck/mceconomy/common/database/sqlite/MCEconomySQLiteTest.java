package io.github.mcclauneck.mceconomy.common.database.sqlite;

import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcclauneck.mceconomy.api.models.Wallet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Round-trips every query of the shared SQL plumbing against a real SQLite
 * file, so the dialect hooks (integer booleans, text timestamps and UUIDs,
 * {@code INSERT OR IGNORE}) stay wired to the right statements.
 */
class MCEconomySQLiteTest {

    @TempDir
    Path folder;

    private MCEconomySQLite database;

    @BeforeEach
    void open() {
        this.database = new MCEconomySQLite(new File(this.folder.toFile(), "economy.db"));
        this.database.initialize().join();
    }

    @AfterEach
    void close() {
        this.database.close().join();
    }

    @Test
    void createsTheFolderOfTheFile() {
        File file = this.folder.resolve("plugins/MCEconomy/economy.db").toFile();
        MCEconomySQLite fresh = new MCEconomySQLite(file);
        fresh.initialize().join();
        fresh.close().join();
        assertTrue(file.isFile());
    }

    @Test
    void upsertsCurrencyAndReadsItBack() {
        Currency created = this.database.createCurrency("gold", "Gold", true).join();
        assertEquals("gold", created.systemCode());
        assertTrue(created.transferable());

        Currency updated = this.database.createCurrency("gold", "Gold Coin", false).join();
        assertEquals(created.id(), updated.id(), "the upsert keeps the row");
        assertEquals("Gold Coin", updated.displayName());
        assertFalse(updated.transferable());
        assertEquals(1, this.database.getAllCurrencies().join().size());
    }

    @Test
    void createsAccountAndWalletOnFirstRead() {
        UUID account = UUID.randomUUID();
        assertTrue(this.database.getAccount("player", account).join().isEmpty());

        Currency coin = this.database.createCurrency("coin", "Coin", true).join();
        Wallet wallet = this.database.getWallet("player", account, coin.id()).join();
        assertEquals(0L, wallet.amount());
        assertEquals(account, wallet.accountUuid());
        assertTrue(this.database.getAccount("player", account).join().isPresent());

        List<Long> balances = this.database.changeBalances(coin.id(),
                List.of(new BalanceChange("player", account, LogScope.RECEIVE, 250L)),
                new TransactionReference(null, "test", "a")).join();
        assertEquals(List.of(250L), balances);
        assertEquals(250L, this.database.getWallet("player", account, coin.id()).join().amount());
    }

    @Test
    void readsTimestampsAsUtc() {
        TimeZone original = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Bangkok"));
        try {
            Instant created = this.database.createAccount("player", UUID.randomUUID()).join().createdAt();
            assertTrue(Duration.between(created, Instant.now()).abs().toMinutes() < 5, created.toString());
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    void enforcesForeignKeys() {
        assertThrows(CompletionException.class, () -> this.database.insertLog(
                "player", UUID.randomUUID(), LogScope.RECEIVE, 404, 1L, null, "test", "unknown currency").join());
    }

    @Test
    void writesLogsWithAndWithoutTransaction() {
        UUID account = UUID.randomUUID();
        Currency coin = this.database.createCurrency("coin", "Coin", true).join();
        this.database.createAccount("player", account).join();

        UUID transaction = UUID.randomUUID();
        this.database.insertLog("player", account, LogScope.RECEIVE, coin.id(), 10L, transaction, "test", "a").join();
        this.database.insertLog("player", account, LogScope.SEND, coin.id(), -10L, transaction, "test", "b").join();
        this.database.insertLog("player", account, LogScope.SPEND, coin.id(), -1L, null, "test", "c").join();
    }

    @Test
    void createsTheSharedAccountsTableAndNoPrivateOne() throws SQLException {
        Set<String> tables = new HashSet<>();
        try (Connection conn = openFile(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
            while (rs.next()) {
                tables.add(rs.getString("name"));
            }
        }
        assertTrue(tables.contains("accounts"), tables.toString());
        assertFalse(tables.contains("economy_account"), tables.toString());
        assertFalse(tables.contains("account_property"), tables.toString());
    }

    @Test
    void everyAccountKeyedTableReferencesAccounts() throws SQLException {
        for (String table : new String[] {"economy_wallet", "economy_transactions", "economy_logs"}) {
            Set<String> referenced = new HashSet<>();
            try (Connection conn = openFile(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA foreign_key_list(" + table + ")")) {
                while (rs.next()) {
                    referenced.add(rs.getString("table") + "." + rs.getString("from") + "->" + rs.getString("to"));
                }
            }
            assertTrue(referenced.contains("accounts.account_type->account_type"), table + " " + referenced);
            assertTrue(referenced.contains("accounts.account_uuid->account_uuid"), table + " " + referenced);
        }
    }

    @Test
    void logsAnAccountWrittenForTheFirstTime() {
        UUID account = UUID.randomUUID();
        Currency coin = this.database.createCurrency("coin", "Coin", true).join();

        this.database.insertLog("player", account, LogScope.RECEIVE, coin.id(), 5L, UUID.randomUUID(), "test", "first").join();

        assertTrue(this.database.getAccount("player", account).join().isPresent(), "the account row is inserted first");
    }

    @Test
    void reusesAnAccountsTableAnotherPluginCreated() {
        UUID account = UUID.randomUUID();
        this.database.createAccount("player", account).join();
        this.database.close().join();

        // A second start, as when MCMultiverse or MCRealm created the table first.
        this.database = new MCEconomySQLite(new File(this.folder.toFile(), "economy.db"));
        this.database.initialize().join();

        assertTrue(this.database.getAccount("player", account).join().isPresent());
    }

    private Connection openFile() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + new File(this.folder.toFile(), "economy.db").getAbsolutePath());
    }
}
