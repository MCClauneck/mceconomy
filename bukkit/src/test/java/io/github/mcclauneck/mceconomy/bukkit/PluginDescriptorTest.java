package io.github.mcclauneck.mceconomy.bukkit;

import io.github.mcclauneck.mceconomy.bukkit.commands.CommandPermissions;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the {@code plugin.yml} of the universal jar against the code it ships with.
 */
class PluginDescriptorTest {

    private final YamlConfiguration descriptor = YamlConfiguration.loadConfiguration(new InputStreamReader(
            getClass().getResourceAsStream("/plugin.yml"), StandardCharsets.UTF_8));

    @Test
    void mainClassIsAConcretePlugin() throws ClassNotFoundException {
        // Not initialized: MCLibs, which it uses, is not on this class path.
        Class<?> main = Class.forName(this.descriptor.getString("main"), false, getClass().getClassLoader());

        assertTrue(JavaPlugin.class.isAssignableFrom(main));
        assertFalse(Modifier.isAbstract(main.getModifiers()));
        assertTrue(this.descriptor.getBoolean("folia-supported"));
    }

    @Test
    void onlyMCLibsIsRequired() {
        assertEquals(List.of("MCLibs"), this.descriptor.getStringList("depend"));
        assertEquals(List.of("MCAgents", "MCMultiverse", "MCRealm"), this.descriptor.getStringList("softdepend"));
    }

    @Test
    void everyPermissionNodeIsDeclaredUnderItsWildcard() {
        assertEquals(CommandPermissions.BALANCE, this.descriptor.getString("commands.balance.permission"));
        assertEquals(CommandPermissions.PAY, this.descriptor.getString("commands.pay.permission"));
        assertNode(CommandPermissions.BALANCE, "mcclauneck.mceconomy.*");
        assertNode(CommandPermissions.PAY, "mcclauneck.mceconomy.*");
        // Any one of the nodes is enough for the command itself.
        assertEquals(CommandPermissions.GIVE + ";" + CommandPermissions.TAKE + ";" + CommandPermissions.SET + ";"
                        + CommandPermissions.VERSION + ";mcclauneck.mceconomy.command.ask;mcclauneck.mceconomy.command.chat;mcclauneck.mceconomy.command.log",
                this.descriptor.getString("commands.mceconomy.permission"));
        assertNode("mcclauneck.mceconomy.command.ask", "mcclauneck.mceconomy.*");
        assertNode("mcclauneck.mceconomy.command.chat", "mcclauneck.mceconomy.*");
        assertNode("mcclauneck.mceconomy.tool.economy_list_currencies", "mcclauneck.mceconomy.tool.*");
        assertNode("mcclauneck.mceconomy.tool.economy_get_my_balances", "mcclauneck.mceconomy.tool.*");
        assertNode("mcclauneck.mceconomy.tool.economy_pay", "mcclauneck.mceconomy.tool.*");
        assertNode("mcclauneck.mceconomy.tool.*", "mcclauneck.mceconomy.*");
        var permissions = this.descriptor.getConfigurationSection("permissions");
        for (String node : List.of(CommandPermissions.GIVE, CommandPermissions.TAKE, CommandPermissions.SET,
                CommandPermissions.BALANCE_OTHERS, "mcclauneck.mceconomy.tool.economy_give_money",
                "mcclauneck.mceconomy.tool.economy_take_money", "mcclauneck.mceconomy.tool.economy_set_money",
                "mcclauneck.mceconomy.tool.economy_get_player_balances")) {
            assertEquals("op", permissions.getString(node + ".default"), node);
        }
    }

    private void assertNode(String node, String parent) {
        var permissions = this.descriptor.getConfigurationSection("permissions");
        assertTrue(permissions.getBoolean(node + ".default"), node + " must default to true");
        assertTrue(permissions.getBoolean(parent + ".children." + node), parent + " must list " + node);
    }
}
