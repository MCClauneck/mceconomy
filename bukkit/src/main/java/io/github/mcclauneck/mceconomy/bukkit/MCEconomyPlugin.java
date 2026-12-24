package io.github.mcclauneck.mceconomy.bukkit;

import io.github.mcclauneck.mceconomy.api.database.IEconomyDatabase;
import io.github.mcclauneck.mceconomy.bukkit.agents.BukkitEconomyToolPort;
import io.github.mcclauneck.mceconomy.bukkit.commands.CommandRegistrar;
import io.github.mcclauneck.mceconomy.bukkit.config.CurrencyConfig;
import io.github.mcclauneck.mceconomy.bukkit.database.EconomyDatabaseFactory;
import io.github.mcclauneck.mceconomy.bukkit.gui.BalanceGui;
import io.github.mcclauneck.mceconomy.bukkit.gui.BalanceGuiListener;
import io.github.mcclauneck.mceconomy.bukkit.listener.PlayerAccountListener;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.EconomyTools;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;

import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * MCEconomy's entry point on SpigotMC, PaperMC and Folia. It only sequences the
 * enable steps; each step lives in its own class.
 */
public final class MCEconomyPlugin extends JavaPlugin {

    /**
     * Provider serving as the central API and entry point for economy workflows and queries.
     */
    private MCEconomyProvider provider;

    /**
     * The {@code agents} block of {@code config.yml}, all {@code global} until enabled.
     */
    private AgentsSettings agentsSettings = new AgentsSettings(null, null);

    @Override
    public void onEnable() {
        Logger logger = getLogger();

        // Load default config
        saveDefaultConfig();

        if (!getConfig().getBoolean("enable", true)) {
            logger.warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCEconomy...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.agentsSettings = AgentsConfig.read(getConfig());
        logger.info("AI agent model: " + (this.agentsSettings.globalModel(Modality.TEXT)
            ? "global (MCAgents)" : this.agentsSettings.model(Modality.TEXT)));

        try {
            openStorage(logger);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The economy storage could not be opened. Shutting down MCEconomy...", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        new PlayerAccountListener(this.provider, logger).register(this);

        BalanceGui gui = new BalanceGui(PlatformSchedulers.create(this));
        getServer().getPluginManager().registerEvents(new BalanceGuiListener(gui), this);
        CommandRegistrar.register(this, this.provider, CurrencyConfig.parseTextures(getConfig()), gui, logger);

        registerAgentTools();

        getServer().getServicesManager().register(MCEconomyProvider.class, this.provider, this, ServicePriority.Normal);

        logger.info("MCEconomy Plugin has been successfully enabled!");
    }

    /**
     * Connects to the configured storage, creates its tables and loads the
     * currencies. The provider is set first, so {@link #onDisable()} closes the
     * connection when a later step fails.
     */
    private void openStorage(Logger logger) {
        IEconomyDatabase database = EconomyDatabaseFactory.create(getConfig(), getDataFolder(), logger);
        this.provider = new MCEconomyProvider(database, CurrencyConfig.parseDefinitions(getConfig()));
        database.initialize().join();

        logger.info("Loading currencies into cache...");
        this.provider.loadCurrencies().join();

        // Creates the configured currencies that are missing
        logger.info("Ensuring configured currencies exist...");
        this.provider.ensureDefaultCurrencies().join();
    }

    /**
     * Hands the read-only balance tools to MCAgents, when it is running.
     */
    private void registerAgentTools() {
        AgentServices.find(this).ifPresent(service ->
                service.registerCategory(EconomyTools.CATEGORY, EconomyTools.CATEGORY_DESCRIPTION));
        AgentServices.register(this, EconomyTools.create(new BukkitEconomyToolPort(this, this.provider)));
    }

    @Override
    public void onDisable() {
        // Nobody may load the provider once its storage closes
        getServer().getServicesManager().unregisterAll(this);
        if (this.provider != null) {
            getLogger().info("Shutting down database connection...");
            this.provider.shutdown().join();
        }
        getLogger().info("MCEconomy Plugin has been disabled!");
    }

    /**
     * Gets the MCEconomyProvider instance which serves as the central API for economy features.
     * @return The active MCEconomyProvider, or {@code null} before the plugin is enabled.
     */
    public MCEconomyProvider getProvider() {
        return this.provider;
    }

    /**
     * Gets the {@code agents} block as configured.
     * @return The settings; {@code global} values are not resolved here.
     */
    public AgentsSettings getAgentsSettings() {
        return this.agentsSettings;
    }

    /**
     * Gets the AI model this plugin's agent work runs on: {@code agents.text},
     * or MCAgents' own model when it is {@code global}.
     * @return The model id, blank when it is global and MCAgents has none.
     */
    public String getAgentsModel() {
        return this.agentsSettings.resolveModel(Modality.TEXT, AgentServices.find(this));
    }

    /**
     * Gets the OpenRouter API key this plugin's agent work runs on:
     * {@code agents.token}, or MCAgents' own key when it is {@code global}.
     * Never log or display the result.
     * @return The key, blank when it is global and MCAgents has none.
     */
    public String getAgentsToken() {
        return this.agentsSettings.resolveToken(AgentServices.find(this));
    }
}
