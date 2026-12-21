package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ChargedProjectiles;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code charged_projectiles} data component: the projectiles loaded in a crossbow, each built for the viewing player.
 */
@SuppressWarnings("unused")
public class ChargedProjectilesComponent extends ItemComponent {
    private final @NotNull List<@NotNull MenuItem> projectiles;

    /**
     * Creates the component.
     *
     * @param projectiles the loaded projectiles
     */
    public ChargedProjectilesComponent(@NotNull List<@NotNull MenuItem> projectiles) {
        this.projectiles = projectiles;
    }

    /**
     * Returns the loaded projectiles.
     *
     * @return the projectiles
     */
    public @NotNull List<@NotNull MenuItem> getProjectiles() {
        return this.projectiles;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        ChargedProjectiles.Builder chargedProjectiles = ChargedProjectiles.chargedProjectiles();
        for (MenuItem menuItemStack : this.projectiles) {
            chargedProjectiles.add(menuItemStack.build(player));
        }
        itemStack.setData(DataComponentTypes.CHARGED_PROJECTILES, chargedProjectiles.build());
    }

    @Override
    public @Nullable Object serialize() {
        List<Map<String, Object>> items = new ArrayList<>(this.projectiles.size());
        for (MenuItem menuItemStack : this.projectiles) {
            items.add(menuItemStack.serializeToMap());
        }
        return items;
    }
}
