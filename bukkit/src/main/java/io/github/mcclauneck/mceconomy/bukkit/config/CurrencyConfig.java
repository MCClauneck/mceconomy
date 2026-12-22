package io.github.mcclauneck.mceconomy.bukkit.config;

import io.github.mcclauneck.mceconomy.api.models.CurrencyDefinition;

import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Parses the {@code currencies} section of {@code config.yml}.
 * <p>
 * It is a section keyed by system code:
 * <pre>{@code
 * currencies:
 *   coin:
 *     display_name: Coin
 *     transferable: true
 *     texture: <base64>
 * }</pre>
 */
public final class CurrencyConfig {

    private CurrencyConfig() {
    }

    /**
     * Reads the configured currency definitions.
     *
     * @param config the root configuration (the section named {@code currencies} is read)
     * @return the configured currencies keyed by system code, in configuration order
     */
    public static Map<String, CurrencyDefinition> parseDefinitions(ConfigurationSection config) {
        Map<String, CurrencyDefinition> currencies = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("currencies");
        if (section == null) {
            return currencies;
        }
        for (String key : section.getKeys(false)) {
            String code = key.trim().toLowerCase(Locale.ROOT);
            if (code.isEmpty()) {
                continue;
            }
            ConfigurationSection currency = section.getConfigurationSection(key);
            String displayName = currency != null ? currency.getString("display_name", code) : code;
            boolean transferable = currency == null || currency.getBoolean("transferable", true);
            currencies.put(code, new CurrencyDefinition(code, displayName, transferable));
        }
        return currencies;
    }

    /**
     * Reads the base64 head texture configured for each currency, used by the
     * {@code /balance} GUI. Currencies without a texture are simply absent.
     *
     * @param config the root configuration (the section named {@code currencies} is read)
     * @return base64 textures keyed by lower-case currency system code
     */
    public static Map<String, String> parseTextures(ConfigurationSection config) {
        Map<String, String> textures = new HashMap<>();
        ConfigurationSection section = config.getConfigurationSection("currencies");
        if (section == null) {
            return textures;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection currency = section.getConfigurationSection(key);
            String texture = currency != null ? currency.getString("texture") : null;
            if (texture != null && !texture.isBlank()) {
                textures.put(key.trim().toLowerCase(Locale.ROOT), texture);
            }
        }
        return textures;
    }
}
