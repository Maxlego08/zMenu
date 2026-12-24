package fr.maxlego08.menu;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.event.ZMenuItemsLoad;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.StaticCheck;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.item.custom.mechanic.MechanicFactory;
import fr.maxlego08.menu.api.item.custom.mechanic.MechanicListener;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.click.ItemUses;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.item.CustomItemData;
import fr.maxlego08.menu.mechanics.itemjoin.ItemJoinMechanicFactory;
import fr.maxlego08.menu.mechanics.onclick.OnClickMechanic;
import fr.maxlego08.menu.mechanics.onclick.OnClickMechanicFactory;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public class ZItemManager implements CustomItemService {
    private final NamespacedKey itemIdKey;
    private final NamespacedKey ownerKey;
    private final ZMenuPlugin menuPlugin;

    private final Map<String, MechanicListener> mechanicListeners = new ConcurrentHashMap<>();
    private final Map<String, Plugin> mechanicOwners = new ConcurrentHashMap<>();

    private final Map<String, CustomItemData> customItems = new ConcurrentHashMap<>();

    private boolean isFirstLoad = true;

    public ZItemManager(ZMenuPlugin menuPlugin) {
        this.itemIdKey = new NamespacedKey(menuPlugin, "item-id");
        this.ownerKey = new NamespacedKey(menuPlugin, "owner");
        this.menuPlugin = menuPlugin;
    }

    private void loadMechanics(){
        WritableRegistry<MechanicFactory<?>> mechanics = this.menuPlugin.getInventoryManager().getRegistries().writable(Registries.MECHANIC);
        mechanics.register(this.menuPlugin, new ItemJoinMechanicFactory(this.menuPlugin));
        mechanics.register(this.menuPlugin, new OnClickMechanicFactory(this.menuPlugin));
    }

    @Override
    public void loadAll() {
        this.loadMechanics();
        this.loadCustomItems();
    }

    @Override
    public void loadCustomItems() {
        File itemsFolder = new File(this.menuPlugin.getDataFolder(), "items");
        if (!itemsFolder.exists()) {
            if (itemsFolder.mkdirs()) {
                Logger.info("Items folder created.");
            } else {
                Logger.info("Failed to create items folder.", Logger.LogType.ERROR);
            }
        }
        try (Stream<Path> stream = Files.walk(Paths.get(itemsFolder.getPath()))) {
            stream.skip(1).map(Path::toFile).filter(File::isFile).filter(e -> e.getName().endsWith(".yml")).forEach(this::loadCustomItem);
            ZMenuItemsLoad event = new ZMenuItemsLoad(new HashSet<>(this.customItems.keySet()), !this.isFirstLoad);
            this.menuPlugin.getServer().getPluginManager().callEvent(event);
            if (this.isFirstLoad) {
                this.isFirstLoad = false;
            }
        } catch (IOException exception) {
            if (Configuration.enableDebug){
                Logger.info("Error while loading items: " + exception.getMessage(), Logger.LogType.ERROR);
            }
        }
    }

    @Override
    public void loadCustomItem(File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        for (String itemId : config.getKeys(false)) {
            String path = itemId + ".";
            MenuItem menuItemStack = this.menuPlugin.getItemStackService().load(config, path, file);
            if (menuItemStack != null) {
                Set<String> mechanicIds = new HashSet<>();

                ConfigurationSection mechanicSection = config.getConfigurationSection(itemId + ".mechanics");
                if (mechanicSection != null) {
                    path += "mechanics.";
                    for (String mechanicId : mechanicSection.getKeys(false)) {
                        MechanicFactory<?> factory = this.getMechanicFactory(mechanicId).orElse(null);
                        if (factory != null) {
                            factory.parse(this.menuPlugin, itemId, mechanicSection.getConfigurationSection(mechanicId), config, file, path + mechanicId + ".");
                            mechanicIds.add(factory.getMechanicId());
                        } else {
                            List<String> available = this.mechanics().stream().map(MechanicFactory::getMechanicId).toList();
                            Logger.info("No MechanicFactory found for mechanicId " + mechanicId + " in item " + itemId + " from file " + file.getName() + "(available factories: " + available + ")", Logger.LogType.WARNING);
                        }
                    }
                }
                ConfigurationSection itemSection = config.getConfigurationSection(itemId);
                boolean saveOwnerInPDC = true;
                boolean skipItemUpdate = false;
                if (itemSection != null) {
                    saveOwnerInPDC = itemSection.getBoolean("save-owner-in-pdc", true);
                    skipItemUpdate = itemSection.getBoolean("skip-item-update", false);
                }


                this.customItems.put(itemId, new CustomItemData(menuItemStack, mechanicIds, saveOwnerInPDC, skipItemUpdate));
            } else {
                if (Configuration.enableDebug){
                    Logger.info("Impossible to load item " + itemId + " from file " + file.getName());
                }
            }
        }
    }

    @Override
    public void reloadCustomItems() {
        this.customItems.clear();
        for (MechanicFactory<?> factory : this.mechanics()) {
            factory.clearMechanics();
        }
        this.loadCustomItems();
    }

    @Override
    public boolean isCustomItem(String itemId) {
        return this.customItems.containsKey(itemId);
    }

    @Override
    public boolean isCustomItem(ItemStack itemStack) {
        return this.getItemId(itemStack).isPresent();
    }

    @Override
    public Optional<String> getItemId(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) return Optional.empty();
        String itemId = text(itemStack.getPersistentDataContainer(), this.itemIdKey);
        if (itemId == null || !this.isCustomItem(itemId)) {
            return Optional.empty();
        }
        return Optional.of(itemId);
    }

    @Override
    public void registerListeners(Plugin plugin, String mechanicId, MechanicListener listener) {
        if (this.mechanicListeners.containsKey(mechanicId)) {
            Logger.info("Listener for mechanic " + mechanicId + " is already registered.", Logger.LogType.WARNING);
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        this.mechanicListeners.put(mechanicId, listener);
        this.mechanicOwners.put(mechanicId, plugin);
    }

    /**
     * Forgets the mechanic listeners of a plugin that disables, so they can be registered again when it is enabled once
     * more; Bukkit already removed them from its handlers.
     */
    public void unregisterListeners(Plugin plugin) {
        this.mechanicOwners.entrySet().removeIf(entry -> {
            if (entry.getValue() != plugin) return false;
            MechanicListener listener = this.mechanicListeners.remove(entry.getKey());
            if (listener != null) HandlerList.unregisterAll(listener);
            return true;
        });
    }

    @Override
    public void unloadListeners() {
        for (Listener listener: this.mechanicListeners.values()) {
            HandlerList.unregisterAll(listener);
        }
    }

    @Override
    public Optional<MechanicFactory<?>> getMechanicFactory(String mechanicId) {
        Key key = ZMenuKeys.tryParse(mechanicId);
        return key == null ? Optional.empty() : this.mechanics().get(key);
    }

    private KeyedRegistry<MechanicFactory<?>> mechanics() {
        return this.menuPlugin.getInventoryManager().getRegistries().registry(Registries.MECHANIC);
    }

    @Override
    public @Nullable ItemStack createItem(@NotNull Player player, @NotNull String itemId) {
        CustomItemData itemData = this.customItems.get(itemId);
        if (itemData == null) return null;
        int maxUses = this.maxUses(itemId);
        ItemStack itemStack = itemData.menuItemStack().build(player, true, ItemUses.placeholders(maxUses, maxUses)).clone();
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta != null) {
            PersistentDataContainer persistentDataContainer = itemMeta.getPersistentDataContainer();
            persistentDataContainer.set(this.itemIdKey, PersistentDataType.STRING, itemId);
            if (itemData.saveOwnerInPDC()) {
                persistentDataContainer.set(this.ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
            }
            itemStack.setItemMeta(itemMeta);
        }
        this.menuPlugin.getInventoryManager().getOpenItems().prepare(itemStack, itemId);
        return itemStack;
    }

    /**
     * @return the uses of a new custom item, by its {@code on-click} mechanic, else by the menu it opens; 0 when it has no limit
     */
    public int maxUses(@NotNull String itemId) {
        int uses = this.getMechanicFactory(OnClickMechanic.ID).map(factory -> factory.getMechanic(itemId)).filter(OnClickMechanic.class::isInstance)
                .map(mechanic -> ((OnClickMechanic) mechanic).maxUses()).orElse(0);
        return uses > 0 ? uses : this.menuPlugin.getInventoryManager().getOpenItems().maxUses(itemId);
    }

    /**
     * @param itemStack a custom item
     * @param left      the uses to write on it
     * @return a copy with these uses, and the name and the lore that go with them
     */
    public @NotNull ItemStack withUses(@NotNull Player player, @NotNull ItemStack itemStack, @NotNull String itemId, int left) {
        ItemStack copy = itemStack.clone();
        int maxUses = this.maxUses(itemId);
        ItemUses.set(copy, left, maxUses);
        CustomItemData itemData = this.customItems.get(itemId);
        if (itemData == null) return copy;
        MenuItem menuItem = itemData.menuItemStack();
        if (StaticCheck.isStatic(menuItem.getDisplayNameTemplate(null)) && StaticCheck.isStatic(menuItem.getLoreTemplate(null))) return copy;
        UUID ownerId = itemData.saveOwnerInPDC() ? uuid(text(copy.getPersistentDataContainer(), this.ownerKey)) : null;
        Player owner = ownerId == null ? player : this.menuPlugin.getServer().getPlayer(ownerId);
        if (owner == null) return copy;
        ItemMeta built = menuItem.build(owner, true, ItemUses.placeholders(left, maxUses)).getItemMeta();
        copy.editMeta(meta -> {
            meta.displayName(built.displayName());
            meta.lore(built.lore());
        });
        return copy;
    }

    @Override
    public void giveItem(Player player, String itemId) {
        if (!this.isCustomItem(itemId)) {
            Logger.info("Item " + itemId + " is not a custom item.", Logger.LogType.WARNING);
            return;
        }

        ItemStack itemStack = this.createItem(player, itemId);
        if (itemStack != null) this.giveItem(player, itemId, itemStack);
    }

    /**
     * Gives a custom item already built, with its mechanics.
     */
    public void giveItem(@NotNull Player player, @NotNull String itemId, @NotNull ItemStack itemStack) {
        CustomItemData itemData = this.customItems.get(itemId);
        if (itemData == null) return;

        boolean shouldCancel = false;
        for (String mechanicId : itemData.mechanicIds()) {
            MechanicListener mechanicListener = this.mechanicListeners.get(mechanicId);
            if (mechanicListener != null) {
                boolean cancel = mechanicListener.onItemGive(player, itemStack, itemId);
                if (cancel) shouldCancel = true;
            }
        }

        if (shouldCancel) return;
        ZUtils.give(player, itemStack);
    }

    @Override
    public Set<String> getItemIds() {
        return this.customItems.keySet();
    }

    @Override
    public void executeCheckInventoryItems(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack itemStack = contents[i];
            if (itemStack == null || !itemStack.hasItemMeta()) continue;

            ItemMeta meta = itemStack.getItemMeta();
            if (meta == null || !meta.getPersistentDataContainer().has(this.itemIdKey)) continue;

            String itemId = text(meta.getPersistentDataContainer(), this.itemIdKey);
            if (itemId == null) continue;

            CustomItemData itemData = this.customItems.get(itemId);
            if (itemData == null || itemData.skipItemUpdate()) continue;

            MenuItem menuItemStack = itemData.menuItemStack();
            Player owner;
            if (itemData.saveOwnerInPDC()){
                UUID ownerId = uuid(text(meta.getPersistentDataContainer(), this.ownerKey));
                if (ownerId == null) continue;
                owner = this.menuPlugin.getServer().getPlayer(ownerId);
            } else {
                owner = player;
            }
            if (owner == null) continue;

            int maxUses = this.maxUses(itemId);
            ItemStack built = menuItemStack.build(owner, true, ItemUses.placeholders(ItemUses.left(itemStack, maxUses), maxUses)).clone();
            built.setAmount(itemStack.getAmount());

            ItemMeta builtMeta = built.getItemMeta();
            if (builtMeta == null) continue;
            builtMeta.getPersistentDataContainer().set(this.itemIdKey, PersistentDataType.STRING, itemId);
            if (itemData.saveOwnerInPDC()) {
                builtMeta.getPersistentDataContainer().set(this.ownerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
            }
            built.setItemMeta(builtMeta);
            this.menuPlugin.getInventoryManager().getOpenItems().prepare(built, itemId);
            ItemUses.copy(itemStack, built);

            if (!built.isSimilar(itemStack)) {
                player.getInventory().setItem(i, built);
            }
        }
    }

    /**
     * @return a text stored on an item, or null when it is missing or stored as another type, so one
     * item tagged by hand or by another plugin never stops the check of the others
     */
    private static @Nullable String text(PersistentDataContainerView container, NamespacedKey key) {
        try {
            return container.get(key, PersistentDataType.STRING);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static @Nullable UUID uuid(@Nullable String value) {
        if (value == null) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

}
