package fr.maxlego08.menu.hooks.phoenixpack.rules;

import com.phoenixplugins.phoenixpack.api.PhoenixPackAPI;
import fr.maxlego08.menu.api.rule.AbstractPluginItemRule;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PhoenixPackRule extends AbstractPluginItemRule {

    public PhoenixPackRule(@NotNull List<String> itemIds, boolean ignoreCase) {
        super(itemIds, ignoreCase);
    }

    @Override
    protected @Nullable String resolveId(@NotNull ItemStack itemStack) {
        return PhoenixPackAPI.find().flatMap(pack -> pack.items().idOf(itemStack)).orElse(null);
    }

    @Override
    protected @NotNull String getType() {
        return "phoenixpack";
    }
}
