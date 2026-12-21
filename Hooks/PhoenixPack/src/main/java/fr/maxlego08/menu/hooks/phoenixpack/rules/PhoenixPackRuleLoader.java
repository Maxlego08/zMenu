package fr.maxlego08.menu.hooks.phoenixpack.rules;

import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.rule.AbstractPluginRuleLoader;
import fr.maxlego08.menu.api.rule.Rule;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@AutoRuleLoader
@RequiresPlugin("PhoenixPack")
public class PhoenixPackRuleLoader extends AbstractPluginRuleLoader {

    @Override
    protected @NotNull Rule createRule(@NotNull List<String> items, boolean ignoreCase) {
        return new PhoenixPackRule(items, ignoreCase);
    }

    @Override
    public @NotNull String getType() {
        return "phoenixpack";
    }
}
