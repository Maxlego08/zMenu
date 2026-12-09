package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.lang.*;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * A persistent data container entry, a key with a typed value, written to an item's container at build time. In
 * configuration, a string value may end with {@code @type} ({@code int}, {@code long}, {@code byte_array}...) to choose
 * its type; see {@link #fromValue}.
 */
public abstract class ResolvablePersistentDataEntry {

    /**
     * The entry key.
     */
    protected final ResolvableNamespacedKey key;

    /**
     * Creates an entry.
     *
     * @param key the entry key
     */
    protected ResolvablePersistentDataEntry(@NotNull ResolvableNamespacedKey key) {
        this.key = key;
    }

    /**
     * Resolves the key and the value and sets them in the container; does nothing when either does not resolve.
     *
     * @param container the container to write to
     * @param context   the build context
     */
    public abstract void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context);

    /**
     * Returns the key in its configuration form.
     *
     * @return the key as {@link #fromKeyValue} reads it
     */
    public @NotNull Object serializeKey() {
        return Objects.requireNonNull(this.key.serialize());
    }

    /**
     * Writes the value as {@link #fromValue} reads it back: a plain YAML value when YAML holds the
     * type, otherwise the value followed by its {@code @type} suffix.
     *
     * @return the value in its configuration form
     * @throws UnsupportedOperationException If this entry cannot be serialized.
     */
    public @NotNull Object serializeValue() {
        throw new UnsupportedOperationException("The data entry " + this.getClass().getName() + " cannot be serialized");
    }

    /**
     * Writes a value followed by its {@code @type} suffix.
     *
     * @param value the value
     * @param type  the type suffix, such as {@code long}
     * @return the string {@code value@type}
     */
    protected static @NotNull Object typed(@NotNull ParsableResolvable<?> value, @NotNull String type) {
        return value.serialize() + "@" + type;
    }

    /**
     * The value as it is when fixed, since YAML reads it back with the same type; an expression needs its type.
     *
     * @param value the value
     * @param type  the type suffix used for an expression
     * @return the plain value, or {@code expression@type}
     */
    protected static @NotNull Object plainOrTyped(@NotNull ParsableResolvable<?> value, @NotNull String type) {
        return value.isDynamic() ? typed(value, type) : Objects.requireNonNull(value.serialize());
    }


    /**
     * A {@link PersistentDataType#STRING} entry.
     */
    public static final class StringEntry extends ResolvablePersistentDataEntry {
        private final ResolvableString value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public StringEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableString value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            String text = String.valueOf(this.value.serialize());
            return text.contains("@") ? text + "@string" : text;
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            String resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.STRING, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#INTEGER} entry.
     */
    public static final class IntEntry extends ResolvablePersistentDataEntry {
        private final ResolvableInt value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public IntEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableInt value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return plainOrTyped(this.value, "int");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Integer resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.INTEGER, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#LONG} entry.
     */
    public static final class LongEntry extends ResolvablePersistentDataEntry {
        private final ResolvableLong value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public LongEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableLong value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "long");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Long resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.LONG, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#DOUBLE} entry.
     */
    public static final class DoubleEntry extends ResolvablePersistentDataEntry {
        private final ResolvableDouble value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public DoubleEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableDouble value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return plainOrTyped(this.value, "double");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Double resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.DOUBLE, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#FLOAT} entry.
     */
    public static final class FloatEntry extends ResolvablePersistentDataEntry {
        private final ResolvableFloat value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public FloatEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableFloat value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "float");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Float resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.FLOAT, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#BYTE} entry.
     */
    public static final class ByteEntry extends ResolvablePersistentDataEntry {
        private final ResolvableByte value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public ByteEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableByte value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "byte");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Byte resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.BYTE, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#BOOLEAN} entry.
     */
    public static final class BooleanEntry extends ResolvablePersistentDataEntry {
        private final ResolvableBoolean value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public BooleanEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableBoolean value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return plainOrTyped(this.value, "boolean");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Boolean resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.BOOLEAN, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#SHORT} entry.
     */
    public static final class ShortEntry extends ResolvablePersistentDataEntry {
        private final ResolvableShort value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public ShortEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableShort value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "short");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            Short resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.SHORT, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#BYTE_ARRAY} entry.
     */
    public static final class ByteArrayEntry extends ResolvablePersistentDataEntry {
        private final ResolvableByteArray value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public ByteArrayEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableByteArray value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "byte_array");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            byte[] resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.BYTE_ARRAY, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#INTEGER_ARRAY} entry.
     */
    public static final class IntArrayEntry extends ResolvablePersistentDataEntry {
        private final ResolvableIntArray value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public IntArrayEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableIntArray value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "int_array");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            int[] resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.INTEGER_ARRAY, resolvedValue);
            }
        }
    }

    /**
     * A {@link PersistentDataType#LONG_ARRAY} entry.
     */
    public static final class LongArrayEntry extends ResolvablePersistentDataEntry {
        private final ResolvableLongArray value;

        /**
         * Creates the entry.
         *
         * @param key   the entry key
         * @param value the value
         */
        public LongArrayEntry(@NotNull ResolvableNamespacedKey key, @NotNull ResolvableLongArray value) {
            super(key);
            this.value = value;
        }

        @Override
        public @NotNull Object serializeValue() {
            return typed(this.value, "long_array");
        }

        @Override
        public void applyTo(@NotNull PersistentDataContainer container, @NotNull BuildContext context) {
            NamespacedKey resolvedKey = this.key.resolve(context);
            long[] resolvedValue = this.value.resolve(context);
            if (resolvedKey != null && resolvedValue != null) {
                container.set(resolvedKey, PersistentDataType.LONG_ARRAY, resolvedValue);
            }
        }
    }


    private static final Set<String> KNOWN_TYPES = Set.of(
            "string", "int", "integer", "long", "double", "float", "byte", "short", "boolean", "bool",
            "byte_array", "int_array", "long_array"
    );

    private static final List<PersistentDataType<?, ?>> READABLE_TYPES = List.of(
            PersistentDataType.STRING, PersistentDataType.INTEGER, PersistentDataType.LONG, PersistentDataType.DOUBLE,
            PersistentDataType.FLOAT, PersistentDataType.SHORT, PersistentDataType.BYTE, PersistentDataType.BYTE_ARRAY,
            PersistentDataType.INTEGER_ARRAY, PersistentDataType.LONG_ARRAY
    );


    /**
     * Reads an entry from a container, trying each readable type in turn (booleans are read as bytes).
     *
     * @param container the container
     * @param key       the entry key
     * @return the entry with a fixed value, or null when the key is absent or of an unreadable type
     */
    @Nullable
    public static ResolvablePersistentDataEntry fromContainer(@NotNull PersistentDataContainerView container, @NotNull NamespacedKey key) {
        for (PersistentDataType<?, ?> type : READABLE_TYPES) {
            if (container.has(key, type)) {
                Object value = container.get(key, type);
                return value == null ? null : fromValue(ResolvableNamespacedKey.of(key), value);
            }
        }
        return null;
    }

    /**
     * Reads an entry from a container, trying each readable type in turn (booleans are read as bytes).
     *
     * @param container the container
     * @param key       the entry key
     * @return the entry with a fixed value, or null when the key is absent or of an unreadable type
     */
    @Nullable
    public static ResolvablePersistentDataEntry fromContainer(@NotNull PersistentDataContainer container, @NotNull NamespacedKey key) {
        for (PersistentDataType<?, ?> type : READABLE_TYPES) {
            if (container.has(key, type)) {
                Object value = container.get(key, type);
                return value == null ? null : fromValue(ResolvableNamespacedKey.of(key), value);
            }
        }
        return null;
    }

    /**
     * Reads a configured entry, see {@link #fromValue}.
     *
     * @param rawKey   the configured key, read with {@link ResolvableNamespacedKey#auto}
     * @param rawValue the configured value
     * @return the entry, or null when the value has no supported type
     */
    @Nullable
    public static ResolvablePersistentDataEntry fromKeyValue(@NotNull String rawKey, @NotNull Object rawValue) {
        ResolvableNamespacedKey key = ResolvableNamespacedKey.auto(rawKey);
        return fromValue(key, rawValue);
    }

    /**
     * Creates an entry from a value. A number, boolean or primitive array picks the matching type. A string ending with
     * a known {@code @type} suffix ({@code string}, {@code int}/{@code integer}, {@code long}, {@code double},
     * {@code float}, {@code byte}, {@code short}, {@code boolean}/{@code bool}, {@code byte_array}, {@code int_array},
     * {@code long_array}) is read as that type; any other string is a string entry.
     *
     * @param key      the entry key
     * @param rawValue the value
     * @return the entry, or null when the value has no supported type
     */
    @Nullable
    public static ResolvablePersistentDataEntry fromValue(@NotNull ResolvableNamespacedKey key, @NotNull Object rawValue) {
        return switch (rawValue) {
            case String str -> fromStringValue(key, str);
            case Integer intValue -> new IntEntry(key, ResolvableInt.of(intValue));
            case Long longValue -> new LongEntry(key, ResolvableLong.of(longValue));
            case Boolean boolValue -> new BooleanEntry(key, ResolvableBoolean.of(boolValue));
            case Double doubleValue -> new DoubleEntry(key, ResolvableDouble.of(doubleValue));
            case Float floatValue -> new FloatEntry(key, ResolvableFloat.of(floatValue));
            case Byte byteValue -> new ByteEntry(key, ResolvableByte.of(byteValue));
            case Short shortValue -> new ShortEntry(key, ResolvableShort.of(shortValue));
            case byte[] byteArray -> new ByteArrayEntry(key, ResolvableByteArray.of(byteArray));
            case int[] intArray -> new IntArrayEntry(key, ResolvableIntArray.of(intArray));
            case long[] longArray -> new LongArrayEntry(key, ResolvableLongArray.of(longArray));
            default -> null;
        };
    }

    @Nullable
    private static ResolvablePersistentDataEntry fromStringValue(@NotNull ResolvableNamespacedKey key, @NotNull String str) {
        int atIndex = str.lastIndexOf('@');
        if (atIndex > 0 && atIndex < str.length() - 1) {
            String type = str.substring(atIndex + 1).toLowerCase(Locale.ROOT);
            String rawValue = str.substring(0, atIndex);
            if (KNOWN_TYPES.contains(type)) {
                return switch (type) {
                    case "string" -> new StringEntry(key, ResolvableString.auto(rawValue));
                    case "int", "integer" -> {
                        ResolvableInt resolved = ResolvableInt.autoOrNull(rawValue);
                        yield new IntEntry(key, resolved);
                    }
                    case "long" -> {
                        ResolvableLong resolved = ResolvableLong.autoOrNull(rawValue);
                        yield new LongEntry(key, resolved);
                    }
                    case "double" -> {
                        ResolvableDouble resolved = ResolvableDouble.autoOrNull(rawValue);
                        yield new DoubleEntry(key, resolved);
                    }
                    case "float" -> {
                        ResolvableFloat resolved = ResolvableFloat.autoOrNull(rawValue);
                        yield new FloatEntry(key, resolved);
                    }
                    case "byte" -> {
                        ResolvableByte resolved = ResolvableByte.autoOrNull(rawValue);
                        yield new ByteEntry(key, resolved);
                    }
                    case "short" -> {
                        ResolvableShort resolved = ResolvableShort.autoOrNull(rawValue);
                        yield new ShortEntry(key, resolved);
                    }
                    case "boolean", "bool" -> {
                        ResolvableBoolean resolved = ResolvableBoolean.autoOrNull(rawValue);
                        yield new BooleanEntry(key, resolved);
                    }
                    case "byte_array" -> new ByteArrayEntry(key, ResolvableByteArray.auto(rawValue));
                    case "int_array" -> new IntArrayEntry(key, ResolvableIntArray.auto(rawValue));
                    case "long_array" -> new LongArrayEntry(key, ResolvableLongArray.auto(rawValue));
                    default -> null;
                };
            }
        }
        return new StringEntry(key, ResolvableString.auto(str));
    }
}
