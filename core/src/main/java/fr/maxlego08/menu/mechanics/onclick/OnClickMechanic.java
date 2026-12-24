package fr.maxlego08.menu.mechanics.onclick;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.common.utils.ClickTypeParser;
import fr.maxlego08.menu.api.item.custom.mechanic.Mechanic;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.click.ClickItem;
import fr.maxlego08.menu.click.ItemClick;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * {@code on-click}: runs actions when the player clicks with the custom item in the main hand.
 */
public class OnClickMechanic extends Mechanic<OnClickMechanicFactory> implements ClickItem {

    public static final String ID = "on-click";

    public enum ClickTarget {
        AIR, BLOCK, BOTH;

        public static ClickTarget fromString(String value) {
            if (value == null) return BOTH;
            return switch (value.toLowerCase(Locale.ROOT)) {
                case "air" -> AIR;
                case "block" -> BLOCK;
                default -> BOTH;
            };
        }
    }

    private final int cooldown;
    private final boolean cancelEvent;
    private final List<ClickType> clickTypes;
    private final List<Requirement> clickRequirements;
    private final List<Action> actions;
    private final ClickTarget clickTarget;

    public OnClickMechanic(String itemId, OnClickMechanicFactory factory, ConfigurationSection section,
                           YamlConfiguration configuration, File file, String path) {
        super(itemId, factory, section);

        MenuPlugin plugin = factory.getPlugin();

        this.cooldown = section.getInt("cooldown", 0);
        this.cancelEvent = section.getBoolean("cancel-event", false);
        this.clickTarget = ClickTarget.fromString(section.getString("click-target"));
        this.clickTypes = ClickTypeParser.parse(section.getStringList("click-types"));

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

    /**
     * @return whether the mechanic answers this click: its hand, its type and where it is
     */
    public boolean accepts(ItemClick click) {
        if (click.hand() != EquipmentSlot.HAND || !this.clickTypes.contains(click.type())) return false;
        return switch (this.clickTarget) {
            case AIR -> !click.onBlock();
            case BLOCK -> click.onBlock();
            case BOTH -> true;
        };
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

    public ClickTarget getClickTarget() {
        return this.clickTarget;
    }

    public List<ClickType> getClickTypes() {
        return this.clickTypes;
    }

    public List<Requirement> getClickRequirements() {
        return this.clickRequirements;
    }

    public List<Action> getActions() {
        return this.actions;
    }
}
