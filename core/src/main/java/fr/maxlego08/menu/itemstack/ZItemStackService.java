package fr.maxlego08.menu.itemstack;

import fr.maxlego08.menu.ZMenuItemStack;
import fr.maxlego08.menu.api.item.MenuItemBuilder;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.item.ItemStackService;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.MenuItemStackConversion;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.common.utils.PlayerUtil;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.common.utils.itemstack.MenuItemStackFromItemStack;
import fr.maxlego08.menu.common.utils.nms.ItemStackUtils;
import fr.maxlego08.menu.loader.MenuItemStackLoader;
import fr.maxlego08.menu.zcore.utils.PerformanceDebug;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.key.Key;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Map;
import java.util.Optional;

public class ZItemStackService extends ZUtils implements ItemStackService {

    private final MenuPlugin plugin;

    public ZItemStackService(MenuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public MenuItem load(YamlConfiguration configuration, String path, File file) {
        return new MenuItemStackLoader(this.plugin.getInventoryManager()).load(ZLoadContext.of(this.plugin, this.plugin, file, configuration).at(path));
    }

    @Override
    public MenuItem load(File file, Map<String, Object> map) {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.createSection("item", map);
        return this.load(configuration, "item.", file);
    }

    @Override
    public @NotNull MenuItemStackConversion fromItemStack(@NotNull ItemStack itemStack) {
        return MenuItemStackFromItemStack.convert(this.plugin.getInventoryManager(), itemStack);
    }

    @Override
    public String serialize(ItemStack itemStack) {
        return ItemStackUtils.serializeItemStack(itemStack);
    }

    @Override
    public ItemStack deserialize(String serializedItemStack) {
        return ItemStackUtils.deserializeItemStack(serializedItemStack);
    }

    @Override
    public ItemStack applyPlayerHead(ItemStack itemStack, Button button, Player player, Placeholders placeholders) {

        PerformanceDebug performanceDebug = PerformanceDebug.create("Skull item stack processing");

        performanceDebug.start("papi");
        TextTemplate owner = button.getPlayerHeadTemplate();
        String name = owner == null ? null : owner.render(placeholders.values(), player);
        performanceDebug.end();

        if (name == null) {
            performanceDebug.printSummary();
            return itemStack;
        }
        ItemStack head = this.applyPlayerHead(itemStack, name, performanceDebug);
        performanceDebug.printSummary();
        return head;
    }

    @Override
    public ItemStack applyPlayerHead(ItemStack itemStack, String name) {
        PerformanceDebug performanceDebug = PerformanceDebug.create("Skull item stack processing");
        ItemStack head = this.applyPlayerHead(itemStack, name, performanceDebug);
        performanceDebug.printSummary();
        return head;
    }

    private ItemStack applyPlayerHead(ItemStack itemStack, String name, PerformanceDebug performanceDebug) {
        if (name == null || !PlayerUtil.isValidMinecraftUsername(name)) return itemStack;

        performanceDebug.start("findOfflinePlayer");
        OfflinePlayer offlinePlayer = OfflinePlayerCache.get(name);
        performanceDebug.end();

        if (itemStack.getItemMeta() instanceof SkullMeta skullMeta) {
            performanceDebug.start("applyOwnerProfile");
            skullMeta.setOwnerProfile(offlinePlayer.getPlayerProfile().getTextures().isEmpty() ? offlinePlayer.getPlayerProfile().update().join() : offlinePlayer.getPlayerProfile());
            itemStack.setItemMeta(skullMeta);
            performanceDebug.end();
        }
        return itemStack;
    }

    @Override
    public Optional<ItemStackSimilar> getVerification(String name) {
        Key key = ZMenuKeys.tryParse(name);
        return key == null ? Optional.empty() : this.plugin.getInventoryManager().getRegistries().registry(Registries.ITEM_VERIFICATION).get(key);
    }

    @Override
    public @NotNull MenuItemBuilder newItem() {
        return new ZMenuItemBuilder(new ZMenuItemStack(this.plugin.getInventoryManager(), "code", ""));
    }
}
