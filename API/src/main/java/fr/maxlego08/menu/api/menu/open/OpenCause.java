package fr.maxlego08.menu.api.menu.open;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Why a menu is opened. An open set: addons may create their own causes with {@link #of(Key)}.
 *
 * @param key the key of the cause
 * @since 1.2.0.0
 */
public record OpenCause(@NotNull Key key) implements Keyed {

    /**
     * A menu opened from outside the menus, or from another menu.
     */
    public static final OpenCause OPEN = new OpenCause(ZMenuKeys.key("open"));
    /**
     * The menu the player sees, opened again on the same page (refresh, update action).
     */
    public static final OpenCause REFRESH = new OpenCause(ZMenuKeys.key("refresh"));
    /**
     * The menu the player sees, opened on another page.
     */
    public static final OpenCause PAGE = new OpenCause(ZMenuKeys.key("page"));
    /**
     * The previous menu of the history.
     */
    public static final OpenCause BACK = new OpenCause(ZMenuKeys.key("back"));
    /**
     * The first menu of the history.
     */
    public static final OpenCause HOME = new OpenCause(ZMenuKeys.key("home"));
    /**
     * The menu opened again after its file was loaded again.
     */
    public static final OpenCause RELOAD = new OpenCause(ZMenuKeys.key("reload"));

    /**
     * Checks the key.
     *
     * @param key the key of the cause
     * @throws NullPointerException when the key is null
     */
    public OpenCause {
        Objects.requireNonNull(key, "key");
    }

    /**
     * Creates a cause.
     *
     * @param key the key of the cause
     * @return a cause with this key
     */
    public static @NotNull OpenCause of(@NotNull Key key) {
        return new OpenCause(key);
    }

    /**
     * Tells whether the cause shows the menu the player already sees.
     *
     * @return true for the causes that show the menu the player already sees ({@link #REFRESH}, {@link #PAGE},
     * {@link #RELOAD}): opening animations are not played again for them
     */
    public boolean keepsTheMenu() {
        return this.equals(REFRESH) || this.equals(PAGE) || this.equals(RELOAD);
    }
}
