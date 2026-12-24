package fr.maxlego08.menu.api.item.click;

import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The item that opens a menu when a player clicks with it: the {@code open-with-item} section of a menu file. It is an
 * item of its own, or a custom item of the {@code items/} folder.
 *
 * <pre>{@code
 * ClickItem ticket = ClickItem.builder(menuItem)
 *         .filter(ClickFilter.of(List.of(ClickType.RIGHT), ClickTarget.ANY, ClickHand.MAIN))
 *         .page(2)
 *         .data("from", "ticket")
 *         .build();
 * ContainerMenu menu = menuService.newContainerMenu(chest, plugin, "shop").openItem(ticket).build();
 * }</pre>
 *
 * @see ClickItemService
 * @since 1.2.0.0
 */
public final class ClickItem {

    private static final ItemStackSimilar SAME_ITEM = new ItemStackSimilar() {
        @Override
        public @NotNull String getName() {
            return "full";
        }

        @Override
        public boolean isSimilar(@NotNull ItemStack itemStackA, @NotNull ItemStack itemStackB) {
            return itemStackA.isSimilar(itemStackB);
        }
    };

    private final @Nullable MenuItem item;
    private final @Nullable String itemId;
    private final ClickFilter filter;
    private final ItemStackSimilar comparison;
    private final int priority;
    private final boolean convert;
    private final boolean usable;
    private final boolean liveText;
    private final int page;
    private final Map<String, TextTemplate> data;

    private ClickItem(Builder builder) {
        this.item = builder.item;
        this.itemId = builder.itemId;
        this.filter = builder.filter;
        this.comparison = builder.comparison;
        this.priority = builder.priority;
        this.convert = builder.convert;
        this.usable = builder.usable;
        this.liveText = builder.liveText;
        this.page = builder.page;
        this.data = Collections.unmodifiableMap(new LinkedHashMap<>(builder.data));
    }

    /**
     * Starts an item with its own look.
     *
     * @param item the item
     * @return a builder with the defaults of a menu file
     */
    public static @NotNull Builder builder(@NotNull MenuItem item) {
        return new Builder(Objects.requireNonNull(item, "item"), null);
    }

    /**
     * Starts an item that is a custom item. It keeps the look and the mechanics of the custom item, so {@link #comparison()},
     * {@link #convert()} and {@link #liveText()} are not used.
     *
     * @param itemId the id of the custom item, looked up when it is needed
     * @return a builder with the defaults of a menu file
     * @see fr.maxlego08.menu.api.item.custom.CustomItemService
     */
    public static @NotNull Builder builder(@NotNull String itemId) {
        return new Builder(null, Objects.requireNonNull(itemId, "itemId"));
    }

    /**
     * Returns the look of the item.
     *
     * @return the item, or null for a custom item
     */
    @Contract(pure = true)
    public @Nullable MenuItem item() {
        return this.item;
    }

    /**
     * Returns the id of the custom item.
     *
     * @return the id, or null for an item with its own look
     */
    @Contract(pure = true)
    public @Nullable String itemId() {
        return this.itemId;
    }

    /**
     * Returns the clicks that open the menu.
     *
     * @return the filter
     */
    @Contract(pure = true)
    public @NotNull ClickFilter filter() {
        return this.filter;
    }

    /**
     * Returns how a held item without the tag of zMenu is compared to {@link #item()}.
     *
     * @return the comparison, by default the exact same item
     */
    @Contract(pure = true)
    public @NotNull ItemStackSimilar comparison() {
        return this.comparison;
    }

    /**
     * Returns which menu opens when the same item opens several ones: the highest priority, then the first by name.
     *
     * @return the priority, 0 by default
     */
    @Contract(pure = true)
    public int priority() {
        return this.priority;
    }

    /**
     * Tells whether an item recognised by its look gets the tag of zMenu on its first click. It then opens the menu
     * whatever its text becomes. Only done with the comparison {@code full}, for an item with a name, a lore or a model.
     *
     * @return true by default
     */
    @Contract(pure = true)
    public boolean convert() {
        return this.convert;
    }

    /**
     * Tells whether the item can still be placed, eaten, thrown or used in a craft.
     *
     * @return false by default
     */
    @Contract(pure = true)
    public boolean usable() {
        return this.usable;
    }

    /**
     * Tells whether the placeholders of the name and the lore stay up to date once the item is given. When they do not,
     * the item keeps the text it was given with.
     *
     * @return true by default
     */
    @Contract(pure = true)
    public boolean liveText() {
        return this.liveText;
    }

