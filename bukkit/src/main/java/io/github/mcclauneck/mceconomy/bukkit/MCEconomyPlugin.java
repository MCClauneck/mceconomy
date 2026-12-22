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
import io.github.mcclauneck.mceconomy.common.http.MCEconomyHttpClient;
import io.github.mcclauneck.mceconomy.tools.EconomyTools;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;

import org.bukkit.plugin.java.JavaPlugin;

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

        IEconomyDatabase database = EconomyDatabaseFactory.create(getConfig(), getDataFolder(), logger);

        // Ensure database tables are fully created before proceeding
        database.initialize().join();

        this.provider = new MCEconomyProvider(database, CurrencyConfig.parseDefinitions(getConfig()));

        // Pre-load all currencies into cache
        logger.info("Loading currencies into cache...");
        this.provider.loadCurrencies().join();

        // Generate the configured currencies on first run (creates any that are missing)
        logger.info("Ensuring configured currencies exist...");
        this.provider.ensureDefaultCurrencies().join();

        new PlayerAccountListener(this.provider, logger).register(this);

        BalanceGui gui = new BalanceGui(PlatformSchedulers.create(this));
        getServer().getPluginManager().registerEvents(new BalanceGuiListener(gui), this);
        CommandRegistrar.register(this, this.provider, CurrencyConfig.parseTextures(getConfig()), gui, logger);

        registerAgentTools();

        logger.info("MCEconomy Plugin has been successfully enabled!");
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
        // Safely shutdown the database provider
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

    /**
     * Gets the shared {@link java.net.http.HttpClient} used by the plugin for
     * remote API calls.
     *
     * @return The shared HTTP client.
     */
    public java.net.http.HttpClient getHttpClient() {
        return MCEconomyHttpClient.shared();
    }
}
