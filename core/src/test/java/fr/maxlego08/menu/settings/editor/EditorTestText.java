package fr.maxlego08.menu.settings.editor;

import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Plain text views of rendered pages and inputs, for assertions.
 */
final class EditorTestText {

    private EditorTestText() {
    }

    static String plain(Component component) {
        return component == null ? null : SettingsPage.plain(component);
    }

    static List<String> plain(List<Component> components) {
        return components.stream().map(EditorTestText::plain).toList();
    }

    static String describe(SettingInput input) {
        return switch (input) {
            case SettingInput.Bool bool -> "bool " + bool.key() + " [" + plain(bool.label()) + "] " + bool.initial();
            case SettingInput.Slider slider -> "slider " + slider.key() + " [" + plain(slider.label()) + "] " + slider.min() + ".." + slider.max()
                    + "/" + slider.step() + " = " + slider.initial();
            case SettingInput.Choice choice -> "choice " + choice.key() + " [" + plain(choice.label()) + "] " + choice.choices().stream()
                    .map(option -> option.id() + "=" + plain(option.label()) + (option.selected() ? "*" : "")).collect(Collectors.joining(", "));
            case SettingInput.Text text -> "text " + text.key() + " [" + plain(text.label()) + "] '" + text.initial() + "' " + text.maxLength()
                    + (text.multiline() ? " multiline" : "");
            default -> input.toString();
        };
    }
}