    /**
     * Returns the page the menu opens on.
     *
     * @return the page, from 1
     */
    @Contract(pure = true)
    public int page() {
        return this.page;
    }

    /**
     * Returns the values given to the menu, read there as {@code %open_<key>%}. Their placeholders are resolved for the
     * player who clicks.
     *
     * @return the values by key, unmodifiable
     */
    @Contract(pure = true)
    public @NotNull Map<String, TextTemplate> data() {
        return this.data;
    }

    /**
     * Writes this item to a section: {@code item} or {@code item-id}, {@code clicks}, and the other options when they are
     * not the default.
     *
     * @param section the {@code open-with-item} section
     */
    public void serialize(@NotNull ConfigurationSection section) {
        if (this.item != null) this.item.serialize(section.createSection("item"));
        if (this.itemId != null) section.set("item-id", this.itemId);
        this.filter.serialize(section);
        if (!"full".equals(this.comparison.getName())) section.set("type", this.comparison.getName());
        if (this.comparison instanceof SectionSerializable options) options.serialize(section);
        if (this.priority != 0) section.set("priority", this.priority);
        if (!this.convert) section.set("convert", false);
        if (this.usable) section.set("usable", true);
        if (!this.liveText) section.set("live-text", false);
        if (this.page != 1) section.set("page", this.page);
        this.data.forEach((key, value) -> section.set("data." + key, TextService.source(value)));
    }

    /**
     * Builds a {@link ClickItem}.
     */
    public static final class Builder {

        private final @Nullable MenuItem item;
        private final @Nullable String itemId;
        private final Map<String, TextTemplate> data = new LinkedHashMap<>();
        private ClickFilter filter = ClickFilter.DEFAULT;
        private ItemStackSimilar comparison = SAME_ITEM;
        private int priority;
        private boolean convert = true;
        private boolean usable;
        private boolean liveText = true;
        private int page = 1;

        private Builder(@Nullable MenuItem item, @Nullable String itemId) {
            this.item = item;
            this.itemId = itemId;
        }

        /**
         * Sets the clicks that open the menu.
         *
         * @param filter the clicks, {@link ClickFilter#DEFAULT} by default
         * @return this builder
         */
        public @NotNull Builder filter(@NotNull ClickFilter filter) {
            this.filter = Objects.requireNonNull(filter, "filter");
            return this;
        }

        /**
         * Sets how an item without the tag of zMenu is recognised.
         *
         * @param comparison the comparison
         * @return this builder
         * @see ClickItem#comparison()
         */
        public @NotNull Builder comparison(@NotNull ItemStackSimilar comparison) {
            this.comparison = Objects.requireNonNull(comparison, "comparison");
            return this;
        }

        /**
         * Sets the priority over the other menus the same item opens.
         *
         * @param priority the priority, the highest wins
         * @return this builder
         */
        public @NotNull Builder priority(int priority) {
            this.priority = priority;
            return this;
        }

        /**
         * Sets whether an item recognised by its look gets the tag of zMenu.
         *
         * @param convert false to leave it as it is
         * @return this builder
         * @see ClickItem#convert()
         */
        public @NotNull Builder convert(boolean convert) {
            this.convert = convert;
            return this;
        }

        /**
         * Sets whether the item can be used as any other one.
         *
         * @param usable true to let players place, eat, throw or craft it
         * @return this builder
         */
        public @NotNull Builder usable(boolean usable) {
            this.usable = usable;
            return this;
        }

        /**
         * Sets whether the placeholders of the name and the lore stay up to date.
         *
         * @param liveText false to read them once, when the item is given
         * @return this builder
         */
        public @NotNull Builder liveText(boolean liveText) {
            this.liveText = liveText;
            return this;
        }

        /**
         * Sets the page the menu opens on.
         *
         * @param page the page, from 1
         * @return this builder
         */
        public @NotNull Builder page(int page) {
            this.page = Math.max(1, page);
            return this;
        }

        /**
         * Adds a value given to the menu.
         *
         * @param key   its key, read as {@code %open_<key>%}
         * @param value its value, may hold placeholders
         * @return this builder
         */
        public @NotNull Builder data(@NotNull String key, @NotNull String value) {
            return this.data(Map.of(key, TextService.text(value)));
        }

        /**
         * Adds values given to the menu.
         *
         * @param data the values, by key
         * @return this builder
         */
        public @NotNull Builder data(@NotNull Map<String, TextTemplate> data) {
            this.data.putAll(data);
            return this;
        }

        /**
         * Builds the item.
         *
         * @return the item
         */
        public @NotNull ClickItem build() {
            return new ClickItem(this);
        }
    }
}
