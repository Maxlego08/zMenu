package fr.maxlego08.menu.api.settings;

import org.bukkit.Material;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A group of {@link Setting}s, shown as one page of the settings editor. Its order is the order it is added to its
 * {@link SettingsSchema}.
 */
public final class SettingCategory {

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_-]*");

    private final String id;
    private final String label;
    private final String description;
    private final Material icon;
    private final String permission;

    private SettingCategory(Builder builder) {
        this.id = builder.id;
        this.label = builder.label == null ? Setting.humanize(builder.id) : builder.label;
        this.description = builder.description;
        this.icon = builder.icon;
        this.permission = builder.permission;
    }

    /**
     * Creates a category with an id and a label.
     *
     * @param id    the id, lower case letters, digits, {@code _} and {@code -}
     * @param label the MiniMessage label
     * @return a category with only an id and a label
     */
    @NotNull
    public static SettingCategory of(@NotNull String id, @NotNull String label) {
        return builder(id).label(label).build();
    }

    /**
     * Starts a category.
     *
     * @param id the id, lower case letters, digits, {@code _} and {@code -}
     * @return a builder of category
     */
    @NotNull
    public static Builder builder(@NotNull String id) {
        return new Builder(id);
    }

    /**
     * Returns the id.
     *
     * @return the id, unique in its schema
     */
    @NotNull
    public String id() {
        return this.id;
    }

    /**
     * Returns the label.
     *
     * @return the MiniMessage label; the id made readable when none was given
     */
    @NotNull
    public String label() {
        return this.label;
    }

    /**
     * Returns the description.
     *
     * @return the MiniMessage description, or null
     */
    @Nullable
    public String description() {
        return this.description;
    }

    /**
     * Returns the icon.
     *
     * @return the icon shown next to the category, or null
     */
    @Nullable
    public Material icon() {
        return this.icon;
    }

    /**
     * Returns the permission.
     *
     * @return the permission needed to see and edit the category, in addition to the schema's, or null for none
     */
    @Nullable
    public String permission() {
        return this.permission;
    }

    @Override
    public String toString() {
        return "SettingCategory{" + this.id + "}";
    }

    /**
     * Builds a {@link SettingCategory}.
     */
    public static final class Builder {

        private final String id;
        private String label;
        private String description;
        private Material icon;
        private String permission;

        private Builder(String id) {
            if (!ID.matcher(Objects.requireNonNull(id, "id")).matches()) {
                throw new IllegalArgumentException("Invalid category id '" + id + "', expected " + ID.pattern());
            }
            this.id = id;
        }

        /**
         * Sets the label.
         *
         * @param label the MiniMessage label; the id made readable by default
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder label(@NotNull String label) {
            this.label = Objects.requireNonNull(label, "label");
            return this;
        }

        /**
         * Sets the description.
         *
         * @param description the MiniMessage description, or null for none
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder description(@Nullable String description) {
            this.description = description;
            return this;
        }

        /**
         * Sets the icon shown next to the category.
         *
         * @param icon the icon, or null for none
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder icon(@Nullable Material icon) {
            this.icon = icon;
            return this;
        }

        /**
         * Sets the permission needed to see and edit the category, in addition to the schema's.
         *
         * @param permission the permission, or null for none
         * @return this builder
         */
        @Contract("_ -> this")
        @NotNull
        public Builder permission(@Nullable String permission) {
            this.permission = permission;
            return this;
        }

        /**
         * Builds the category.
         *
         * @return the category
         */
        @NotNull
        public SettingCategory build() {
            return new SettingCategory(this);
        }
    }
}
