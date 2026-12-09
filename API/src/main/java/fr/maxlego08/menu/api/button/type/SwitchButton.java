package fr.maxlego08.menu.api.button.type;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.option.SwitchCaseButton;

import java.util.List;

/**
 * A button that renders one of several buttons depending on the value of a placeholder.
 */
public abstract class SwitchButton extends Button {

    /**
     * Returns the placeholder whose value selects the case.
     *
     * @return the placeholder
     */
    public abstract String getPlaceholder();

    /**
     * Returns the cases, each a value and the button shown for it.
     *
     * @return the cases
     */
    public abstract List<SwitchCaseButton> getButtons();

}
