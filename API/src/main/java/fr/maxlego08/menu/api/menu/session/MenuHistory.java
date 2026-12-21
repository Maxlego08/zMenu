package fr.maxlego08.menu.api.menu.session;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.OpenData;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The menus a player came through before the one they see, oldest first. Immutable: every change returns a new
 * history, so a history given to an event, a view or an addon can never be changed behind the player's session.
 *
 * <p>Each entry keeps the page the player was on, so going back returns to that page.</p>
 *
 * @since 1.2.0.0
 */
public final class MenuHistory implements Iterable<MenuHistory.Entry> {

    private static final MenuHistory EMPTY = new MenuHistory(List.of());

    private final List<Entry> entries;

    private MenuHistory(@NotNull List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    /**
     * Returns the empty history.
     *
     * @return a history without any menu
     */
    @Contract(pure = true)
    public static @NotNull MenuHistory empty() {
        return EMPTY;
    }

    /**
     * Creates a history.
     *
     * @param entries the entries, oldest first
     * @return a history holding these entries
     */
    public static @NotNull MenuHistory of(@NotNull List<Entry> entries) {
        return entries.isEmpty() ? EMPTY : new MenuHistory(entries);
    }

    /**
     * Adds a menu, without data.
     *
     * @param menu the menu the player leaves
     * @param page the page they were on
     * @return this history with the menu added as the most recent entry
     */
    @Contract(pure = true)
    public @NotNull MenuHistory push(@NotNull Menu menu, int page) {
        return this.push(menu, page, OpenData.empty());
    }

    /**
     * Adds a menu with the values it was opened with.
     *
     * @param menu the menu the player leaves
     * @param page the page they were on
     * @param data the values it was opened with
     * @return this history with the menu added as the most recent entry
     */
    @Contract(pure = true)
    public @NotNull MenuHistory push(@NotNull Menu menu, int page, @NotNull OpenData data) {
        List<Entry> copy = new ArrayList<>(this.entries.size() + 1);
        copy.addAll(this.entries);
        copy.add(new Entry(menu, page, data));
        return new MenuHistory(copy);
    }

    /**
     * Removes the most recent entry.
     *
     * @return this history without its most recent entry, or this history when it is empty
     */
    @Contract(pure = true)
    public @NotNull MenuHistory pop() {
        if (this.entries.isEmpty()) return this;
        return of(this.entries.subList(0, this.entries.size() - 1));
    }

    /**
     * Returns the most recent entry.
     *
     * @return the most recent entry: where "back" goes
     */
    @Contract(pure = true)
    public @NotNull Optional<Entry> last() {
        return this.entries.isEmpty() ? Optional.empty() : Optional.of(this.entries.getLast());
    }

    /**
     * Returns the oldest entry.
     *
     * @return the oldest entry: where "home" goes
     */
    @Contract(pure = true)
    public @NotNull Optional<Entry> first() {
        return this.entries.isEmpty() ? Optional.empty() : Optional.of(this.entries.getFirst());
    }

    /**
     * Replaces a menu everywhere in the history, for a menu loaded again.
     *
     * @param oldMenu the menu to replace
     * @param newMenu the menu that takes its place
     * @return the history with the menu replaced, or this history when it does not hold the menu
     */
    @Contract(pure = true)
    public @NotNull MenuHistory replace(@NotNull Menu oldMenu, @NotNull Menu newMenu) {
        if (!this.contains(oldMenu)) return this;
        List<Entry> copy = new ArrayList<>(this.entries.size());
        for (Entry entry : this.entries) {
            copy.add(entry.menu() == oldMenu ? new Entry(newMenu, entry.page(), entry.data()) : entry);
        }
        return new MenuHistory(copy);
    }

    /**
     * Tells whether the history holds a menu, compared by identity.
     *
     * @param menu a menu
     * @return true when the history holds this menu instance
     */
    @Contract(pure = true)
    public boolean contains(@NotNull Menu menu) {
        for (Entry entry : this.entries) {
            if (entry.menu() == menu) return true;
        }
        return false;
    }

    /**
     * Returns the entries.
     *
     * @return the entries, oldest first, unmodifiable
     */
    @Contract(pure = true)
    public @NotNull List<Entry> entries() {
        return this.entries;
    }

    /**
     * Returns the menus of the entries.
     *
     * @return the menus, oldest first, unmodifiable
     */
    @Contract(pure = true)
    public @NotNull List<Menu> menus() {
        return this.entries.stream().map(Entry::menu).toList();
    }

    /**
     * Returns the number of entries.
     *
     * @return the number of entries
     */
    @Contract(pure = true)
    public int size() {
        return this.entries.size();
    }

    /**
     * Tells whether the history holds no menu.
     *
     * @return true when there is no entry
     */
    @Contract(pure = true)
    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    @Override
    public @NotNull Iterator<Entry> iterator() {
        return this.entries.iterator();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MenuHistory history && this.entries.equals(history.entries);
    }

    @Override
    public int hashCode() {
        return this.entries.hashCode();
    }

    @Override
    public String toString() {
        return "MenuHistory" + this.entries;
    }

    /**
     * A menu the player came through, the page they were on and the values it was opened with.
     *
     * @param menu the menu
     * @param page the page, from 1
     * @param data the values of its opening, given back when the player returns to it
     */
    public record Entry(@NotNull Menu menu, int page, @NotNull OpenData data) {

        /**
         * Checks the components; a page below 1 becomes 1.
         *
         * @param menu the menu
         * @param page the page, from 1
         * @param data the values of its opening
         * @throws NullPointerException when the menu or the data is null
         */
        public Entry {
            Objects.requireNonNull(menu, "menu");
            Objects.requireNonNull(data, "data");
            page = Math.max(1, page);
        }

        /**
         * An entry without data.
         *
         * @param menu the menu
         * @param page the page, from 1
         */
        public Entry(@NotNull Menu menu, int page) {
            this(menu, page, OpenData.empty());
        }
    }
}
