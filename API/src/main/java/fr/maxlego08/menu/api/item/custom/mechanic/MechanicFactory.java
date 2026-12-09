package fr.maxlego08.menu.api.item.custom.mechanic;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Creates the mechanics of one type for custom items, and keeps the mechanic of each item that uses it.
 *
 * @param <T> the mechanic type
 */
@SuppressWarnings("unused")
public abstract class MechanicFactory<T extends Mechanic<?>> implements Keyed {
    private final MenuPlugin plugin;
    private final CustomItemService itemManager;
    private final String mechanicId;
    private final Map<String, T> mechanicByItemId = new HashMap<>();

    /**
     * Creates the factory.
     *
     * @param plugin     the plugin
     * @param mechanicId the id written in custom item files to use this mechanic
     */
    public MechanicFactory(@NotNull MenuPlugin plugin,@NotNull String mechanicId) {
        this.plugin = plugin;
        this.mechanicId = mechanicId;
        this.itemManager = plugin.getItemManager();
    }

    /**
     * Creates the mechanic of a custom item from its configuration.
     *
     * @param plugin            the plugin
     * @param itemId            the id of the custom item
     * @param mechanicSection   the configuration of the mechanic
     * @param configurationFile the whole item file
     * @param file              the item file
     * @param path              the path of the mechanic section in the file
     * @return the mechanic
     */
    @NotNull
    public abstract T parse(final MenuPlugin plugin, final String itemId, final ConfigurationSection mechanicSection, YamlConfiguration configurationFile, File file, String path);

    /**
     * Returns the mechanic of a custom item.
     *
     * @param itemId the custom item id
     * @return the mechanic, or {@code null} if the item does not use this mechanic
     */
    @Contract(pure = true)
    public @Nullable T getMechanic(@NotNull String itemId){
        return this.mechanicByItemId.get(itemId);
    }

    /**
     * Records a mechanic for its custom item, replacing a previous one.
     *
     * @param mechanic the mechanic
     */
    public void addToImplemented(@NotNull T mechanic) {
        this.mechanicByItemId.put(mechanic.getItemId(), mechanic);
    }

    /**
     * Returns whether an item is a custom item that does not use this mechanic.
     *
     * @param itemStack the item
     * @return {@code true} for a custom item without this mechanic; {@code false} for one with it or for a non-custom item
     */
    @Contract(pure = true)
    public boolean isNotImplementedIn(@Nullable ItemStack itemStack) {
        Optional<String> itemId = this.itemManager.getItemId(itemStack);
        return itemId.filter(string -> !this.mechanicByItemId.containsKey(string)).isPresent();
    }

    /**
     * Returns whether a custom item does not use this mechanic.
     *
     * @param itemID the custom item id
     * @return {@code true} if the item has no mechanic of this type
     */
    @Contract(pure = true)
    public boolean isNotImplementedIn(@NotNull String itemID) {
        return !this.mechanicByItemId.containsKey(itemID);
    }

    /**
     * Returns the id written in custom item files to use this mechanic.
     *
     * @return the mechanic id
     */
    @Contract(pure = true)
    @NotNull
    public String getMechanicId() {
        return this.mechanicId;
    }

    /**
     * The key of this factory in {@link fr.maxlego08.menu.api.registry.Registries#MECHANIC}, read from
     * {@link #getMechanicId()} like a mechanic written in a custom item file.
     *
     * @return the key
     */
    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(this.mechanicId);
    }

    /**
     * Returns the plugin.
     *
     * @return the plugin
     */
    @Contract
    @NotNull
    public MenuPlugin getPlugin() {
        return this.plugin;
    }

    /**
     * Returns the mechanics by custom item id.
     *
     * @return a live view of the entries
     */
    @NotNull
    public Set<Map.Entry<String, T>> getAllMechanics(){
        return this.mechanicByItemId.entrySet();
    }

    /**
     * Forgets every mechanic, before the custom items are reloaded.
     */
    public void clearMechanics() {
        this.mechanicByItemId.clear();
    }
}
