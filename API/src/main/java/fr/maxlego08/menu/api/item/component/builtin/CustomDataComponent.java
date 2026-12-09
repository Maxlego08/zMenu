package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvablePersistentDataEntry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes entries into the item's persistent data container (the {@code custom_data} data component).
 */
@SuppressWarnings("unused")
public class CustomDataComponent extends ItemComponent {

    private final @NotNull List<@NotNull ResolvablePersistentDataEntry> pdcEntries;

    /**
     * Creates the component.
     *
     * @param pdcEntries the entries to write
     */
    public CustomDataComponent(@NotNull List<@NotNull ResolvablePersistentDataEntry> pdcEntries) {
        this.pdcEntries = pdcEntries;
    }

    /**
     * Returns the entries written to the persistent data container.
     *
     * @return the entries
     */
    public @NotNull List<@NotNull ResolvablePersistentDataEntry> getPdcEntries() {
        return this.pdcEntries;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        itemStack.editPersistentDataContainer(container -> {
            for (ResolvablePersistentDataEntry entry : this.pdcEntries) {
                entry.applyTo(container, context);
            }
        });
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        for (ResolvablePersistentDataEntry entry : this.pdcEntries) {
            map.put(String.valueOf(entry.serializeKey()), entry.serializeValue());
        }
        return map;
    }

}
