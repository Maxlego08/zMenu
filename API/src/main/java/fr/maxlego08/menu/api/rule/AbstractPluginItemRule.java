package fr.maxlego08.menu.api.rule;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * A rule matching the items of another plugin (custom items) by their ID, exactly or with {@code *} wildcards.
 */
public abstract class AbstractPluginItemRule implements Rule {

    private final List<String> itemIds;
    private final List<String> wildcards;
    private final List<Pattern> patterns;
    private final boolean ignoreCase;

    /**
     * Creates the rule.
     *
     * @param itemIds    the item IDs, where {@code *} matches any run of characters
     * @param ignoreCase whether the IDs are compared without case
     */
    protected AbstractPluginItemRule(@NotNull List<String> itemIds, boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
        this.itemIds = itemIds.stream()
                .filter(id -> !id.contains("*"))
                .map(id -> ignoreCase ? id.toLowerCase(Locale.ROOT) : id)
                .toList();
        this.wildcards = itemIds.stream()
                .filter(id -> id.contains("*"))
                .map(id -> ignoreCase ? id.toLowerCase(Locale.ROOT) : id)
                .toList();
        this.patterns = this.wildcards.stream()
                .map(AbstractPluginItemRule::wildcardToPattern)
                .toList();
    }

    /**
     * Resolves the plugin-specific string ID for the given ItemStack.
     *
     * @param itemStack the item to resolve
     * @return the plugin ID, or {@code null} if the item is not recognized by the plugin
     */
    @Nullable
    protected abstract String resolveId(@NotNull ItemStack itemStack);

    /**
     * Returns the type of the rule loader that builds this rule, written as the {@code type} of the serialized rule.
     * Not abstract, so rules from other plugins keep compiling; those simply cannot be serialized until they override it.
     *
     * @return the rule type
     * @throws UnsupportedOperationException If this rule does not say its type.
     */
    @NotNull
    protected String getType() {
        throw new UnsupportedOperationException("The rule " + this.getClass().getName() + " cannot be serialized: it does not override getType()");
    }

    @Override
    public boolean matches(@NotNull ItemRuleContext context) {
        ItemStack itemStack = context.getItemStack();
        if (itemStack == null) return false;

        String resolvedId = this.resolveId(itemStack);
        if (resolvedId == null) return false;

        String id = this.ignoreCase ? resolvedId.toLowerCase(Locale.ROOT) : resolvedId;

        if (this.itemIds.contains(id)) return true;

        for (Pattern pattern : this.patterns) {
            if (pattern.matcher(id).matches()) return true;
        }

        return false;
    }

    @Override
    public boolean isValid() {
        return !this.itemIds.isEmpty() || !this.patterns.isEmpty();
    }

    @Override
    public @NotNull Map<String, Object> serialize() {
        List<String> items = new ArrayList<>(this.itemIds);
        items.addAll(this.wildcards);

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", this.getType());
        map.put("items", items);
        if (!this.ignoreCase) map.put("ignore-case", false);
        return map;
    }

    /**
     * Compiles a wildcard where {@code *} matches any run of characters and every other character is literal.
     */
    private static Pattern wildcardToPattern(String normalized) {
        StringBuilder regex = new StringBuilder("^");
        int start = 0;
        int star;
        while ((star = normalized.indexOf('*', start)) >= 0) {
            if (star > start) regex.append(Pattern.quote(normalized.substring(start, star)));
            regex.append(".*");
            start = star + 1;
        }
        if (start < normalized.length()) regex.append(Pattern.quote(normalized.substring(start)));
        return Pattern.compile(regex.append('$').toString());
    }
}