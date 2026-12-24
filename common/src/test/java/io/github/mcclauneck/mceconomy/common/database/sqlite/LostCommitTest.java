package io.github.mcclauneck.mceconomy.common.database.sqlite;

import com.zaxxer.hikari.HikariDataSource;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks a change whose commit fails, once after it was stored and once before. */
class LostCommitTest {

    private static final UUID ALICE = UUID.randomUUID();

    @TempDir
    Path folder;

    private MCEconomySQLite database;
    private volatile boolean failing;
    private volatile boolean stored;
    private int coin;

    @BeforeEach
    void open() {
        HikariDataSource pool = new HikariDataSource() {
            @Override
            public Connection getConnection() throws SQLException {
                Connection real = super.getConnection();
                return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Connection.class},
                        (proxy, method, args) -> {
                            boolean lost = failing && method.getName().equals("commit");
                            try {
                                Object result = lost && !stored ? null : method.invoke(real, args);
                                if (lost) {
                                    throw new SQLException("The connection broke");
                                }
                                return result;
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        });
            }
        };
        pool.setDriverClassName("org.sqlite.JDBC");
        pool.setJdbcUrl("jdbc:sqlite:" + this.folder.resolve("economy.db"));
        pool.setMaximumPoolSize(1);
        this.database = new MCEconomySQLite(pool, SharedAccounts.SQLITE);
        this.database.initialize().join();
        this.coin = this.database.createCurrency("coin", "Coin", true).join().id();
    }

    @AfterEach
    void close() {
        this.database.close().join();
    }

    @Test
    void aStoredChangeIsReportedAsDone() {
        this.failing = true;
        this.stored = true;
        assertEquals(List.of(10L), add());
        assertEquals(10L, balance());
    }

    @Test
    void aChangeThatWasNotStoredFails() {
        this.failing = true;
        this.stored = false;
        assertThrows(CompletionException.class, this::add);
        this.failing = false;
        assertEquals(0L, balance());
    }

    private List<Long> add() {
        return this.database.changeBalances(this.coin, List.of(new BalanceChange("player", ALICE, LogScope.RECEIVE, 10)),
                new TransactionReference(UUID.randomUUID(), "test", "credit")).join();
    }

    private long balance() {
        return this.database.getWallet("player", ALICE, this.coin).join().amount();
    }
}
