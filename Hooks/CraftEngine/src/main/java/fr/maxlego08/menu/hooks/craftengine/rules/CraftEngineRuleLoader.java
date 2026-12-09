package fr.maxlego08.menu.hooks.craftengine.rules;

import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.AbstractPluginRuleLoader;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@AutoRuleLoader
@RequiresPlugin("CraftEngine")
public class CraftEngineRuleLoader extends AbstractPluginRuleLoader {
    @Override
    protected @NotNull Rule createRule(@NotNull List<String> items, boolean ignoreCase) {
        return new CraftEngineRule(items, ignoreCase);
    }

    @Override
    @NotNull
    public List<@NotNull String> getAliases() {
        return List.of("craft-engine", "craft_engine", "ce");
    }

    @Override
    public @NotNull String getType() {
        return "craftengine";
    }
}
