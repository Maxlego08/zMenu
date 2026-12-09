package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code bundle_contents} data component: the items stored in a bundle, each built for the viewing player.
 */
@SuppressWarnings("unused")
public class BundleContentsComponent extends ItemComponent {

    private final @NotNull List<@NotNull MenuItem> contents;

    /**
     * Creates the component.
     *
     * @param contents the items stored in the bundle
     */
    public BundleContentsComponent(@NotNull List<@NotNull MenuItem> contents) {
        this.contents = contents;
    }

    /**
     * Returns the items stored in the bundle.
     *
     * @return the items
     */
    public @NotNull List<@NotNull MenuItem> getContents() {
        return this.contents;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        BundleContents.Builder bundleContents = BundleContents.bundleContents();
        for (MenuItem menuItemStack : this.contents) {
            bundleContents.add(menuItemStack.build(player));
        }
        itemStack.setData(DataComponentTypes.BUNDLE_CONTENTS, bundleContents.build());
    }

    @Override
    public @Nullable Object serialize() {
        List<Map<String, Object>> items = new ArrayList<>(this.contents.size());
        for (MenuItem menuItemStack : this.contents) {
            items.add(menuItemStack.serializeToMap());
        }
        return items;
    }

}
