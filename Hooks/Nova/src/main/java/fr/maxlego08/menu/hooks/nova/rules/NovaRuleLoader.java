package fr.maxlego08.menu.hooks.nova.rules;

import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.AbstractPluginRuleLoader;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@AutoRuleLoader
@RequiresPlugin("Nova")
public class NovaRuleLoader extends AbstractPluginRuleLoader {
    @Override
    protected @NotNull Rule createRule(@NotNull List<String> items, boolean ignoreCase) {
        return new NovaRule(items, ignoreCase);
    }

    @Override
    public @NotNull String getType() {
        return "nova";
    }
}
