package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.button.Button;

/**
 * A case of a switch button: the button shown when the switch placeholder gives this value.
 *
 * @param value  the value of the placeholder
 * @param button the button shown for it
 */
public record SwitchCaseButton(String value, Button button) {

}
