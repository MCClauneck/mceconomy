package io.github.mcclauneck.mceconomy.common;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.api.models.Account;
import io.github.mcclauneck.mceconomy.api.models.Currency;
import io.github.mcclauneck.mceconomy.api.models.CurrencyDefinition;
import io.github.mcclauneck.mceconomy.api.models.LogScope;
import io.github.mcclauneck.mceconomy.common.balance.BalanceLedger;
import io.github.mcclauneck.mceconomy.common.currency.CurrencyRegistry;
import io.github.mcclauneck.mceconomy.common.currency.DefaultCurrencies;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The API of MCEconomy. Other plugins and the commands, menus, listeners and AI tools of
 * MCEconomy all call this class, and its Javadoc is the only description of each function.
 * <p>
 * MCEconomy registers one instance with Bukkit's services manager while it is enabled:
 * {@code getServer().getServicesManager().load(MCEconomyProvider.class)}.
 * <p>
 * It holds no logic: {@link CurrencyRegistry} keeps the currencies, {@link BalanceLedger} changes
 * balances and {@link IEconomyDatabase} stores them. A {@link CompletableFuture} fails with the
 * cause wrapped in a {@code CompletionException} in {@code whenComplete} and {@code exceptionally}.
 */
public class MCEconomyProvider {

    /**
     * The currencies used when the configuration gives none, keyed by system code, in creation order.
     * Read only.
     */
public static final Map<String, CurrencyDefinition> DEFAULT_CURRENCIES = DefaultCurrencies.DEFINITIONS;

    private final IEconomyDatabase database;
    private final CurrencyRegistry currencies;
    private final BalanceLedger ledger;
    private final AgentAccess agents;

    /**
     * Creates a provider with the currencies of the configuration. MCEconomy creates and registers the
     * provider of a server itself, so other plugins load that one and do not construct their own.
     *
     * @param database the storage, not {@code null}
     * @param managedCurrencies the configured currencies keyed by system code, {@code null} or empty
     *                          for {@link #DEFAULT_CURRENCIES}
     * @param agents the {@code agents} block of the settings, not {@code null}
     * @throws NullPointerException when {@code database} or {@code agents} is {@code null}
     */
public MCEconomyProvider(IEconomyDatabase database, Map<String, CurrencyDefinition> managedCurrencies,
                             AgentAccess agents) {
        this.database = Objects.requireNonNull(database, "database");
        this.currencies = new CurrencyRegistry(database, managedCurrencies);
        this.ledger = new BalanceLedger(database);
        this.agents = Objects.requireNonNull(agents, "agents");
    }

    /**
     * Closes the storage. Only MCEconomy calls this, when it is disabled. Safe on a game thread,
     * though MCEconomy waits for it there while the server stops.
     *
     * @return completes when the storage is closed
     */
public CompletableFuture<Void> shutdown() {
        return this.database.close();
    }

    /**
     * Reads every stored currency into the memory cache, replacing it. MCEconomy does this when it
     * is enabled. Safe on a game thread.
     *
     * @return completes when the cache is filled, or fails when the storage cannot be read
     */
public CompletableFuture<Void> loadCurrencies() {
        return this.currencies.load();
    }

    /**
     * Looks a currency up in the memory cache. Safe on a game thread.
     *
     * @param systemCode the system code such as {@code "coin"}, in any case, not {@code null}
     * @return the currency, or {@code null} when there is none with that code
     * @throws NullPointerException when {@code systemCode} is {@code null}
     */
public Currency getCurrency(String systemCode) {
        return this.currencies.get(systemCode);
    }

    /**
     * Lists every cached currency in no particular order. Safe on a game thread.
     *
     * @return a new list, empty before the currencies are loaded
     */
public List<Currency> getCurrencies() {
        return this.currencies.all();
    }

    /**
     * Lists every cached currency in the order to show them: the configured ones first, in
     * configuration order, then the rest sorted by system code. Safe on a game thread.
     *
     * @return a new list, empty before the currencies are loaded
     */
public List<Currency> getCurrenciesInDisplayOrder() {
        return this.currencies.displayOrder();
    }

    /**
     * Creates each configured currency that is missing and updates the display name or
     * transferability of one whose configuration changed. MCEconomy does this when it is enabled.
     * It compares with the cache, so {@link #loadCurrencies()} must have completed first. Safe on a
     * game thread.
     *
     * @return completes when every configured currency is stored and cached, or fails when the
     *         storage cannot be written
     */
public CompletableFuture<Void> ensureDefaultCurrencies() {
        return this.currencies.ensureManaged();
    }

