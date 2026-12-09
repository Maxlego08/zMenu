package fr.maxlego08.menu.loader.rules;

import fr.maxlego08.menu.api.annotation.AutoRuleLoader;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.rule.RuleConfigHelper;
import fr.maxlego08.menu.api.rule.RuleLoader;
import fr.maxlego08.menu.rules.MaterialPrefixRule;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@AutoRuleLoader
public class MaterialPrefixRuleLoader implements RuleLoader {
    @Override
    public @NotNull String getType() {
        return "material-prefix";
    }

    @Override
    public Rule load(@NotNull Map<String, Object> configuration) {
        List<String> prefixes = RuleConfigHelper.getStringList(configuration, "prefixes");
        if (prefixes.isEmpty()) {
            return null;
        }
        return new MaterialPrefixRule(prefixes);
    }
}
