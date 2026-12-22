package io.github.mcclauneck.mceconomy.common.balance;

import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.common.database.sqlite.MCEconomySQLite;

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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks on a real SQLite file that balance changes neither lose nor create
 * money. Two ledgers with a pool each stand in for two servers.
 */
class BalanceLedgerTest {

    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();

    @TempDir
    Path folder;

    private MCEconomySQLite firstServer;
    private MCEconomySQLite secondServer;
    private BalanceLedger ledger;
    private BalanceLedger otherLedger;
    private Currency coin;

    @BeforeEach
    void open() {
        File file = this.folder.resolve("economy.db").toFile();
        this.firstServer = new MCEconomySQLite(file);
        this.firstServer.initialize().join();
        this.secondServer = new MCEconomySQLite(file);
        this.ledger = new BalanceLedger(this.firstServer);
        this.otherLedger = new BalanceLedger(this.secondServer);
        this.coin = this.firstServer.createCurrency("coin", "Coin", true).join();
    }

    @AfterEach
    void close() {
        this.firstServer.close().join();
        this.secondServer.close().join();
    }

    @Test
    void concurrentDebitsNeverOverspend() throws SQLException {
        add(ALICE, 100);

        List<CompletableFuture<Long>> debits = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            debits.add(remove(i % 2 == 0 ? this.ledger : this.otherLedger, ALICE, 10));
        }
        long succeeded = debits.stream().filter(debit -> debit.handle((balance, failure) -> failure == null).join()).count();

        assertEquals(10, succeeded);
        assertEquals(0, balance(ALICE));
        assertEquals(0, loggedTotal(ALICE), "the log adds up to the balance");
    }

    @Test
    void concurrentCreditsAreAllKept() {
        List<CompletableFuture<Long>> credits = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            credits.add((i % 2 == 0 ? this.ledger : this.otherLedger)
                    .add("player", ALICE, this.coin, 5, LogScope.RECEIVE, UUID.randomUUID(), "test", "credit"));
        }
        CompletableFuture.allOf(credits.toArray(CompletableFuture[]::new)).join();

        assertEquals(100, balance(ALICE));
    }

    @Test
    void oppositeTransfersKeepTheTotal() throws SQLException {
        add(ALICE, 50);
        add(BOB, 50);

        List<CompletableFuture<Boolean>> transfers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            transfers.add(i % 2 == 0 ? transfer(this.ledger, ALICE, BOB, 7) : transfer(this.otherLedger, BOB, ALICE, 7));
        }
        transfers.forEach(transfer -> transfer.exceptionally(failure -> false).join());

        assertEquals(100, balance(ALICE) + balance(BOB));
        assertEquals(balance(ALICE), loggedTotal(ALICE));
        assertEquals(balance(BOB), loggedTotal(BOB));
    }

    @Test
    void insufficientFundsChangeNothing() throws SQLException {
        add(ALICE, 30);

        assertInstanceOf(IllegalStateException.class, failureOf(remove(this.ledger, ALICE, 31)));
        assertInstanceOf(IllegalStateException.class, failureOf(transfer(this.ledger, ALICE, BOB, 31)));

        assertEquals(30, balance(ALICE));
        assertEquals(0, balance(BOB));
        assertEquals(1, logRows(), "only the first credit is logged");
    }

    @Test
    void failedCreditRollsBackTheDebit() throws SQLException {
        add(ALICE, 30);
        add(BOB, Long.MAX_VALUE);

        assertInstanceOf(ArithmeticException.class, failureOf(transfer(this.ledger, ALICE, BOB, 10)));

        assertEquals(30, balance(ALICE));
        assertEquals(Long.MAX_VALUE, balance(BOB));
        assertEquals(2, logRows());
    }

    @Test
    void setLogsTheDifference() throws SQLException {
        add(ALICE, 30);

        assertEquals(12, set(ALICE, 12));
        assertEquals(12, set(ALICE, 12));

        assertEquals(12, loggedTotal(ALICE));
        assertEquals(2, logRows(), "an unchanged balance is not logged");
    }

    private void add(UUID account, long amount) {
        this.ledger.add("player", account, this.coin, amount, LogScope.RECEIVE, UUID.randomUUID(), "test", "add").join();
    }

    private long set(UUID account, long balance) {
        return this.ledger.set("player", account, this.coin, balance, LogScope.RECEIVE, UUID.randomUUID(), "test", "set").join();
    }

    private CompletableFuture<Long> remove(BalanceLedger from, UUID account, long amount) {
        return from.remove("player", account, this.coin, amount, LogScope.SPEND, UUID.randomUUID(), "test", "remove");
    }

    private CompletableFuture<Boolean> transfer(BalanceLedger from, UUID sender, UUID receiver, long amount) {
        return from.transfer("player", sender, "player", receiver, this.coin, amount, UUID.randomUUID(), "test", "transfer");
    }

    private long balance(UUID account) {
        return this.ledger.balance("player", account, this.coin).join();
    }

    private static Throwable failureOf(CompletableFuture<?> future) {
        return assertThrows(CompletionException.class, future::join).getCause();
    }

    private long loggedTotal(UUID account) throws SQLException {
        return query("SELECT COALESCE(SUM(amount), 0) FROM economy_logs WHERE account_uuid = '" + account + "'");
    }

    private long logRows() throws SQLException {
        return query("SELECT COUNT(*) FROM economy_logs");
    }

    private long query(String sql) throws SQLException {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + this.folder.resolve("economy.db"));
             Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
