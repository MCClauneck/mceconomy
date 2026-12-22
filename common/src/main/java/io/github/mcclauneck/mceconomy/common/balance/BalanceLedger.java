package io.github.mcclauneck.mceconomy.common.balance;

import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcclauneck.mceconomy.api.models.Wallet;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and moves wallet balances.
 * <p>
 * Every write is one {@link IEconomyDatabase#changeBalances} call, which
 * applies the balance changes and their log rows together or not at all. The
 * ledger never computes a new balance from one it read earlier.
 */
public class BalanceLedger {

    private final IEconomyDatabase database;

    /**
     * @param database The database the wallets and logs are stored in.
     */
    public BalanceLedger(IEconomyDatabase database) {
        this.database = database;
    }

    /**
     * @return The wallet's balance, or {@code 0} when {@code currency} is {@code null}.
     */
    public CompletableFuture<Long> balance(String accountType, UUID accountUuid, Currency currency) {
        if (currency == null) return CompletableFuture.completedFuture(0L);
        return this.database.getWallet(accountType, accountUuid, currency.id())
                .thenApply(Wallet::amount);
    }

    /**
     * Sets an absolute balance and logs the difference; logs nothing when the
     * balance is unchanged. A change another caller makes between the read and
     * the write is kept, not overwritten.
     *
     * @return The new balance.
     * @throws IllegalArgumentException When {@code newBalance} is negative.
     */
    public CompletableFuture<Long> set(String accountType, UUID accountUuid, Currency currency, long newBalance,
                                       LogScope scope, UUID transactionUuid, String referenceType, String referenceId) {
        if (newBalance < 0) throw new IllegalArgumentException("Balance cannot be negative");

        return this.database.getWallet(accountType, accountUuid, currency.id()).thenCompose(wallet -> {
            long difference = newBalance - wallet.amount();
            if (difference == 0) return CompletableFuture.completedFuture(wallet.amount());
            return change(currency, new BalanceChange(accountType, accountUuid, scope, difference),
                    new TransactionReference(transactionUuid, referenceType, referenceId));
        });
    }

    /**
     * Adds to a balance and logs the amount.
     *
     * @return The new balance.
     * @throws IllegalArgumentException When {@code amount} is negative.
     */
    public CompletableFuture<Long> add(String accountType, UUID accountUuid, Currency currency, long amount,
                                       LogScope scope, UUID transactionUuid, String referenceType, String referenceId) {
        if (amount < 0) throw new IllegalArgumentException("Amount cannot be negative");

        return change(currency, new BalanceChange(accountType, accountUuid, scope, amount),
                new TransactionReference(transactionUuid, referenceType, referenceId));
    }

    /**
     * Removes from a balance and logs the negated amount.
     *
     * @return The new balance, or a future failed with {@link IllegalStateException}
     *         when the balance is insufficient.
     * @throws IllegalArgumentException When {@code amount} is negative.
     */
    public CompletableFuture<Long> remove(String accountType, UUID accountUuid, Currency currency, long amount,
                                          LogScope scope, UUID transactionUuid, String referenceType, String referenceId) {
        if (amount < 0) throw new IllegalArgumentException("Amount cannot be negative");

        return change(currency, new BalanceChange(accountType, accountUuid, scope, -amount),
                new TransactionReference(transactionUuid, referenceType, referenceId));
    }

    /**
     * Moves an amount between two accounts: a {@code send} debit and a
     * {@code receive} credit under one transaction UUID, both or neither.
     * Non-transferable currencies fail with {@link IllegalStateException}
     * without touching any balance.
     *
     * @return {@code true} once both sides are written.
     * @throws IllegalArgumentException When {@code amount} is not positive.
     */
    public CompletableFuture<Boolean> transfer(String fromAccountType, UUID fromAccountUuid,
                                               String toAccountType, UUID toAccountUuid,
                                               Currency currency, long amount, UUID transactionUuid,
                                               String referenceType, String referenceId) {
        if (amount <= 0) throw new IllegalArgumentException("Transfer amount must be positive");
        if (!currency.transferable()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Currency " + currency.systemCode() + " is not transferable"));
        }

        return this.database.changeBalances(currency.id(), List.of(
                        new BalanceChange(fromAccountType, fromAccountUuid, LogScope.SEND, -amount),
                        new BalanceChange(toAccountType, toAccountUuid, LogScope.RECEIVE, amount)),
                        new TransactionReference(transactionUuid, referenceType, referenceId))
                .thenApply(balances -> true);
    }

    /** Applies one change. */
    private CompletableFuture<Long> change(Currency currency, BalanceChange change, TransactionReference reference) {
        return this.database.changeBalances(currency.id(), List.of(change), reference).thenApply(List::getFirst);
    }
}
