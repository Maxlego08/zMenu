package fr.maxlego08.menu.api.item.component;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableSound;
import fr.maxlego08.menu.api.resolvable.lang.*;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableComponent;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;
import java.util.function.Function;

/**
 * Reads one entry of the {@code components} section of an item into an {@link ItemComponent}, and turns an existing item back into
 * that component. Registered in the {@link ItemComponentService} under its component name.
 */
@SuppressWarnings("unused")
public abstract class ItemComponentLoader implements Keyed {
    /**
     * Who provides a component, which decides its namespace.
     */
    public enum ComponentOwnerType {
        /**
         * Component provided by Minecraft itself.
         */
        MINECRAFT,
        /**
         * Component provided and managed by a plugin.
         */
        PLUGIN
    }

    private final String componentName;
    private final ComponentOwnerType ownerType;
    @Nullable
    private final Plugin plugin;

    /**
     * Constructor for Minecraft components.
     *
     * @param componentName The name of the component, without namespace
     */
    public ItemComponentLoader(@NotNull String componentName) {
        this(componentName, ComponentOwnerType.MINECRAFT, null);
    }

    /**
     * Constructor for plugin-owned components.
     * @param componentName The name of the component
     * @param plugin The plugin that owns this component
     */
    public ItemComponentLoader(@NotNull String componentName, @NotNull Plugin plugin) {
        this(componentName, ComponentOwnerType.PLUGIN, plugin);
    }

    /**
     * General constructor for ItemComponentLoader.
     * @param componentName The name of the component
     * @param ownerType The owner type of the component
     * @param plugin The plugin that owns this component, can be null if ownerType is MINECRAFT
     * @throws IllegalArgumentException if ownerType is PLUGIN and plugin is null
     */
    public ItemComponentLoader(@NotNull String componentName, @NotNull ComponentOwnerType ownerType, @Nullable Plugin plugin) throws IllegalArgumentException {
        if (ownerType == ComponentOwnerType.PLUGIN && plugin == null) {
            throw new IllegalArgumentException("Plugin cannot be null for PLUGIN owned components.");
        }
        this.componentName = componentName;
        this.ownerType = ownerType;
        this.plugin = plugin;
    }

