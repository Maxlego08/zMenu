package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.rules.ZRuleContext;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * {@code type: rule} of an {@code open-with-item}: the {@code rule} section tells which items open the menu, as in an
 * {@code item_drag} button.
 */
public final class RuleSimilar implements ItemStackSimilar, SectionSerializable {

    public static final String NAME = "rule";

    private final Rule rule;

    public RuleSimilar(@NotNull Rule rule) {
        this.rule = rule;
    }

    @Override
    public @NotNull String getName() {
        return NAME;
    }

    boolean matches(@NotNull ItemStack itemStack) {
        return this.rule.matches(new ZRuleContext(itemStack));
    }

    @Override
    public boolean isSimilar(@NotNull ItemStack itemStackA, @NotNull ItemStack itemStackB) {
        return this.matches(itemStackB);
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section) {
        section.createSection(NAME, this.rule.serialize());
    }
}
