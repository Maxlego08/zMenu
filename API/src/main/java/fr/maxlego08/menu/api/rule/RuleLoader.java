package fr.maxlego08.menu.api.rule;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.rule.Rule;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Reads one type of {@link Rule} from the configuration, chosen by its {@code type} key.
 */
public interface RuleLoader extends Keyed {

    /**
     * Returns the type name, as written in the configuration.
     *
     * @return the type
     */
    @NotNull String getType();

    /**
     * Returns other names the type may be written with.
     *
     * @return the aliases, empty by default
     */
    @NotNull
    default List<@NotNull String> getAliases() {
        return Collections.emptyList();
    }

    /**
     * The key of this rule type in {@link fr.maxlego08.menu.api.registry.Registries#RULE}, read from
     * {@link #getType()} like a {@code type} written in a file.
     *
     * @return the key
     */
    @Override
    default @NotNull Key key() {
        return ZMenuKeys.parse(this.getType());
    }

    /**
     * {@link #getAliases()} read like the key.
     *
     * @return the other names, as keys
     */
    default @NotNull List<Key> aliases() {
        return this.getAliases().stream().map(ZMenuKeys::parse).toList();
    }

    /**
     * Reads a rule.
     *
     * @param configuration the rule's configuration
     * @return the rule, or null when the configuration is not valid
     */
    @Nullable
    Rule load(@NotNull Map<String, Object> configuration);
}
