package fr.maxlego08.menu.api.button.type;

import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.option.SwitchCaseButton;

import java.util.List;

public abstract class SwitchButton extends Button {

    public abstract String getPlaceholder();

    public abstract List<SwitchCaseButton> getButtons();

}
