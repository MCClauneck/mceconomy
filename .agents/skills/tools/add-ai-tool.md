---
name: Add an AI Tool
description: Steps for adding a read-only MCAgents tool to the tools module and the EconomyTools list
---

# Add an AI Tool

The tools are pure Java and never compile against MCAgents; see
[Repository Rules](../../rules/repository.md).

## Steps

1. **Extend the port if the data is new.** Add a method to
   `tools/.../tools/EconomyToolPort.java` and implement it in
   `bukkit/.../bukkit/bridge/mcagents/BukkitEconomyToolPort.java` over the
   provider's asynchronous reads, never touching a player entity.
2. **Write the tool.** Create `tools/.../tools/{Name}Tool.java` implementing
   `PluginTool`, shaped like `GetMyBalancesTool` and `ListCurrenciesTool`: a
   snake_case name starting with `economy_`, a description, a JSON schema string,
   `getCategories()` returning `List.of(EconomyTools.CATEGORY)`, and an `execute`
   that starts with `PlayerGuard.require(...)` and returns its error when
   `allowed()` is false. Only report the caller's own data and change nothing.
3. **Leave the permission node to the default.** `PluginTool.getPermission()`
   already returns `mcclauneck.mceconomy.tool.{name}`.
4. **Register it.** Add the tool to `EconomyTools.create`; `MCAgentsToolRegistrar`
   registers whatever that list returns.
5. **Declare the node in all four `plugin.yml` files** under
   `platforms/{spigotmc,papermc,foliamc,engine}/src/main/resources/`: a
   `mcclauneck.mceconomy.tool.{name}` entry with a description and
   `default: true`, and a child line under `mcclauneck.mceconomy.tool.*`.
6. **Test it.** Add a case to `tools/src/test/.../tools/MCEconomyToolsTest.java`
   with its `StubPort`; `schemasAreValidJson` already checks the name and schema
   of every tool in `EconomyTools.create`.
7. **Document it.** Update the tool count, the tools table and the permissions
   table in `wiki/agent-tools.md`.
8. **Verify.** Run `./gradlew build`.
