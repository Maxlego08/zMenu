package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.StaticCheck;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.item.component.builtin.CustomNameComponent;
import fr.maxlego08.menu.api.item.component.builtin.ItemNameComponent;
import fr.maxlego08.menu.api.item.component.builtin.LoreComponent;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.requirement.actions.OpenDataTemplate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * The item that opens a menu: its {@code open-with-item}. Recognised by its tag, or by its look when it has none; one
 * recognised by its look gets the tag on its first click, see {@link #canConvert(ClickItem)}. A custom item is only
 * recognised by its id: {@link CustomItemService} builds it and keeps its look up to date.
 */
final class OpenItem implements ItemUse, SpentUse.Limited {

    private static final Set<String> TYPES_READING_THE_MATERIAL = Set.of("full", "material");

    private final OpenItemIndex index;
    private final MenuService menuService;
    private final Menu menu;
    private final String id;
    private final ClickItem clickItem;
    private final OpenDataTemplate data;
    private final boolean converts;
    private final boolean placeholders;
    private final @Nullable Material expectedMaterial;
    /**
     * The material every copy of the item has, once a built one had the expected one; null while it is not known, and
     * for good when another plugin, a placeholder or a texture decides it.
     */
    private volatile @Nullable Material material;

    OpenItem(@NotNull OpenItemIndex index, @NotNull MenuService menuService, @NotNull Menu menu, @NotNull ClickItem clickItem) {
        this.index = index;
        this.menuService = menuService;
        this.menu = menu;
        this.id = OpenItemMenus.id(menu);
        this.clickItem = clickItem;
        this.data = OpenDataTemplate.ofTemplates(clickItem.data());
        this.converts = canConvert(clickItem);
        MenuItem menuItem = clickItem.item();
        this.placeholders = menuItem != null && hasPlaceholders(menuItem);
        String written = menuItem == null ? null : menuItem.getMaterial();
        boolean readsMaterial = TYPES_READING_THE_MATERIAL.contains(clickItem.comparison().getName());
        this.expectedMaterial = readsMaterial && written != null ? Material.matchMaterial(written) : null;
    }

    private static boolean hasPlaceholders(MenuItem menuItem) {
        return !StaticCheck.isStatic(menuItem.getDisplayNameTemplate(null)) || !StaticCheck.isStatic(menuItem.getLoreTemplate(null))
                || menuItem.getItemComponents().stream().anyMatch(component -> isText(component) && !component.isStatic());
    }

    private static boolean isText(ItemComponent component) {
        return component instanceof ItemNameComponent || component instanceof CustomNameComponent || component instanceof LoreComponent;
    }

    @Override
    public @NotNull Menu menu() {
        return this.menu;
    }

    /**
     * @return what names the menu on its item, see {@link OpenItemMenus#id(Menu)}
     */
    @NotNull String id() {
        return this.id;
    }

    @Override
    public @Nullable String itemId() {
        return this.clickItem.itemId();
    }

    @NotNull ClickItem clickItem() {
        return this.clickItem;
    }

    /**
     * Whether items without a tag may get it. Only with {@code type: full}, whose match is the exact item, and when the
     * item has a name, a lore or a model of its own: an ordinary item of a player would be lost to the menu otherwise.
     */
    private static boolean canConvert(ClickItem clickItem) {
        MenuItem menuItem = clickItem.item();
        if (menuItem == null || !clickItem.convert() || !clickItem.comparison().getName().equals("full")) return false;
        String modelId = menuItem.getModelID();
        return menuItem.getDisplayNameTemplate(null) != null || !menuItem.getLoreTemplate(null).isEmpty()
                || modelId != null && !modelId.equals("0") || menuItem.getItemModelString() != null;
    }

    /**
     * @return the item as it is now for the player, with its tag or its id, or null when it cannot be built
     */
    @Nullable ItemStack create(@NotNull Player player) {
        MenuItem menuItem = this.clickItem.item();
        if (menuItem == null) return this.index.customItems().createItem(player, this.clickItem.itemId());
        return this.build(menuItem, player, this.maxUses());
    }

    /**
     * @return the item as {@code itemStack} has to be now: with the same uses left. Null when it cannot be built, or for a custom item
     */
    @Nullable ItemStack createLike(@NotNull Player player, @NotNull ItemStack itemStack) {
        MenuItem menuItem = this.clickItem.item();
        ItemStack built = menuItem == null ? null : this.build(menuItem, player, ItemUses.left(itemStack, this.maxUses()));
        if (built != null) ItemUses.copy(itemStack, built);
        return built;
    }

    private @Nullable ItemStack build(MenuItem menuItem, Player player, int left) {
        ItemStack built = menuItem.build(player, true, ItemUses.placeholders(left, this.maxUses()));
        return built == null || built.isEmpty() ? null : this.tag(built);
    }

    @Override
    public int maxUses() {
        return this.clickItem.uses();
    }

    @Override
    public boolean owns(@NotNull ItemStack itemStack) {
        return this.index.owner(itemStack) == this;
    }

    @Override
    public @NotNull ItemStack withUses(@NotNull Player player, @NotNull ItemStack itemStack, int left) {
        if (this.itemId() != null) return this.index.customItemWithUses(player, itemStack, this.itemId(), left);
        ItemStack copy = itemStack.clone();
        ItemUses.set(copy, left, this.maxUses());
        ItemStack built = this.placeholders ? this.build(this.clickItem.item(), player, left) : null;
        return built == null ? copy : LiveItemText.withTextOf(copy, built);
    }

    private ItemStack tag(ItemStack itemStack) {
        ItemStack tagged = OpenItemTag.tagged(itemStack, this.id);
        if (this.showsCooldown()) CooldownGroup.set(tagged, this.id);
        return tagged;
    }

    /**
     * @return whether the menu opens with this kind of click
     */
    boolean accepts(@NotNull ItemClick click) {
        return click.isAcceptedBy(this.clickItem.filter());
    }

    /**
     * Whether an item without a tag opens the menu, by its look or the id of its custom item. The item of the menu is only
     * built when the material may match.
     *
     * @param player the player who clicks
     * @param item   the item that clicked, without a tag
     */
    boolean looksLike(@NotNull Player player, @NotNull ItemStack item) {
        MenuItem menuItem = this.clickItem.item();
        if (menuItem == null) return this.clickItem.itemId().equals(this.index.customItems().getItemId(item).orElse(null));
        ItemStackSimilar similar = this.clickItem.comparison();
        if (similar instanceof TagSimilar || !this.acceptsUntagged()) return false;
        if (similar instanceof RuleSimilar rule) return rule.matches(item);
        Material known = this.material;
        if (known != null && known != item.getType()) return false;

        ItemStack built = menuItem.build(player, true, ItemUses.placeholders(this.maxUses(), this.maxUses()));
        if (built == null) return false;
        if (known == null && built.getType() == this.expectedMaterial) this.material = this.expectedMaterial;
        return similar.isSimilar(built, item);
    }

    @Override
    public @NotNull String cooldownId() {
        return "menu/" + this.id;
    }

    @Override
    public long cooldownMillis() {
        return this.clickItem.cooldown().toMillis();
    }

    @Override
    public void onCooldown(@NotNull ItemClick click, long remaining) {
        if (this.clickItem.cooldownActions().isEmpty()) return;
        Placeholders placeholders = new Placeholders().withNumber("cooldown", Math.ceilDiv(remaining, 1000L));
        Action.runAll(this.clickItem.cooldownActions(), this.menuService.context(click.player(), this.menu, placeholders, MenuTrigger.ITEM));
    }

    @Override
    public boolean showsCooldown() {
        return this.clickItem.showCooldown() && this.cooldownMillis() > 0;
    }

    /**
     * Not shown on an ordinary item, whose whole material would turn grey, unless the material is what opens the menu.
     */
    @Override
    public void showCooldown(@NotNull ItemClick click) {
        ItemStack item = this.converts ? this.tag(click.item()) : click.item();
        if (!CooldownGroup.isSet(item) && !this.clickItem.comparison().getName().equals("material")) return;
        click.player().setCooldown(item, (int) Math.min(Integer.MAX_VALUE, Math.ceilDiv(this.cooldownMillis(), 50L)));
    }

    @Override
    public boolean cancelsClick() {
        return true;
    }

    @Override
    public boolean use(@NotNull ItemClick click) {
        Player player = click.player();
        boolean limited = this.maxUses() > 0;
        if (limited && this.index.pendingUses().isWaiting(player)) return false;
        if (this.index.owner(click.item()) == null) this.convert(click);
        PendingUse pendingUse = new PendingUse(this.index.pendingUses(), player, click.hand(), limited ? this : null, () -> this.runLastUseActions(player));
        return this.index.open(MenuOpenRequest.builder(player, this.menu).page(this.clickItem.page())
                .data(this.data.render(new Placeholders(), player)).build(), pendingUse).isSuccess();
    }

    private void runLastUseActions(Player player) {
        Action.runAll(this.clickItem.lastUseActions(), this.menuService.context(player, this.menu, new Placeholders(), MenuTrigger.ITEM));
    }

    /**
     * An item with a limited number of uses must carry the tag: an ordinary one would be a new one each time.
     *
     * @return whether an item without the tag may open the menu
     */
    boolean acceptsUntagged() {
        return this.maxUses() == 0 || this.converts;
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
        return this.placeholders && this.clickItem.liveText();
    }

    /**
     * Tags the whole stack in the hand, when it may be. Done before the menu may store the inventory away.
     */
    void convert(@NotNull ItemClick click) {
        if (!this.converts) return;
        PlayerInventory inventory = click.player().getInventory();
        ItemStack held = inventory.getItem(click.hand());
        if (held.equals(click.item())) inventory.setItem(click.hand(), this.tag(held));
    }
}
