package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.ActionHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class RefreshSlotAction extends ActionHelper {

    private final List<Integer> slots;
    private final boolean isInPlayerInventory;

    public RefreshSlotAction(List<Integer> slots, boolean inPlayerInventory) {
        this.slots = slots;
        this.isInPlayerInventory = inPlayerInventory;
    }

    @Override
    protected void serializeProperties(@NotNull Map<String, Object> map) {
        map.put("type", "refresh-slot");
        if (!this.slots.isEmpty()) map.put("slots", this.slots);
        if (this.isInPlayerInventory) map.put("in-player-inventory", true);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        MenuView inventoryEngine = context.view().orElse(null);
        if (inventoryEngine == null) return;
        Placeholders placeholders = context.placeholders();

        List<Button> buttons = inventoryEngine.getButtons();
        int pageOffset = (inventoryEngine.getPage() - 1) * inventoryEngine.getInventory().getSize();

        for (Button b : buttons) {

            if (b == null) continue;
            if (b.isPlayerInventory() != this.isInPlayerInventory) continue;

            int offset = b.isPermanent() ? 0 : pageOffset;
            int[] matchingSlots = b.getSlots().stream()
                    .map(slot -> slot - offset)
                    .filter(this.slots::contains)
                    .mapToInt(Integer::intValue)
                    .toArray();

            if (matchingSlots.length == 0) continue;

            inventoryEngine.displayFinalButton(b, placeholders, matchingSlots);
        }
    }
}