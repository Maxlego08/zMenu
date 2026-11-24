package fr.maxlego08.menu.hooks.itemsadder.rules;

import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.AbstractPluginRuleLoader;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

@RequiresPlugin("ItemsAdder")
@AutoRuleLoader
public class ItemsAdderRuleLoader extends AbstractPluginRuleLoader {

    @Override
    public @NonNull String getType() {
        return "itemsadder";
    }

    @Override
    protected @NonNull Rule createRule(@NotNull List<String> items, boolean ignoreCase) {
        return new ItemsAdderRule(items, ignoreCase);
    }
}