    /**
     * Adds a currency, or changes the display name and whether it can be transferred. MCEconomy calls it
     * when the settings change; a currency that is not in the settings is gone after a restart.
     *
     * @param definition what the currency is, not {@code null}
     * @return completes when the currency is stored and can be used, or fails when the storage does
     */
    public CompletableFuture<Void> saveCurrency(CurrencyDefinition definition) {
        return this.currencies.save(definition);
    }

    /**
     * Stops the use of a currency at once. The balances stay stored and come back when the currency is
     * saved again.
     *
     * @param systemCode the code of the currency, in any case
     */
    public void removeCurrency(String systemCode) {
        this.currencies.remove(systemCode);
    }

    /**
     * Creates an account, or returns it when it exists. No other function needs this first. Safe on
     * a game thread.
     *
     * @param accountType the kind of owner, for a player {@code AccountTypes.PLAYER} of MCLibs
     * @param accountUuid the UUID of the owner, for a player the player UUID
     * @return the account, or fails when the storage cannot be written
     */
public CompletableFuture<Account> createAccount(String accountType, UUID accountUuid) {
        return this.database.createAccount(accountType, accountUuid);
    }

    /**
     * Reads one balance. A missing account or wallet is created with balance 0. Safe on a game
     * thread; the future completes on another thread.
     *
     * @param accountType the kind of owner, for a player {@code AccountTypes.PLAYER} of MCLibs
     * @param accountUuid the UUID of the owner, for a player the player UUID
     * @param currency a currency from {@link #getCurrency}, {@code null} gives 0
     * @return the balance, or fails when the storage cannot be read
     */
public CompletableFuture<Long> getBalance(String accountType, UUID accountUuid, Currency currency) {
        return this.ledger.balance(accountType, accountUuid, currency);
    }

    /**
     * Sets a balance to an exact value and logs the difference. Nothing is logged when the balance
     * is already that value. A change another caller makes between the read and the write is kept,
     * so the result can differ from {@code newBalance}. Fires no Bukkit event. Safe on a game
     * thread; the future completes on another thread.
     *
     * @param accountType the kind of owner, for a player {@code AccountTypes.PLAYER} of MCLibs
     * @param accountUuid the UUID of the owner, for a player the player UUID
     * @param currency a currency from {@link #getCurrency}, not {@code null}
     * @param newBalance the wanted balance, 0 or more
     * @param scope the scope the log row is written under
     * @param transactionUuid groups the log rows of one operation, or {@code null} for none. It does not stop a repeated call
     * @param referenceType the kind of action behind the change, such as {@code "shop"}
     * @param referenceId the specific action
     * @return the new balance, or fails with {@link IllegalStateException} when another caller took
     *         too much in between, or with another exception when the storage fails
     * @throws IllegalArgumentException when {@code newBalance} is negative
     */
public CompletableFuture<Long> setBalance(String accountType, UUID accountUuid, Currency currency, long newBalance, LogScope scope, UUID transactionUuid, String referenceType, String referenceId) {
        return this.ledger.set(accountType, accountUuid, currency, newBalance, scope, transactionUuid, referenceType, referenceId);
    }

    /**
     * Adds to a balance and writes a log row. A missing wallet is created. Fires no Bukkit event.
     * Safe on a game thread; the future completes on another thread.
     *
     * @param accountType the kind of owner, for a player {@code AccountTypes.PLAYER} of MCLibs
     * @param accountUuid the UUID of the owner, for a player the player UUID
     * @param currency a currency from {@link #getCurrency}, not {@code null}
     * @param amount the amount to add, 0 or more
     * @param scope the scope the log row is written under
     * @param transactionUuid groups the log rows of one operation, or {@code null} for none. It does not stop a repeated call
     * @param referenceType the kind of action behind the change, such as {@code "shop"}
     * @param referenceId the specific action
     * @return the new balance, or fails with {@link ArithmeticException} when the balance would pass
     *         {@link Long#MAX_VALUE}, or with another exception when the storage fails
     * @throws IllegalArgumentException when {@code amount} is negative
     */
public CompletableFuture<Long> addBalance(String accountType, UUID accountUuid, Currency currency, long amount, LogScope scope, UUID transactionUuid, String referenceType, String referenceId) {
        return this.ledger.add(accountType, accountUuid, currency, amount, scope, transactionUuid, referenceType, referenceId);
    }

