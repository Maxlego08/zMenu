package fr.maxlego08.menu.api.rule;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * A condition an item must meet, used by item checks such as the {@code rule} requirement.
 */
public interface Rule {

    /**
     * Tells whether an item meets this rule.
     *
     * @param context the item being checked
     * @return true when the item matches
     */
    boolean matches(@NotNull ItemRuleContext context);

    /**
     * Tells whether the rule was configured well enough to be used.
     *
     * @return true when valid (the default)
     */
    default boolean isValid() {
        return true;
    }

    /**
     * Writes this rule back as the map its {@link fr.maxlego08.menu.api.rule.RuleLoader} reads,
     * starting with the loader's {@code type}.
     *
     * @return the rule configuration
     * @throws UnsupportedOperationException if this rule cannot be written back
     */
    default @NotNull Map<String, Object> serialize() {
        throw new UnsupportedOperationException("The rule " + this.getClass().getName() + " cannot be serialized");
    }
}
