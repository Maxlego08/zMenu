package fr.maxlego08.menu.api.item.attribute;

import org.bukkit.attribute.AttributeModifier;
import org.jetbrains.annotations.NotNull;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Strategy for merging attribute modifiers when applying custom attributes to items.
 * Defines how to handle conflicts between existing item attributes and new custom attributes.
 */
public enum AttributeMergeStrategy {

    /**
     * Replace all existing attribute modifiers with the new ones.
     * Any attributes not specified in the custom attributes will be removed.
     */
    REPLACE,

    /**
     * Add new attribute modifiers while keeping all existing ones.
     * This may result in duplicate modifiers for the same attribute.
     */
    ADD,

    /**
     * For each attribute, keep the modifier with the highest value.
     * If multiple modifiers exist for the same attribute, only the one with max value is kept.
     */
    KEEP_HIGHEST,

    /**
     * For each attribute, keep the modifier with the lowest value.
     * If multiple modifiers exist for the same attribute, only the one with min value is kept.
     */
    KEEP_LOWEST,

    /**
     * For each attribute, sum all modifiers with the same operation.
     * Combines the amounts of modifiers that share the same attribute and operation.
     */
    SUM;

    /**
     * Merges two attribute entry lists according to this strategy.
     *
     * @param existing   list of existing attribute entries
     * @param newEntries list of new attribute entries to apply
     * @return the merged list of attribute entries
     */
    @NotNull
    public List<AttributeEntry> merge(@NotNull List<AttributeEntry> existing, @NotNull List<AttributeEntry> newEntries) {
        List<AttributeEntry> result = new ArrayList<>();

        switch (this) {
            case REPLACE -> result.addAll(newEntries);
            case ADD -> {
                result.addAll(existing);
                result.addAll(newEntries);
            }
            case KEEP_HIGHEST -> {
                for (List<AttributeEntry> entries : group(existing, newEntries).values()) {
                    if (!entries.isEmpty()) {
                        result.add(entries.stream().max(Comparator.comparingDouble(e -> e.modifier().getAmount())).orElse(entries.getFirst()));
                    }
                }
            }
            case KEEP_LOWEST -> {
                for (List<AttributeEntry> entries : group(existing, newEntries).values()) {
                    if (!entries.isEmpty()) {
                        result.add(entries.stream().min(Comparator.comparingDouble(e -> e.modifier().getAmount())).orElse(entries.getFirst()));
                    }
                }
            }
            case SUM -> {
                for (Map.Entry<ModifierKey, List<AttributeEntry>> group : group(existing, newEntries).entrySet()) {
                    List<AttributeEntry> entries = group.getValue();
                    if (entries.isEmpty()) continue;

                    double totalAmount = entries.stream().mapToDouble(e -> e.modifier().getAmount()).sum();
                    AttributeModifier first = entries.getFirst().modifier();
                    AttributeModifier summed = new AttributeModifier(first.getKey(), totalAmount, first.getOperation(), first.getSlotGroup());
                    result.add(new AttributeEntry(group.getKey().attribute(), summed));
                }
            }
        }

        return result;
    }

    private static Map<ModifierKey, List<AttributeEntry>> group(@NotNull List<AttributeEntry> existing, @NotNull List<AttributeEntry> newEntries) {
        List<AttributeEntry> allEntries = new ArrayList<>();
        allEntries.addAll(existing);
        allEntries.addAll(newEntries);
        return allEntries.stream().collect(Collectors.groupingBy(entry -> new ModifierKey(entry.attribute(), entry.modifier().getOperation(), entry.modifier().getSlotGroup())));
    }

    /**
     * Annotation to specify the default value for AttributeMergeStrategy fields.
     */
    @Target({ElementType.PARAMETER, ElementType.FIELD, ElementType.RECORD_COMPONENT})
    @Retention(RetentionPolicy.RUNTIME)
    public @interface DefaultStrategy {

        /**
         * The default AttributeMergeStrategy value.
         * @return the default strategy
         **/
        AttributeMergeStrategy value();
    }

}