    /**
     * Reads the component from an item configuration.
     *
     * @param context          the item being loaded
     * @param file             the file being loaded
     * @param configuration    the whole file
     * @param path             the path of the component in the file
     * @param componentSection the section of the component, or {@code null} when the component is set with a plain value
     * @return the component, or {@code null} when the configuration is invalid
     */
    @Nullable
    public abstract ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection);

    /**
     * Builds this component from the data an item already has, to turn an item into a menu item.
     * It is only called when the item changes this component compared to the default item of its material.
     *
     * @param itemStack The item to read.
     * @return The component, or null when this loader cannot express the item's value.
     */
    @Nullable
    public ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        return null;
    }

    /**
     * Reads the data component named like this loader ({@code cat/collar} → {@code minecraft:cat/collar}).
     *
     * @param itemStack The item to read.
     * @return The value, or null when the item has none or the component carries no value.
     */
    protected @Nullable Object getNamedData(@NotNull ItemStack itemStack) {
        NamespacedKey key = NamespacedKey.minecraft(this.componentName.replace('-', '_'));
        DataComponentType type = RegistryAccess.registryAccess().getRegistry(RegistryKey.DATA_COMPONENT_TYPE).get(key);
        return type instanceof DataComponentType.Valued<?> valued ? itemStack.getData(valued) : null;
    }

    /**
     * Writes a component as legacy text, when that text reads back as the same component.
     *
     * @param component The component to write.
     * @return The text with {@code §} codes, or null when they cannot express the component (fonts, events, translations…).
     */
    protected static @Nullable String toLegacyText(@NotNull Component component) {
        LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();
        String text = serializer.serialize(component);
        if (isPlaceholderLike(text)) return null;
        return serializer.deserialize(text).compact().equals(component.compact()) ? text : null;
    }

    /**
     * A text with two {@code %} is read back as a placeholder expression, so it would not stay the same text.
     *
     * @param text The text to check.
     * @return {@code true} if the text would be read as a placeholder expression
     */
    protected static boolean isPlaceholderLike(@NotNull String text) {
        return Resolvable.isExpression(text);
    }

    /**
     * Wraps a text component so it can be written as MiniMessage.
     *
     * @param component   The component to wrap.
     * @param metaUpdater Converts between components and MiniMessage text.
     * @return The component, kept as is, or null when its MiniMessage text would not read back as the same component.
     */
    protected static @Nullable ResolvableComponent toResolvableComponent(@NotNull Component component, @NotNull MetaUpdater metaUpdater) {
        String miniMessage = metaUpdater.getMiniMessage(component);
        if (miniMessage == null || isPlaceholderLike(miniMessage)) return null;
        if (!metaUpdater.getComponent(miniMessage).compact().equals(component.compact())) return null;
        return ResolvableComponent.ofValue(component, metaUpdater);
    }

    /**
     * Removes the trailing dot of a configuration path.
     *
     * @param path the path
     * @return the path without its trailing dot
     */
    protected String normalizePath(@NotNull String path) {
        if (path.endsWith(".")) {
            return path.substring(0, path.length() - 1);
        }
        return path;
    }

    /**
     * Get all possible names for this component, including namespaced versions.
     * E.g., for Minecraft components, both "name" and "minecraft:name" are returned.
     * For plugin components, "pluginname:name" is returned.
     * @return An unmodifiable list of component names
     */
    @NotNull
    public List<String> getComponentNames() {
        List<String> names = new ArrayList<>();
        if (this.ownerType == ComponentOwnerType.MINECRAFT) {
            names.add(this.componentName);
            names.add("minecraft:" + this.componentName);
        } else if (this.ownerType == ComponentOwnerType.PLUGIN && this.plugin != null) {
            names.add(this.plugin.getName().toLowerCase(Locale.ROOT) + ":" + this.componentName);
        }
        return Collections.unmodifiableList(names);
    }

    /**
     * Returns the name of the component, without namespace.
     *
     * @return the name
     */
    @NotNull
    public String getComponentName() {
        return this.componentName;
    }

    /**
     * The key of this component in {@link fr.maxlego08.menu.api.registry.Registries#ITEM_COMPONENT}:
     * {@code minecraft:<name>} for a Minecraft component, {@code <plugin>:<name>} for a plugin's.
     *
     * @return the key
     */
    @Override
    public @NotNull Key key() {
        String namespace = this.ownerType == ComponentOwnerType.PLUGIN && this.plugin != null ? this.plugin.getName() : "minecraft";
        return ZMenuKeys.parse(namespace + ":" + this.componentName);
    }

    /**
     * The other names of this component: a Minecraft component is also known without its namespace.
     *
     * @return the other names, as keys
     */
    public @NotNull List<Key> aliases() {
        return this.ownerType == ComponentOwnerType.MINECRAFT ? List.of(ZMenuKeys.parse(this.componentName)) : List.of();
    }

    /**
     * Returns who provides the component.
     *
     * @return the owner type
     */
    @NotNull
    public ComponentOwnerType getOwnerType() {
        return this.ownerType;
    }

    /**
     * Returns the plugin that owns the component.
     *
     * @return the plugin, or {@code null} for a Minecraft component
     */
    @Nullable
    public Plugin getPlugin() {
        return this.plugin;
    }

    //**************\\
    // Utils methods ||
    //**************//

    /**
     * Reads a value written as a number or as a string (a placeholder expression).
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param numberMapper  converts a number
     * @param stringMapper  converts a string
     * @param <T>           the value type
     * @return the value, or {@code null} when it is missing or neither a number nor a string
     */
    @Nullable
    protected <T> T resolveValue(ConfigurationSection configuration, String path, Function<Number, T> numberMapper, Function<String, T> stringMapper) {
        Object value = configuration.get(path);

        if (value instanceof Number number) {
            return numberMapper.apply(number);
        }

        if (value instanceof String string) {
            return stringMapper.apply(string);
        }

        return null;
    }

    /**
     * Reads a value written as a number or as a string (a placeholder expression), with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param numberMapper  converts a number
     * @param stringMapper  converts a string
     * @param defaultValue  the value returned when none is read
     * @param <T>           the value type
     * @return the value, or the default
     */
    @NotNull
    protected <T> T resolveValue(ConfigurationSection configuration, String path, Function<Number, T> numberMapper, Function<String, T> stringMapper, T defaultValue) {
        T value = this.resolveValue(configuration, path, numberMapper, stringMapper);
        return value != null ? value : defaultValue;
    }

    /**
     * Reads an integer, fixed or as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableInt asResolvableInt(ConfigurationSection configuration, String path) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableInt.of(number.intValue()),
                ResolvableInt::of
        );
    }

    /**
     * Reads an integer, fixed or as a placeholder expression, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the value used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableInt asResolvableInt(ConfigurationSection configuration, String path, int defaultValue) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableInt.of(number.intValue()),
                ResolvableInt::of,
                ResolvableInt.of(defaultValue)
        );
    }

    /**
     * Reads a float, fixed or as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableFloat asResolvableFloat(ConfigurationSection configuration, String path) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableFloat.of(number.floatValue()),
                ResolvableFloat::of
        );
    }

    /**
     * Reads a float, fixed or as a placeholder expression, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the value used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableFloat asResolvableFloat(ConfigurationSection configuration, String path, float defaultValue) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableFloat.of(number.floatValue()),
                ResolvableFloat::of,
                ResolvableFloat.of(defaultValue)
        );
    }

    /**
     * Reads a double, fixed or as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableDouble asResolvableDouble(ConfigurationSection configuration, String path) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableDouble.of(number.doubleValue()),
                ResolvableDouble::of
        );
    }

    /**
     * Reads a double, fixed or as a placeholder expression, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the value used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableDouble asResolvableDouble(ConfigurationSection configuration, String path, double defaultValue) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableDouble.of(number.doubleValue()),
                ResolvableDouble::of,
                ResolvableDouble.of(defaultValue)
        );
    }

    /**
     * Reads a long, fixed or as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableLong asResolvableLong(ConfigurationSection configuration, String path) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableLong.of(number.longValue()),
                ResolvableLong::of
        );
    }

    /**
     * Reads a long, fixed or as a placeholder expression, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the value used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableLong asResolvableLong(ConfigurationSection configuration, String path, long defaultValue) {
        return this.resolveValue(
                configuration,
                path,
                number -> ResolvableLong.of(number.longValue()),
                ResolvableLong::of,
                ResolvableLong.of(defaultValue)
        );
    }

    /**
     * Reads a boolean, fixed or as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableBoolean asResolvableBoolean(ConfigurationSection configuration, String path) {
        Object value = configuration.get(path);

        if (value instanceof Boolean bool) {
            return ResolvableBoolean.of(bool);
        }

        if (value instanceof String expression) {
            return ResolvableBoolean.of(expression);
        }

        return null;
    }

    /**
     * Reads a boolean, fixed or as a placeholder expression, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the value used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableBoolean asResolvableBoolean(ConfigurationSection configuration, String path, boolean defaultValue) {
        ResolvableBoolean value = this.asResolvableBoolean(configuration, path);
        return value != null ? value : ResolvableBoolean.of(defaultValue);
    }

    /**
     * Reads a sound key; a string that is not a registered sound is kept as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableSound asResolvableSound(ConfigurationSection configuration, String path) {
        Object value = configuration.get(path);

        if (value instanceof String expression) {
            Optional<Sound> sound = this.getSound(expression);
            return sound.map(ResolvableSound::of).orElseGet(() -> ResolvableSound.of(expression));
        }

        return null;
    }

    /**
     * Reads a sound key, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the sound used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableSound asResolvableSound(ConfigurationSection configuration, String path, Sound defaultValue) {
        ResolvableSound value = this.asResolvableSound(configuration, path);
        return value != null ? value : ResolvableSound.of(defaultValue);
    }

    /**
     * Reads a namespaced key; a string that is not a valid key is kept as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected ResolvableNamespacedKey asResolvableKey(ConfigurationSection configuration, String path) {
        Object value = configuration.get(path);

        if (value instanceof String expression) {
            Optional<NamespacedKey> key = Optional.ofNullable(NamespacedKey.fromString(expression));
            return key.map(ResolvableNamespacedKey::of).orElseGet(() -> ResolvableNamespacedKey.of(expression));
        }

        return null;
    }

    /**
     * Reads a namespaced key, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param defaultValue  the key used when missing
     * @return the value
     */
    @NotNull
    protected ResolvableNamespacedKey asResolvableKey(ConfigurationSection configuration, String path, NamespacedKey defaultValue) {
        ResolvableNamespacedKey value = this.asResolvableKey(configuration, path);
        return value != null ? value : ResolvableNamespacedKey.of(defaultValue);
    }


    /**
     * Reads an enum constant, by name or as a placeholder expression.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param enumClass     the enum type
     * @param <E>           the enum type
     * @return the value, or {@code null} when missing
     */
    @Nullable
    protected <E extends Enum<E>> ResolvableEnum<E> asResolvableEnum(ConfigurationSection configuration, String path, Class<E> enumClass
    ) {
        Object value = configuration.get(path);

        if (value instanceof String string) {
            return ResolvableEnum.auto(enumClass, string);
        }

        return null;
    }

    /**
     * Reads an enum constant, with a default.
     *
     * @param configuration the section to read
     * @param path          the path of the value
     * @param enumClass     the enum type
     * @param defaultValue  the constant used when missing
     * @param <E>           the enum type
     * @return the value
     */
    @NotNull
    protected <E extends Enum<E>> ResolvableEnum<E> asResolvableEnum(ConfigurationSection configuration, String path, Class<E> enumClass, E defaultValue) {
        ResolvableEnum<E> value = this.asResolvableEnum(configuration, path, enumClass);

        return value != null
                ? value
                : ResolvableEnum.of(enumClass, defaultValue);
    }

    /**
     * Finds a sound in the sound registry.
     *
     * @param soundName the sound key, such as {@code minecraft:entity.player.levelup}
     * @return the sound, or empty when the name is blank, invalid or unknown
     */
    protected Optional<Sound> getSound(@Nullable String soundName) {
        if (soundName == null || soundName.isBlank()) {
            return Optional.empty();
        }

        try {
            NamespacedKey key = NamespacedKey.fromString(soundName);

            if (key != null) {
                return Optional.of(Registry.SOUNDS.getOrThrow(key));
            }
        } catch (Exception ignored) {
        }

        return Optional.empty();
    }
}
