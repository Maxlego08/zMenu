package fr.maxlego08.menu.api.item.component.builtin.legacy;

import com.destroystokyo.paper.profile.PlayerProfile;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.component.builtin.ProfileComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableProfileResolvable;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@link ProfileComponent} for servers without the Paper data component API: sets the profile through {@code SkullMeta}.
 */
public class LegacyProfileComponent extends ProfileComponent {

    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");

    /**
     * Creates the component.
     *
     * @param resolvable the head profile, or {@code null} to leave the item unchanged
     */
    public LegacyProfileComponent(@Nullable ResolvableProfileResolvable resolvable) {
        super(resolvable);
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        ResolvableProfileResolvable profile = this.getProfile();
        if (profile == null) return;

        PlayerProfile resolved = profile.resolvePlayerProfile(context);
        if (resolved == null) return;

        boolean apply = itemStack.editMeta(SkullMeta.class, skullMeta -> skullMeta.setPlayerProfile(resolved));
        if (!apply && Configuration.enableDebug)
            LOGGER.info("Could not apply ProfileComponent to item: " + itemStack.getType().name());
    }
}
