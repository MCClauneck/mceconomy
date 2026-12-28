package io.github.mcclauneck.mceconomy.common;

import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.BalanceChange;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.TransactionReference;
import io.github.mcengine.mclibs.common.log.LogDraft;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Says what a change of the economy writes to the log. It remembers the currencies, because the storage knows them by number. */
public final class EconomyLogEntries {

    /** Every join asks for the account of a player, so only a fresh one is news. */
    private static final Duration FRESH = Duration.ofSeconds(10);

    private final Map<Integer, String> currencies = new ConcurrentHashMap<>();

    /**
     * Describes a call of the storage.
     *
     * @param method    The function of the storage.
     * @param arguments What it was called with.
     * @param answer    What it answered; null when it answered nothing or failed.
     * @return What changed, or null when the call only reads.
     */
    public LogDraft describe(String method, Object[] arguments, Object answer) {
        return switch (method) {
            case "getAllCurrencies" -> learn(answer);
            case "createAccount" -> isFresh(answer)
                    ? LogDraft.activity("account.created").account((String) arguments[0], (UUID) arguments[1]) : null;
            case "createCurrency" -> LogDraft.audit("currency.saved").with("currency", arguments[0])
                    .with("name", arguments[1]).with("transferable", arguments[2]);
            case "changeBalances" -> balances((int) arguments[0], (List<?>) arguments[1],
                    (TransactionReference) arguments[2], (List<?>) answer);
            case "insertLog" -> LogDraft.audit("transaction.noted").account((String) arguments[0], (UUID) arguments[1])
                    .with("scope", arguments[2]).with("currency", currency((int) arguments[3])).with("amount", arguments[4])
                    .with("transaction", arguments[5]).with("reference", arguments[6]).with("reference_id", arguments[7]);
            default -> null;
        };
    }

    private LogDraft learn(Object answer) {
        if (answer instanceof List<?> found) {
            found.forEach(one -> this.currencies.put(((Currency) one).id(), ((Currency) one).systemCode()));
        }
        return null;
    }

    private static boolean isFresh(Object answer) {
        return answer instanceof Account account && account.createdAt() != null
                && Duration.between(account.createdAt(), Instant.now()).abs().compareTo(FRESH) < 0;
    }

    private LogDraft balances(int currency, List<?> changes, TransactionReference reference, List<?> balances) {
        LogDraft first = null;
        for (int i = 0; i < changes.size(); i++) {
            BalanceChange change = (BalanceChange) changes.get(i);
            LogDraft entry = LogDraft.audit("balance.changed").account(change.accountType(), change.accountUuid())
                    .with("scope", change.scope()).with("currency", currency(currency)).with("amount", change.amount())
                    .with("balance", balances == null ? null : balances.get(i)).with("transaction", reference.transactionUuid())
                    .with("reference", reference.type()).with("reference_id", reference.id());
            first = first == null ? entry : first.also(entry);
        }
        return first;
    }

    private String currency(int id) {
        return this.currencies.getOrDefault(id, Integer.toString(id));
    }
}
