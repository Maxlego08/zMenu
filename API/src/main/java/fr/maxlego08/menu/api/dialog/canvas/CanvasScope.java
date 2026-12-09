package fr.maxlego08.menu.api.dialog.canvas;

import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * What one drawing of a canvas shares between its elements: a cache for values computed once per drawing (the entries
 * of a list, asked of their source once although the list draws twice), and the list entry an element is drawn for.
 * A new scope is made for each canvas drawn; the contexts made by {@link CanvasRenderContext#with} keep it.
 *
 * @since 1.2.0.0
 */
public final class CanvasScope {

    private final Map<Object, Object> cache;
    private final String list;
    private final CanvasEntry entry;

    private CanvasScope(@NotNull Map<Object, Object> cache, @Nullable String list, @Nullable CanvasEntry entry) {
        this.cache = cache;
        this.list = list;
        this.entry = entry;
    }

    /**
     * Creates an empty scope.
     *
     * @return a scope for a new drawing
     */
    public static @NotNull CanvasScope create() {
        return new CanvasScope(new HashMap<>(), null, null);
    }

    /**
     * Copies this scope for an entry of a list, sharing its cache.
     *
     * @param list  the name of the list element
     * @param entry the entry drawn
     * @return this scope, for an element drawn for an entry of a list
     */
    public @NotNull CanvasScope withEntry(@NotNull String list, @NotNull CanvasEntry entry) {
        return new CanvasScope(this.cache, list, entry);
    }

    /**
     * Gives the value kept for a key in this drawing, computing it the first time.
     *
     * @param key      a key, such as the element computing the value
     * @param supplier computes the value
     * @param <T>      the type of the value
     * @return the value
     */
    @SuppressWarnings("unchecked")
    public <T> T cached(@NotNull Object key, @NotNull Supplier<T> supplier) {
        Object value = this.cache.get(key);
        if (value == null) {
            value = supplier.get();
            this.cache.put(key, value);
        }
        return (T) value;
    }

    /**
     * Returns the list the element is drawn in.
     *
     * @return the name of the list the element is drawn in, if any
     */
    public @NotNull Optional<String> list() {
        return Optional.ofNullable(this.list);
    }

    /**
     * Returns the entry the element is drawn for.
     *
     * @return the entry the element is drawn for, inside a list fed by a source
     */
    public @NotNull Optional<CanvasEntry> entry() {
        return Optional.ofNullable(this.entry);
    }
}
