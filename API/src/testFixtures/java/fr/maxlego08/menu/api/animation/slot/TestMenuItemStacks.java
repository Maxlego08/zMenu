package fr.maxlego08.menu.api.animation.slot;

import fr.maxlego08.menu.api.item.MenuItem;

import java.lang.reflect.Proxy;

/**
 * Creates {@link MenuItem} stand-ins for the compiler tests. The compiler only ever carries
 * them around, it never builds them, so a proxy that answers nothing is enough.
 */
public final class TestMenuItemStacks {

    private TestMenuItemStacks() {
    }

    public static MenuItem named(String name) {
        return (MenuItem) Proxy.newProxyInstance(
                TestMenuItemStacks.class.getClassLoader(),
                new Class<?>[]{MenuItem.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "toString" -> name;
                    case "hashCode" -> name.hashCode();
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
    }
}
