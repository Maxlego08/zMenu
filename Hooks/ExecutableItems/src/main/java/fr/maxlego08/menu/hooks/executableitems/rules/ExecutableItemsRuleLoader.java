package fr.maxlego08.menu.hooks.executableitems.rules;

import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.AbstractPluginRuleLoader;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

@AutoRuleLoader
@RequiresPlugin("ExecutableItems")
public class ExecutableItemsRuleLoader extends AbstractPluginRuleLoader {
    @Override
    protected @NotNull Rule createRule(@NotNull List<String> items, boolean ignoreCase) {
        return new ExecutableItemsRule(items, ignoreCase);
    }

    @Override
    public @NonNull List<String> getAliases() {
        return List.of("executable-items", "executable_items", "ei");
    }

    @Override
    public @NotNull String getType() {
        return "executableitems";
    }
}
