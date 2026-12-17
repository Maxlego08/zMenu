package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.attribute.AttributeEntry;
import fr.maxlego08.menu.api.item.attribute.AttributeMergeStrategy;
import fr.maxlego08.menu.api.item.attribute.AttributeWrapper;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableAttributeWrapper;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code attribute_modifiers} data component. The configured modifiers are merged with the ones already on the item
 * according to the merge strategy ({@link AttributeMergeStrategy#ADD} when none is set).
 */
@SuppressWarnings("unused")
public class AttributeModifiersComponent extends ItemComponent {
    private final MenuPlugin plugin;
    private final @Nullable List<ResolvableAttributeWrapper> resolvableAttributes;
    private final @Nullable ResolvableEnum<AttributeMergeStrategy> mergeStrategy;

    /**
     * Creates the component.
     *
     * @param plugin               the plugin, used to build the modifier keys
     * @param resolvableAttributes the modifiers to add, or {@code null} for none
     * @param mergeStrategy        how the modifiers are merged with the existing ones, or {@code null} for {@link AttributeMergeStrategy#ADD}
     */
    public AttributeModifiersComponent(MenuPlugin plugin, @Nullable List<ResolvableAttributeWrapper> resolvableAttributes, @Nullable ResolvableEnum<AttributeMergeStrategy> mergeStrategy) {
        this.plugin = plugin;
        this.resolvableAttributes = resolvableAttributes;
        this.mergeStrategy = mergeStrategy;
    }

    /**
     * Returns the configured modifiers.
     *
     * @return the modifiers, or {@code null} if none are set
     */
    @Nullable
    public List<ResolvableAttributeWrapper> getAttributes() {
        return this.resolvableAttributes;
    }

    /**
     * Returns the merge strategy.
     *
     * @return the strategy, or {@code null} for {@link AttributeMergeStrategy#ADD}
     */
    public @Nullable ResolvableEnum<AttributeMergeStrategy> getMergeStrategy() {
        return this.mergeStrategy;
    }

    /**
     * Resolves the configured modifiers for a build; modifiers that resolve to {@code null} are skipped.
     *
     * @param context the build context
     * @return the resolved entries, empty if none are set
     */
    protected @NotNull List<AttributeEntry> resolveEntries(@NotNull BuildContext context) {
        List<AttributeEntry> entries = new ArrayList<>();
        if (this.resolvableAttributes == null) return entries;
        for (Resolvable<AttributeWrapper> resolvable : this.resolvableAttributes) {
            AttributeWrapper wrapper = resolvable.resolve(context);
            if (wrapper != null) {
                entries.add(new AttributeEntry(wrapper.attribute(), wrapper.toAttributeModifier(this.plugin)));
            }
        }
        return entries;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        List<AttributeEntry> newEntries = this.resolveEntries(context);
        if (newEntries.isEmpty()) return;

        List<AttributeEntry> existingEntries = new ArrayList<>();
        ItemAttributeModifiers existing = itemStack.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (existing != null) {
            for (ItemAttributeModifiers.Entry entry : existing.modifiers()) {
                existingEntries.add(new AttributeEntry(entry.attribute(), entry.modifier()));
            }
        }

        AttributeMergeStrategy attributeMergeStrategy = Resolvable.resolve(context, this.mergeStrategy);
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.itemAttributes();
        for (AttributeEntry entry : (attributeMergeStrategy == null ? AttributeMergeStrategy.ADD : attributeMergeStrategy).merge(existingEntries, newEntries)) {
            builder.addModifier(entry.attribute(), entry.modifier());
        }

        itemStack.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, builder.build());
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.mergeStrategy != null) {
            Object mergeStrategy = this.mergeStrategy.serialize();
            if (mergeStrategy != null && !"".equals(mergeStrategy)) map.put("attribute-merge-strategy", mergeStrategy);
        }
        if (this.resolvableAttributes != null) map.put("modifiers", Resolvable.serializeList(this.resolvableAttributes));
        return map;
    }

}
