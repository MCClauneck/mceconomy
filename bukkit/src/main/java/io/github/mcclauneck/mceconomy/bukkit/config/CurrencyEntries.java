package io.github.mcclauneck.mceconomy.bukkit.config;

import io.github.mcclauneck.mceconomy.api.models.CurrencyDefinition;
import io.github.mcclauneck.mceconomy.common.MCEconomyProvider;
import io.github.mcclauneck.mceconomy.tools.EconomyTools;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.bukkit.settings.EntryTools;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

/** Lets the AI create, edit and delete the currencies of the settings. A change counts at once. */
public final class CurrencyEntries {

    private static final List<EntryTools.Field> FIELDS = List.of(
            new EntryTools.Field("display_name", "string", "The name players read."),
            new EntryTools.Field("transferable", "boolean", "Whether players can pay each other with it. True when left out."),
            new EntryTools.Field("texture", "string", "The base64 head texture in the balance menu. Leave it out unless the person gave one."));

    private CurrencyEntries() {
    }

    /**
     * Creates the tools.
     *
     * @param config   The settings of the plugin.
     * @param provider The economy the currencies belong to.
     * @return One tool for each action.
     */
    public static List<AgentTool> tools(ConfigurationSection config, MCEconomyProvider provider) {
        return EntryTools.of("MCEconomy", new EntryTools.Block("currencies", "currency", FIELDS, EconomyTools.CATEGORY,
                code -> apply(config, provider, code)), "economy", "mcclauneck.mceconomy.tool");
    }

    private static void apply(ConfigurationSection config, MCEconomyProvider provider, String code) {
        CurrencyDefinition definition = CurrencyConfig.parseDefinitions(config).get(code);
        if (definition == null) {
            provider.removeCurrency(code);
        } else {
            provider.saveCurrency(definition).join();
        }
    }
}
