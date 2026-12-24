package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.requirement.actions.OpenItemAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoActionLoader
public class OpenItemLoader extends ActionLoader {

    public OpenItemLoader(MenuPlugin plugin) {
        super("open_item", "open-item");
    }

    @Override
    public @NotNull Action load(@NotNull String path, @NotNull TypedMapAccessor accessor, @NotNull File file) {
        String menu = accessor.getString("menu", "");
        if (menu.isBlank()) throw new IllegalArgumentException("it needs the menu whose item is given");
        return new OpenItemAction(menu, number(accessor, "amount"), number(accessor, "uses"));
    }

    private static @Nullable ResolvableInt number(TypedMapAccessor accessor, String key) {
        String value = accessor.getString(key, null);
        if (value == null) return null;
        ResolvableInt number = ResolvableInt.autoOrNull(value);
        if (number == null || !number.isDynamic() && number.getResolvedValue() < 1) {
            throw new IllegalArgumentException("the " + key + " " + value + " is not a number from 1");
        }
        return number;
    }
}
