package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code food} data component: the hunger and saturation restored when the item is eaten.
 */
@SuppressWarnings("unused")
public class FoodComponent extends ItemComponent {

    private final ResolvableInt nutrition;
    private final ResolvableFloat saturation;
    private final ResolvableBoolean canAlwaysEat;

    /**
     * Creates the component with fixed values.
     *
     * @param nutrition    the hunger points restored
     * @param saturation   the saturation restored
     * @param canAlwaysEat whether the item can be eaten with a full hunger bar
     */
    public FoodComponent(int nutrition, float saturation, boolean canAlwaysEat) {
        this.nutrition = ResolvableInt.of(nutrition);
        this.saturation = ResolvableFloat.of(saturation);
        this.canAlwaysEat = ResolvableBoolean.of(canAlwaysEat);
    }

    /**
     * Creates the component.
     *
     * @param nutrition    the hunger points restored
     * @param saturation   the saturation restored
     * @param canAlwaysEat whether the item can be eaten with a full hunger bar
     */
    public FoodComponent(ResolvableInt nutrition, ResolvableFloat saturation, ResolvableBoolean canAlwaysEat) {
        this.nutrition = nutrition;
        this.saturation = saturation;
        this.canAlwaysEat = canAlwaysEat;
    }

    /**
     * Returns the hunger points restored.
     *
     * @return the nutrition
     */
    public ResolvableInt getNutrition() {
        return this.nutrition;
    }

    /**
     * Returns the saturation restored.
     *
     * @return the saturation
     */
    public ResolvableFloat getSaturation() {
        return this.saturation;
    }

    /**
     * Returns whether the item can be eaten with a full hunger bar.
     *
     * @return the flag
     */
    public ResolvableBoolean getCanAlwaysEat() {
        return this.canAlwaysEat;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        FoodProperties.Builder food = FoodProperties.food();

        this.applyResolvable(context, food::nutrition, this.nutrition);
        this.applyResolvable(context, food::saturation, this.saturation);
        this.applyResolvable(context, food::canAlwaysEat, this.canAlwaysEat);

        itemStack.setData(DataComponentTypes.FOOD, food.build());
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nutrition", this.nutrition.serialize());
        map.put("saturation", this.saturation.serialize());
        if (this.canAlwaysEat != null && (this.canAlwaysEat.isDynamic() || !Boolean.FALSE.equals(this.canAlwaysEat.getResolvedValue()))) {
            map.put("can-always-eat", this.canAlwaysEat.serialize());
        }
        return map;
    }

}
