package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * The item that opens a menu: its {@code open-with-item}.
 */
final class OpenItem implements ClickItem {

    private static final Set<String> TYPES_READING_THE_MATERIAL = Set.of("full", "material");

    private final MenuService menuService;
    private final ContainerMenu menu;
    private final OpenWithItem openWithItem;
    private final @Nullable Material expectedMaterial;
    /**
     * The material every copy of the item has, once a built one had the expected one; null while it is not known, and
     * for good when another plugin, a placeholder or a texture decides it.
     */
    private volatile @Nullable Material material;

    OpenItem(@NotNull MenuService menuService, @NotNull ContainerMenu menu, @NotNull OpenWithItem openWithItem) {
        this.menuService = menuService;
        this.menu = menu;
        this.openWithItem = openWithItem;
        String written = openWithItem.getItemStack().getMaterial();
        boolean readsMaterial = TYPES_READING_THE_MATERIAL.contains(openWithItem.getItemStackSimilar().getName());
        this.expectedMaterial = readsMaterial && written != null ? Material.matchMaterial(written) : null;
    }

    @NotNull ContainerMenu menu() {
        return this.menu;
    }

    @NotNull OpenWithItem openWithItem() {
        return this.openWithItem;
    }

    /**
     * Whether this click opens the menu. The item is only built when the material may match.
     */
    boolean matches(@NotNull ItemClick click) {
        if (!this.openWithItem.getActions().contains(click.action())) return false;
        Material known = this.material;
        if (known != null && known != click.item().getType()) return false;

        MenuItem menuItem = this.openWithItem.getItemStack();
        ItemStack built = menuItem.build(click.player());
        if (built == null) return false;
        if (known == null && built.getType() == this.expectedMaterial) this.material = this.expectedMaterial;
        return this.openWithItem.getItemStackSimilar().isSimilar(built, click.item());
    }

    @Override
    public @NotNull String cooldownId() {
        return "menu/" + this.menu.key().asString();
    }

    @Override
    public long cooldownMillis() {
        return 0;
    }

    @Override
    public boolean cancelsClick() {
        return true;
    }

    @Override
    public boolean use(@NotNull ItemClick click) {
        return this.menuService.open(click.player(), this.menu).isSuccess();
    }
}
