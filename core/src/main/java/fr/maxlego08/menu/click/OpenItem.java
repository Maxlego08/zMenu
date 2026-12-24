package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.StaticCheck;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * The item that opens a menu: its {@code open-with-item}. Recognised by its tag, or by its look when it has none; one
 * recognised by its look gets the tag on its first click, see {@link #canConvert(OpenWithItem)}.
 */
final class OpenItem implements ClickItem {

    private static final Set<String> TYPES_READING_THE_MATERIAL = Set.of("full", "material");

    private final OpenItemIndex index;
    private final MenuService menuService;
    private final ContainerMenu menu;
    private final OpenWithItem openWithItem;
    private final boolean converts;
    private final boolean placeholders;
    private final @Nullable Material expectedMaterial;
    /**
     * The material every copy of the item has, once a built one had the expected one; null while it is not known, and
     * for good when another plugin, a placeholder or a texture decides it.
     */
    private volatile @Nullable Material material;

    OpenItem(@NotNull OpenItemIndex index, @NotNull MenuService menuService, @NotNull ContainerMenu menu, @NotNull OpenWithItem openWithItem) {
        this.index = index;
        this.menuService = menuService;
        this.menu = menu;
        this.openWithItem = openWithItem;
        this.converts = canConvert(openWithItem);
        MenuItem menuItem = openWithItem.getItemStack();
        this.placeholders = !StaticCheck.isStatic(menuItem.getDisplayNameTemplate(null)) || !StaticCheck.isStatic(menuItem.getLoreTemplate(null));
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
     * Whether items without a tag may get it. Only with {@code type: full}, whose match is the exact item, and when the
     * item has a name, a lore or a model of its own: an ordinary item of a player would be lost to the menu otherwise.
     */
    private static boolean canConvert(OpenWithItem openWithItem) {
        if (!openWithItem.isConvert() || !openWithItem.getItemStackSimilar().getName().equals("full")) return false;
        MenuItem menuItem = openWithItem.getItemStack();
        String modelId = menuItem.getModelID();
        return menuItem.getDisplayNameTemplate(null) != null || !menuItem.getLoreTemplate(null).isEmpty()
                || modelId != null && !modelId.equals("0") || menuItem.getItemModelString() != null;
    }

    /**
     * @return the item as it is now for the player, with its tag, or null when it cannot be built
     */
    @Nullable ItemStack create(@NotNull Player player) {
        ItemStack built = this.openWithItem.getItemStack().build(player);
        return built == null || built.isEmpty() ? null : OpenItemTag.tagged(built, this.menu.key());
    }

    /**
     * @return whether the menu opens with this kind of click
     */
    boolean accepts(@NotNull ItemClick click) {
        return this.openWithItem.getActions().contains(click.action());
    }

    /**
     * Whether an item opens the menu by its look. The item of the menu is only built when the material may match.
     *
     * @param player the player who clicks
     * @param item   the item that clicked, without a tag
     */
    boolean looksLike(@NotNull Player player, @NotNull ItemStack item) {
        ItemStackSimilar similar = this.openWithItem.getItemStackSimilar();
        if (similar instanceof TagSimilar) return false;
        if (similar instanceof RuleSimilar rule) return rule.matches(item);
        Material known = this.material;
        if (known != null && known != item.getType()) return false;

        MenuItem menuItem = this.openWithItem.getItemStack();
        ItemStack built = menuItem.build(player);
        if (built == null) return false;
        if (known == null && built.getType() == this.expectedMaterial) this.material = this.expectedMaterial;
        return similar.isSimilar(built, item);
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
        if (this.index.owner(click.item()) == null) this.convert(click);
        return this.menuService.open(click.player(), this.menu).isSuccess();
    }

    /**
     * @return whether an item recognised by its look gets the tag on its first click
     */
    boolean converts() {
        return this.converts;
    }

    /**
     * @return whether the name or the lore can change without the file: they hold placeholders
     */
    boolean hasPlaceholders() {
        return this.placeholders;
    }

    /**
     * @return whether players are shown the placeholders as they are now, not as they were when the item was given
     */
    boolean hasLiveText() {
        return this.placeholders && this.openWithItem.isLiveText();
    }

    /**
     * Tags the whole stack in the hand, when it may be. Done before the menu may store the inventory away.
     */
    void convert(@NotNull ItemClick click) {
        if (!this.converts) return;
        PlayerInventory inventory = click.player().getInventory();
        ItemStack held = inventory.getItem(click.hand());
        if (held.equals(click.item())) inventory.setItem(click.hand(), OpenItemTag.tagged(held, this.menu.key()));
    }
}
