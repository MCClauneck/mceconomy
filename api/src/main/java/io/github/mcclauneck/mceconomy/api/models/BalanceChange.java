package io.github.mcclauneck.mceconomy.api.models;

import java.util.UUID;

/**
 * One wallet's part of a balance operation.
 *
 * @param accountType The type of the account.
 * @param accountUuid The unique identifier for the account.
 * @param scope       The scope the change is logged under.
 * @param amount      The signed amount: positive for a credit, negative for a debit.
 */
public record BalanceChange(String accountType, UUID accountUuid, LogScope scope, long amount) {

    /** @return The lowest balance the change may be applied to, so the wallet never goes below 0. */
    public long minimumBalance() {
        return Math.max(0, -this.amount);
    }

    /** @return The highest balance the change may be applied to, so the wallet never overflows. */
    public long maximumBalance() {
        return Long.MAX_VALUE - Math.max(0, this.amount);
    }

    /** @return The failure to report when the wallet's balance is outside those limits. */
    public RuntimeException refusal() {
        return this.amount < 0
                ? new IllegalStateException("Insufficient funds")
                : new ArithmeticException("The balance would exceed the largest amount a wallet can hold");
    }
}
