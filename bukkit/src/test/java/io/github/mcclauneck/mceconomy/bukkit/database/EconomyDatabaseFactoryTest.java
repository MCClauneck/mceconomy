package io.github.mcclauneck.mceconomy.bukkit.database;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks that a mistake in {@code config.yml} never opens another economy. */
class EconomyDatabaseFactoryTest {

    @TempDir
    File folder;

    private final YamlConfiguration config = new YamlConfiguration();

    @Test
    void anUnknownTypeIsRefused() {
        this.config.set("database.type", "mariadb");
        assertThrows(IllegalArgumentException.class, this::create);
        assertEquals(0, this.folder.list().length);
    }

    @Test
    void aCentralServerOverPlainHttpIsRefused() {
        this.config.set("database.type", "central");
        this.config.set("central_server.url", "http://central.example.com");
        this.config.set("central_server.token", "key");
        this.config.set("central_server.timeout_seconds", 5);
        assertThrows(IllegalArgumentException.class, this::create);
    }

    private void create() {
        EconomyDatabaseFactory.create(this.config, this.folder, Logger.getAnonymousLogger());
    }
}
