package io.github.mcclauneck.mceconomy.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        # Currencies that the plugin guarantees to exist, keyed by their unique,
        # lower-case system code:
        #   - display_name: the human-readable name shown to players.
        #   - transferable: true when the currency may move between accounts (for
        #     example with /pay); false locks it to the account that earned it.
        #     Defaults to true when omitted.
        #   - texture: the base64 head texture rendering the currency in the
        #     /balance GUI; a plain player head is shown when omitted.
        # Add, remove, or rename entries freely to define your own custom currencies.
        # Any listed currency that is missing is created when the plugin enables, and
        # a changed display name or transferable flag is applied on the next enable.
        currencies:
          coin:
            display_name: Coin
            transferable: true
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzQzOGUwYzhkYzU0N2Y0N2E1YWI3MTI0MGNhZDhhNzlmMTVkYjc1NDM3NzNkNzE3NTg4MmVmZDMzZmMyMTY0ZCJ9fX0=
          copper:
            display_name: Copper
            transferable: true
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTgyYTAyY2IwNjBlNzQyYmExMzVhZjNjNjJkMWU0NTY5ZTUzNjUyMTYwNDk5NWY0ZTk2ZjdmYzNjMThmYjZlOCJ9fX0=
          silver:
            display_name: Silver
            transferable: true
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTdlZmY3Zjc5YjFkNzQxMzJhNWYzY2U4NjE3MmUwMzdiNGY2MjM3NDliMDc2M2RlYjZmNjdhZjIzN2M3N2Q0MyJ9fX0=
          gold:
            display_name: Gold
            transferable: true
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvY2U4MDI4NjFjOWM2Yzg5NGQxOGExZmUyZTIzOGQ2OTA4NTQ2OGNjODc1N2UxMzU3NTY0YmJhOTdlMDY3ZmVkMCJ9fX0=
          point:
            display_name: Point
            transferable: false
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjM4YzUzZTY2ZjI4Y2YyYzdmYjE1MjNjOWU1ZGUxYWUwY2Y0ZDdhMWZhZjU1M2U3NTI0OTRhOGQ2ZDJlMzIifX19
          credit:
            display_name: Credit
            transferable: false
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjI2ODExNTI0NDdhM2RiZDc1ODQxYTk2ZTNmN2FjNTJhODhjMDcxNWM4NzdjZWE0YmVjZDliNWQwMzgwZGM4NiJ9fX0=
          token:
            display_name: Token
            transferable: false
            texture: eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWQ5Y2M1OGFkMjVhMWFiMTZkMzZiYjVkNmQ0OTNjOGY1ODk4YzJiZjMwMmI2NGUzMjU5MjFjNDFjMzU4NjcifX19

        # Economy data storage backend.
        # type: sqlite (default, zero configuration local file), mysql, postgresql,
        # mongodb, or central (the MCEconomy central REST server configured below).
        database:
          type: "sqlite"
          sqlite:
            # File name inside the plugin data folder
            file: "economy.db"
          mysql:
            host: "localhost"
            port: 3306
            database: "economy"
            username: "root"
            password: "password"
            # The connection is encrypted when the server can. true also checks the
            # certificate and refuses a server without a valid one: use it when the
            # database runs on another machine.
            ssl: false
          postgresql:
            host: "localhost"
            port: 5432
            database: "economy"
            username: "postgres"
            password: "password"
            # The connection is encrypted when the server can. true also checks the
            # certificate and refuses a server without a valid one: use it when the
            # database runs on another machine.
            ssl: false
          # MongoDB must run as a replica set (one member is enough), because balance
          # changes use transactions.
          mongodb:
            uri: "mongodb://localhost:27017"
            database: "economy"

        # Central server owning all economy data, used when database.type is
        # "central". Every game server on the network points at the same deployment.
        # Balance changes are atomic there, also when several game servers change the
        # same wallet.
        central_server:
          # Base URL of the central server (no trailing slash). It must be https, except
          # for a server on this machine.
          url: "https://server.com"
          # An API key the central server issued (mcc_...), recommended: one for each
          # game server, with the scope "economy". It signs each request and is never
          # sent. The master key (MCCENTRAL_SERVER_API_KEY) works too, but opens
          # everything.
          token: ""
          # HTTP request timeout in seconds
          timeout_seconds: 10
        """;

    private DefaultSettings() {
    }
}
