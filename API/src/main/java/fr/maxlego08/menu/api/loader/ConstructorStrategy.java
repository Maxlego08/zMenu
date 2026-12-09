package fr.maxlego08.menu.api.loader;

import org.bukkit.plugin.Plugin;

/**
 * One way of building a class found by auto-registration, such as calling its constructor taking the plugin.
 *
 * @param <P> the type of the plugin passed to the constructor
 */
@FunctionalInterface
public interface ConstructorStrategy<P extends Plugin> {
    /**
     * Builds an instance of the class.
     *
     * @param clazz  the class to build
     * @param plugin the plugin the class is loaded for
     * @return the instance
     * @throws Exception if the class has no matching constructor ({@link NoSuchMethodException}, so the next strategy is
     *                   tried) or the constructor fails
     */
    Object instantiate(Class<?> clazz, P plugin) throws Exception;
}