    /**
     * Takes from a balance and writes a log row with the negated amount. Check and change are one
     * step, so the balance never goes below 0. Fires no Bukkit event. Safe on a game thread; the
     * future completes on another thread.
     *
     * @param accountType the kind of owner, for a player {@code AccountTypes.PLAYER} of MCLibs
     * @param accountUuid the UUID of the owner, for a player the player UUID
     * @param currency a currency from {@link #getCurrency}, not {@code null}
     * @param amount the amount to take, 0 or more
     * @param scope the scope the log row is written under
     * @param transactionUuid groups the log rows of one operation, or {@code null} for none. It does not stop a repeated call
     * @param referenceType the kind of action behind the change, such as {@code "shop"}
     * @param referenceId the specific action
     * @return the new balance, or fails with {@link IllegalStateException} when the balance is too
     *         low, or with another exception when the storage fails. A failure changes nothing, except
     *         on the {@code central} storage, which is not atomic across game servers
     * @throws IllegalArgumentException when {@code amount} is negative
     */
public CompletableFuture<Long> removeBalance(String accountType, UUID accountUuid, Currency currency, long amount, LogScope scope, UUID transactionUuid, String referenceType, String referenceId) {
        return this.ledger.remove(accountType, accountUuid, currency, amount, scope, transactionUuid, referenceType, referenceId);
    }

    /**
     * Moves an amount between two accounts: a {@code send} debit and a {@code receive} credit, both
     * or neither (not guaranteed across game servers on the {@code central} storage). Fires no
     * Bukkit event. Safe on a game thread; the future completes on another thread.
     *
     * @param fromAccountType the kind of the paying account
     * @param fromAccountUuid the UUID of the paying account
     * @param toAccountType the kind of the receiving account
     * @param toAccountUuid the UUID of the receiving account
     * @param currency a currency from {@link #getCurrency}, not {@code null}
     * @param amount the amount to move, more than 0
     * @param transactionUuid groups the log rows of one operation, or {@code null} for none. It does not stop a repeated call
     * @param referenceType the kind of action behind the change, such as {@code "player_transfer"}
     * @param referenceId the specific action
     * @return {@code true}, or fails with {@link IllegalStateException} when the currency is not
     *         transferable or the balance is too low, with {@link ArithmeticException} when the
     *         receiver would pass {@link Long#MAX_VALUE}, or with another exception when the storage fails
     * @throws IllegalArgumentException when {@code amount} is not positive
     */
public CompletableFuture<Boolean> transferBalance(String fromAccountType, UUID fromAccountUuid, String toAccountType, UUID toAccountUuid, Currency currency, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        return this.ledger.transfer(fromAccountType, fromAccountUuid, toAccountType, toAccountUuid, currency, amount, transactionUuid, referenceType, referenceId);
    }

    /**
     * Writes one log row without changing any balance. The balance functions log by themselves, so
     * this is for an action that moved no money here. Safe on a game thread.
     *
     * @param accountType the kind of owner, for a player {@code AccountTypes.PLAYER} of MCLibs
     * @param accountUuid the UUID of the owner, for a player the player UUID
     * @param scope the scope of the row
     * @param currency a currency from {@link #getCurrency}, not {@code null}
     * @param amount the signed amount of the row
     * @param transactionUuid groups the log rows of one operation, or {@code null} for none
     * @param referenceType the kind of action, such as {@code "shop"}
     * @param referenceId the specific action
     * @return completes when the row is written, or fails when the storage cannot be written
     */
public CompletableFuture<Void> insertLog(String accountType, UUID accountUuid, LogScope scope, Currency currency, long amount, UUID transactionUuid, String referenceType, String referenceId) {
        return this.database.insertLog(accountType, accountUuid, scope, currency.id(), amount, transactionUuid, referenceType, referenceId);
    }

    /**
     * Gets the {@code agents} block of the settings as it is written.
     *
     * @return The settings; {@code global} values are not resolved.
     */
    public AgentsSettings getAgentsSettings() {
        return this.agents.settings();
    }

    /**
     * Gets the model the agent work of this plugin runs on: {@code agents.text}, or the one of
     * MCAgents when it is {@code global}.
     *
     * @return The model, blank when it is global and MCAgents has none.
     */
    public String getAgentsModel() {
        return this.agents.model(Modality.TEXT);
    }

    /**
     * Gets the API key the agent work of this plugin spends: {@code agents.token}, or the
     * one of MCAgents when it is {@code global}. Never log or show it.
     *
     * @return The key, blank when it is global and MCAgents has none.
     */
    public String getAgentsToken() {
        return this.agents.token();
    }
}
