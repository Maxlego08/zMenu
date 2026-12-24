package fr.maxlego08.menu.click;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.click.ClickFilter;
import fr.maxlego08.menu.api.item.click.ClickHand;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.itemstack.FullSimilar;
import fr.maxlego08.menu.loader.MenuItemStackLoader;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.registry.ZRuleLoaderRegistry;
import fr.maxlego08.menu.requirement.actions.OpenDataTemplate;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.block.Action;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.time.Duration;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Reads the {@code open-with-item} section of a menu file, see {@link ClickItem}. The {@code actions} of the files made
 * before 1.2.0.0 (names of Bukkit actions) are still read, and open the menu with the same clicks as before.
 */
public final class ClickItemLoader {

    private static final List<Action> CLICK_ACTIONS = Arrays.stream(Action.values()).filter(action -> action != Action.PHYSICAL).toList();

    private static final double MAXIMUM_COOLDOWN = Duration.ofDays(365).toSeconds();

    private final ZMenuPlugin plugin;
    private final YamlConfiguration configuration;
    private final File file;
    private final ConfigurationSection section;
    private final String path;

    private ClickItemLoader(ZMenuPlugin plugin, YamlConfiguration configuration, File file, ConfigurationSection section) {
        this.plugin = plugin;
        this.configuration = configuration;
        this.file = file;
        this.section = section;
        this.path = section.getCurrentPath();
    }

    /**
     * @return the item that opens the menu, or null when the file has none, or one that cannot be read
     */
    public static @Nullable ClickItem load(@NotNull ZMenuPlugin plugin, @NotNull YamlConfiguration configuration, @NotNull File file) {
        ConfigurationSection section = configuration.getConfigurationSection("openWithItem");
        if (section == null) section = configuration.getConfigurationSection("open-with-item");
        if (section == null) return null;
        try {
            return new ClickItemLoader(plugin, configuration, file, section).load();
        } catch (Exception exception) {
            Logger.info("Unable to load the open with item of " + file.getAbsolutePath() + ": " + exception.getMessage(), Logger.LogType.ERROR);
            return null;
        }
    }

    private @Nullable ClickItem load() throws Exception {
        String itemId = this.section.getString("item-id");
        boolean hasItem = this.section.isConfigurationSection("item");
        ClickItem.Builder builder;
        if (itemId != null) {
            if (hasItem) this.warn("Both item and item-id are set at " + this.path + this.where() + ": only item-id is used");
            builder = ClickItem.builder(itemId);
        } else if (hasItem) {
            builder = ClickItem.builder(new MenuItemStackLoader(this.plugin.getInventoryManager())
                    .load(ZLoadContext.of(this.plugin, this.plugin, this.file, this.configuration).at(this.path + ".item."))).comparison(this.comparison());
        } else {
            this.warn("No item opens the menu: " + this.path + this.where() + " needs an item section, or the item-id of a custom item");
            return null;
        }

        return builder.filter(this.filter())
                .priority(this.section.getInt("priority", 0))
                .convert(this.section.getBoolean("convert", true))
                .usable(this.section.getBoolean("usable", false))
                .liveText(this.section.getBoolean("live-text", true))
                .page(this.section.getInt("page", 1))
                .data(OpenDataTemplate.of(this.section.get("data")).values())
                .uses(this.uses())
                .lastUseActions(this.plugin.getButtonManager().loadActions(this.configuration, this.path + ".last-use-actions", this.file))
                .cooldown(this.cooldown())
                .cooldownActions(this.plugin.getButtonManager().loadActions(this.configuration, this.path + ".cooldown-actions", this.file))
                .showCooldown(this.section.getBoolean("show-cooldown", false))
                .build();
    }

    private int uses() {
        Object value = this.section.get("uses");
        if (value == null) {
            if (this.section.contains("last-use-actions")) this.warn("last-use-actions at " + this.path + this.where() + " does nothing without uses");
            return 0;
        }
        if (value instanceof Integer uses && uses > 0) return uses;
        this.warn("The uses " + value + " at " + this.path + ".uses" + this.where() + " is not a number from 1: the item has no limit");
        return 0;
    }

