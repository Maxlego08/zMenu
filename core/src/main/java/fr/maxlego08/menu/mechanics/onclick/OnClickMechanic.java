package fr.maxlego08.menu.mechanics.onclick;

import fr.maxlego08.menu.ZItemManager;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.custom.mechanic.Mechanic;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.item.click.ClickFilter;
import fr.maxlego08.menu.api.item.click.ClickHand;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.click.ClickFilterLoader;
import fr.maxlego08.menu.click.ItemUse;
import fr.maxlego08.menu.click.ItemClick;
import fr.maxlego08.menu.click.SpentUse;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;

/**
 * {@code on-click}: runs actions when the player clicks with the custom item, in the main hand unless {@code hand} says otherwise.
 */
public class OnClickMechanic extends Mechanic<OnClickMechanicFactory> implements ItemUse, SpentUse.Limited {

    public static final String ID = "on-click";

    private final int cooldown;
    private final boolean cancelEvent;
    private final ClickFilter filter;
    private final List<Requirement> clickRequirements;
    private final List<Action> actions;
    private final int uses;
    private final List<Action> lastUseActions;

    public OnClickMechanic(String itemId, OnClickMechanicFactory factory, ConfigurationSection section,
                           YamlConfiguration configuration, File file, String path) {
        super(itemId, factory, section);

        MenuPlugin plugin = factory.getPlugin();

        this.cooldown = section.getInt("cooldown", 0);
        this.cancelEvent = section.getBoolean("cancel-event", false);
        ClickFilterLoader loader = new ClickFilterLoader(section, file);
        this.filter = ClickFilter.of(loader.clicks(section.contains("clicks") ? "clicks" : "click-types", Configuration.allClicksType, Configuration.allClicksType),
                loader.target(section.contains("target") ? "target" : "click-target"), loader.hand(ClickHand.MAIN));

        ConfigurationSection reqSection = section.getConfigurationSection("click-requirements");
        try {
            this.clickRequirements = reqSection != null
                    ? plugin.getButtonManager().loadRequirements(configuration, path + reqSection.getName(), file)
                    : List.of();
        } catch (Exception e) {
            throw new RuntimeException("Failed to load click requirements for item: " + itemId, e);
        }

        this.actions = plugin.getButtonManager().loadActions(configuration, path + "actions", file);
        this.uses = Math.max(0, section.getInt("uses", 0));
        this.lastUseActions = plugin.getButtonManager().loadActions(configuration, path + "last-use-actions", file);
    }

    @Override
    public @Nullable Menu menu() {
        return null;
    }

    @Override
    public @NonNull String itemId() {
        return this.getItemId();
    }

    @Override
    public @NonNull String cooldownId() {
        return "item/" + this.getItemId();
    }

    @Override
    public long cooldownMillis() {
        return this.cooldown * 1000L;
    }

    /**
     * An item with a limited number of uses is changed by the click, so the server must not place or use it too.
     */
    @Override
    public boolean cancelsClick() {
        return this.cancelEvent || this.uses > 0;
    }

    @Override
    public int maxUses() {
        return this.uses;
    }

    @Override
    public boolean owns(@NonNull ItemStack itemStack) {
        return this.getMechanicFactory().getPlugin().getItemManager().getItemId(itemStack).filter(this.getItemId()::equals).isPresent();
    }

    @Override
    public @NonNull ItemStack withUses(@NonNull Player player, @NonNull ItemStack itemStack, int left) {
        return this.getMechanicFactory().getPlugin().getItemManager() instanceof ZItemManager items ? items.withUses(player, itemStack, this.getItemId(), left) : itemStack.clone();
    }

    /**
     * Runs the requirements of this click, each with its own success and deny actions, then the actions when all pass and
     * the use is taken from the item.
     */
    @Override
    public boolean use(@NonNull ItemClick click) {
        MenuContext context = this.getMechanicFactory().getPlugin().getInventoryManager().context(click.player(), null, new Placeholders(), MenuTrigger.ITEM);
        boolean success = true;
        for (Requirement requirement : this.clickRequirements) {
            if (requirement.getClickTypes().contains(click.type())) success &= requirement.execute(context);
        }
        if (!success) return false;
        SpentUse spent = this.uses == 0 ? null : SpentUse.take(this, click.player(), click.hand());
        if (this.uses > 0 && spent == null) return false;
        Action.runAll(this.actions, context);
        if (spent != null && spent.isLast()) Action.runAll(this.lastUseActions, context);
        return true;
    }

    public int getCooldown() {
        return this.cooldown;
    }

    public boolean shouldCancelEvent() {
        return this.cancelEvent;
    }

    /**
     * @return the clicks the mechanic answers
     */
    public ClickFilter getFilter() {
        return this.filter;
    }

    public List<Requirement> getClickRequirements() {
        return this.clickRequirements;
    }

    public List<Action> getActions() {
        return this.actions;
    }
}
