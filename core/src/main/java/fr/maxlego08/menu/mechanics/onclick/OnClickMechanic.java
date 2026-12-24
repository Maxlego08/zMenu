package fr.maxlego08.menu.mechanics.onclick;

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
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;

/**
 * {@code on-click}: runs actions when the player clicks with the custom item, in the main hand unless {@code hand} says otherwise.
 */
public class OnClickMechanic extends Mechanic<OnClickMechanicFactory> implements ItemUse {

    public static final String ID = "on-click";

    private final int cooldown;
    private final boolean cancelEvent;
    private final ClickFilter filter;
    private final List<Requirement> clickRequirements;
    private final List<Action> actions;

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

    @Override
    public boolean cancelsClick() {
        return this.cancelEvent;
    }

    /**
     * Runs the requirements of this click, each with its own success and deny actions, then the actions when all pass.
     */
    @Override
    public boolean use(@NonNull ItemClick click) {
        MenuContext context = this.getMechanicFactory().getPlugin().getInventoryManager().context(click.player(), null, new Placeholders(), MenuTrigger.ITEM);
        boolean success = true;
        for (Requirement requirement : this.clickRequirements) {
            if (requirement.getClickTypes().contains(click.type())) success &= requirement.execute(context);
        }
        if (success) Action.runAll(this.actions, context);
        return success;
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
