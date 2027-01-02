package io.github.mcclauneck.mceconomy.bukkit;

import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.bukkit.agents.BukkitEconomyToolPort;
import io.github.mcclauneck.mceconomy.bukkit.commands.CommandPermissions;
import io.github.mcclauneck.mceconomy.bukkit.commands.CommandRegistrar;
import io.github.mcclauneck.mceconomy.bukkit.config.CurrencyConfig;
import io.github.mcclauneck.mceconomy.bukkit.config.CurrencyEntries;
import io.github.mcclauneck.mceconomy.bukkit.database.EconomyDatabaseFactory;
import io.github.mcclauneck.mceconomy.bukkit.gui.BalanceGui;
import io.github.mcclauneck.mceconomy.bukkit.gui.BalanceGuiListener;
import io.github.mcclauneck.mceconomy.bukkit.listener.PlayerAccountListener;
import io.github.mcclauneck.mceconomy.common.EconomyLogEntries;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.EconomyTools;
import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;

import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * MCEconomy's start and stop on SpigotMC, PaperMC and Folia. It only sequences the
 * enable steps; each step lives in its own class.
 */
final class MCEconomyLifecycle {

    private final JavaPlugin plugin;

    /**
     * Provider serving as the central API and entry point for economy workflows and queries.
     */
    private MCEconomyProvider provider;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCEconomyLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin. */
    void start() {
        Logger logger = plugin.getLogger();

        // Load default config
        PluginSettings.load(plugin, DefaultSettings.YAML);

        AgentAccess agents = AgentsConfig.access(plugin);
        logger.info("AI agent model: " + (agents.settings().globalModel(Modality.TEXT)
            ? "global (MCAgents)" : agents.settings().model(Modality.TEXT)));

        try {
            openStorage(logger, agents);
        } catch (IllegalArgumentException e) {
            // A wrong value in the settings: the message says which one, and a stack trace would hide it.
            logger.severe("Check the settings: " + e.getMessage() + " Shutting down MCEconomy...");
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The economy storage could not be opened. Shutting down MCEconomy...", e);
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }

        new PlayerAccountListener(this.provider, logger).register(plugin);

        PlatformScheduler scheduler = PlatformSchedulers.create(plugin);
        BalanceGui gui = new BalanceGui(scheduler);
        plugin.getServer().getPluginManager().registerEvents(new BalanceGuiListener(gui), plugin);
        MoneyOrders orders = new MoneyOrders(this.provider, scheduler);
        CommandRegistrar.register(plugin, this.provider, () -> CurrencyConfig.parseTextures(plugin.getConfig()), gui, orders, logger);
        PluginVersions.enable(plugin, "mceconomy", CommandPermissions.VERSION);
        AgentCommands.enable(plugin, "mceconomy", "mcclauneck.mceconomy.command");
        PluginLogs.enable(plugin, "mceconomy", "mcclauneck.mceconomy.command");

        registerAgentTools(orders);

        plugin.getServer().getServicesManager().register(MCEconomyProvider.class, this.provider, plugin, ServicePriority.Normal);

        logger.info("MCEconomy Plugin has been successfully enabled!");
    }

    /**
     * Connects to the configured storage, creates its tables and loads the
     * currencies. The provider is set first, so {@link #stop()} closes the
     * connection when a later step fails.
     */
    private void openStorage(Logger logger, AgentAccess agents) {
        IEconomyDatabase database = PluginLogs.of(plugin).observe(IEconomyDatabase.class,
                EconomyDatabaseFactory.create(plugin.getConfig(), plugin.getDataFolder(), logger), new EconomyLogEntries()::describe);
        this.provider = new MCEconomyProvider(database, CurrencyConfig.parseDefinitions(plugin.getConfig()), agents);
        database.initialize().join();

        logger.info("Loading currencies into cache...");
        this.provider.loadCurrencies().join();

        // Creates the configured currencies that are missing
        logger.info("Ensuring configured currencies exist...");
        this.provider.ensureDefaultCurrencies().join();
    }

    /**
     * Hands the AI tools to MCAgents, when it is running.
     */
    private void registerAgentTools(MoneyOrders orders) {
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(EconomyTools.CATEGORY, EconomyTools.CATEGORY_DESCRIPTION));
        AgentServices.register(plugin, EconomyTools.create(new BukkitEconomyToolPort(plugin, this.provider)));
        AgentServices.register(plugin, EconomyTools.orders(orders));
        AgentServices.register(plugin, CurrencyEntries.tools(plugin.getConfig(), this.provider));
    }

    /** Stops the plugin, also after a refused or failed start. */
    void stop() {
        // Nobody may load the provider once its storage closes
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        if (this.provider != null) {
            plugin.getLogger().info("Shutting down database connection...");
            this.provider.shutdown().join();
        }
        plugin.getLogger().info("MCEconomy Plugin has been disabled!");
    }
}