    private Duration cooldown() {
        Object value = this.section.get("cooldown");
        double seconds = value instanceof Number number ? number.doubleValue() : 0;
        if (value != null && (!(value instanceof Number) || !(seconds >= 0) || seconds > MAXIMUM_COOLDOWN)) {
            this.warn("The cooldown " + value + " at " + this.path + ".cooldown" + this.where() + " is not a number of seconds: the item has no cooldown");
            return Duration.ZERO;
        }
        if (seconds == 0 && (this.section.contains("cooldown-actions") || this.section.getBoolean("show-cooldown"))) {
            this.warn("cooldown-actions and show-cooldown at " + this.path + this.where() + " do nothing without a cooldown");
        }
        return Duration.ofMillis(Math.round(seconds * 1000));
    }

    private ClickFilter filter() {
        ClickFilterLoader loader = new ClickFilterLoader(this.section, this.file);
        if (this.section.contains("actions")) {
            if (!this.section.contains("clicks") && !this.section.contains("target") && !this.section.contains("hand")) return ClickFilter.ofActions(this.actions());
            this.warn("The old key actions at " + this.path + this.where() + " is not used, since clicks, target or hand is set");
        }
        return ClickFilter.of(loader.clicks("clicks", ClickFilter.CLICKS, ClickFilter.DEFAULT.clicks()), loader.target("target"), loader.hand(ClickHand.ANY));
    }

    private Set<Action> actions() {
        Set<Action> actions = EnumSet.noneOf(Action.class);
        for (String name : ClickFilterLoader.strings(this.section.get("actions"))) {
            Action action = ClickFilterLoader.find(Action.class, name);
            if (action == Action.PHYSICAL) {
                this.warn("Action PHYSICAL at " + this.path + ".actions" + this.where() + " does nothing: walking on a block is not a click with an item");
            } else if (action == null) {
                Logger.info("Action " + name + " is not valid at " + this.path + ".actions" + this.where() + ", expected one of " + CLICK_ACTIONS, Logger.LogType.ERROR);
            } else {
                actions.add(action);
            }
        }
        if (actions.isEmpty()) this.warn("No click opens the menu with its item: " + this.path + ".actions" + this.where() + " needs at least one of " + CLICK_ACTIONS);
        return actions;
    }

    /**
     * Reads how an item without the tag of zMenu is recognised: {@code tag} for never, {@code rule} with a {@code rule}
     * section, or an {@link ItemStackSimilar} of the registry.
     */
    private ItemStackSimilar comparison() {
        String type = this.section.getString("type", "full");
        if (type.equalsIgnoreCase(TagSimilar.NAME)) return new TagSimilar();
        if (type.equalsIgnoreCase(RuleSimilar.NAME)) {
            ConfigurationSection ruleSection = this.section.getConfigurationSection("rule");
            Rule rule = ruleSection == null ? null : ZRuleLoaderRegistry.loadRule(ruleSection.getValues(true));
            if (rule != null && rule.isValid()) return new RuleSimilar(rule);
            this.warn("The rule at " + this.path + ".rule" + this.where() + " is missing or invalid: only the items given by zMenu open the menu");
            return new TagSimilar();
        }
        return this.plugin.getItemStackService().getVerification(type).orElseGet(() -> {
            Stream<String> names = this.plugin.getInventoryManager().getRegistries().registry(Registries.ITEM_VERIFICATION).stream().map(ItemStackSimilar::getName);
            this.warn("Unknown type " + type + " at " + this.path + ".type" + this.where() + ", using full. Available types: "
                    + Stream.concat(names, Stream.of(RuleSimilar.NAME, TagSimilar.NAME)).sorted().toList());
            return new FullSimilar();
        });
    }

    private String where() {
        return " in " + this.file.getAbsolutePath();
    }

    private void warn(String message) {
        Logger.info(message, Logger.LogType.WARNING);
    }
}
