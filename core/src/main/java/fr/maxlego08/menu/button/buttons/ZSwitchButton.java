package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.type.SwitchButton;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.option.SwitchCaseButton;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Placeholder;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.IntPredicate;

public class ZSwitchButton extends SwitchButton {

    private final TextTemplate placeholder;
    private final List<SwitchCaseButton> buttons;

    public ZSwitchButton(String placeholder, List<SwitchCaseButton> buttons) {
        this.placeholder = TextService.text(placeholder);
        this.buttons = buttons;
    }

    @Override
    protected void serializeProperties(@NotNull ConfigurationSection section) {
        section.set("type", "switch");
        section.set("key", TextService.source(this.placeholder));
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section, int inventorySize) {
        super.serialize(section, inventorySize);
        if (this.buttons.isEmpty()) return;
        ConfigurationSection buttonsSection = section.createSection("buttons");
        for (SwitchCaseButton button : this.buttons) {
            button.button().serialize(buttonsSection.createSection(button.value()), inventorySize);
        }
    }

    @Override
    public String getPlaceholder() {
        return TextService.source(this.placeholder);
    }

    @Override
    public List<SwitchCaseButton> getButtons() {
        return this.buttons;
    }

    @Override
    public Button getDisplayButton(InventoryEngine inventoryEngine, Player player) {

        if (this.buttons.isEmpty()) return super.getDisplayButton(inventoryEngine, player);

        if (this.buttons.size() == 1) return this.buttons.getFirst().button();

        String result = this.placeholder == null ? null : this.placeholder.render(Placeholder.empty(), player);

        for (SwitchCaseButton button : this.buttons) {

            String value = button.value();

            if (value.startsWith(">=")) {

                if (matches(result, value.substring(2), comparison -> comparison >= 0)) return button.button();

            } else if (value.startsWith("<=")) {

                if (matches(result, value.substring(2), comparison -> comparison <= 0)) return button.button();

            } else if (value.startsWith(">")) {

                if (matches(result, value.substring(1), comparison -> comparison > 0)) return button.button();

            } else if (value.startsWith("<")) {

                if (matches(result, value.substring(1), comparison -> comparison < 0)) return button.button();

            } else if (value.equals(result)) return button.button();
        }

        return super.getDisplayButton(inventoryEngine, player);
    }

    /**
     * Tests the parsed placeholder against a case value.
     * <p>
     * The placeholder can be anything at runtime: an unresolved {@code %placeholder%} when the
     * providing plugin is missing, an empty string, or a decimal such as a money balance. None of
     * those may throw, otherwise the whole inventory fails to render, so a side that is not a
     * number simply never matches.
     */
    private static boolean matches(String result, String value, IntPredicate predicate) {
        Double left = parseOrNull(result);
        Double right = parseOrNull(value);
        return left != null && right != null && predicate.test(Double.compare(left, right));
    }

    private static Double parseOrNull(String value) {
        try {
            return Double.parseDouble(value.trim().replace(",", "."));
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
