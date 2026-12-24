package io.github.mcclauneck.mceconomy.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCEconomyLifecycle};
 * the API of the plugin is {@code MCEconomyProvider}.
 */
public final class MCEconomyPlugin extends JavaPlugin {

    private MCEconomyLifecycle lifecycle;

    @Override
    public void onEnable() {
        lifecycle = new MCEconomyLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
