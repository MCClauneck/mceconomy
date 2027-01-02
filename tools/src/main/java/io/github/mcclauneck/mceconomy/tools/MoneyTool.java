package io.github.mcclauneck.mceconomy.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * One tool that moves money or reads another player's money. A person confirms every call that changes something.
 */
record MoneyTool(String name, String description, String schema, List<String> categories, boolean confirmed,
                 BiFunction<Map<String, Object>, ToolCaller, CompletableFuture<String>> work) implements AgentTool {

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getDescription() {
        return this.description;
    }

    @Override
    public String getParametersJsonSchema() {
        return this.schema;
    }

    @Override
    public List<String> getCategories() {
        return this.categories;
    }

    @Override
    public String getPermission() {
        return EconomyTools.PERMISSION_PREFIX + this.name;
    }

    @Override
    public boolean needsConfirmation() {
        return this.confirmed;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        try {
            return this.work.apply(arguments, caller).exceptionally(error -> "Error: " + ErrorText.of(error));
        } catch (RuntimeException e) {
            return CompletableFuture.completedFuture("Error: " + ErrorText.of(e));
        }
    }
}
