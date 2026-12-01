package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.dialog.click.DialogClicks;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Shows the pages of the settings editor as Paper dialogs. Each page starts a new click table for the player, so the
 * buttons of the pages shown before stop working, and each button works once.
 */
public final class PaperSettingsView implements SettingsPageView {

    private static final int WIDTH = 300;
    private static final int BODY_WIDTH = 400;
    private static final int BUTTON_WIDTH = 150;
    private static final long LIFETIME = TimeUnit.MINUTES.toMillis(30);
    private static final int MULTILINE_LINES = 6;

    private final DialogClicks clicks;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public PaperSettingsView(@NotNull DialogClicks clicks) {
        this.clicks = clicks;
    }

    @Override
    public void show(@NotNull Player player, @NotNull SettingsPage page) {
        this.clicks.open(player.getUniqueId(), () -> player.showDialog(this.dialog(player, page)));
    }

    private Dialog dialog(Player player, SettingsPage page) {
        List<DialogBody> body = new ArrayList<>();
        for (String line : page.body()) {
            body.add(DialogBody.plainMessage(this.text(line), BODY_WIDTH));
        }
        List<DialogInput> inputs = new ArrayList<>();
        for (SettingInput input : page.inputs()) {
            inputs.add(this.input(input));
        }
        DialogBase base = DialogBase.builder(this.text(page.title()))
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .body(body)
                .inputs(inputs)
                .build();
        List<ActionButton> buttons = new ArrayList<>();
        for (SettingsPage.Button button : page.buttons()) {
            buttons.add(this.button(player, button));
        }
        ActionButton exit = page.exit() == null ? null : this.button(player, page.exit());
        if (buttons.isEmpty() && exit != null) {
            buttons.add(exit);
            exit = null;
        }
        List<ActionButton> finalButtons = buttons;
        ActionButton finalExit = exit;
        return Dialog.create(builder -> builder.empty().base(base).type(DialogType.multiAction(finalButtons, finalExit, Math.max(1, page.columns()))));
    }

    private ActionButton button(Player player, SettingsPage.Button button) {
        return ActionButton.create(this.text(button.label()), button.tooltip() == null ? null : this.text(button.tooltip()), BUTTON_WIDTH,
                this.clicks.dialogAction(player.getUniqueId(), (clicker, response) -> button.action().run(clicker, values(response)), 1, LIFETIME));
    }

    private DialogInput input(SettingInput input) {
        Component label = this.text(input.label());
        if (input.tooltip() != null) {
            label = label.hoverEvent(HoverEvent.showText(this.text(input.tooltip())));
        }
        return switch (input) {
            case SettingInput.Bool bool -> DialogInput.bool(bool.key(), label, bool.initial(), "true", "false");
            case SettingInput.Slider slider -> DialogInput.numberRange(slider.key(), WIDTH, label, "options.generic_value",
                    slider.min(), slider.max(), slider.initial(), slider.step());
            case SettingInput.Choice choice -> {
                List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
                for (SettingInput.Option option : choice.choices()) {
                    entries.add(SingleOptionDialogInput.OptionEntry.create(option.id(), this.text(option.label()), option.selected()));
                }
                yield DialogInput.singleOption(choice.key(), WIDTH, entries, label, true);
            }
            case SettingInput.Text text -> DialogInput.text(text.key(), WIDTH, label, true, text.initial(), text.maxLength(),
                    text.multiline() ? TextDialogInput.MultilineOptions.create(MULTILINE_LINES, null) : null);
            default -> throw new IllegalArgumentException("Unknown input " + input);
        };
    }

    private Component text(String miniMessage) {
        return this.miniMessage.deserialize(miniMessage);
    }

    private static InputValues values(@Nullable DialogResponseView response) {
        if (response == null) {
            return InputValues.NONE;
        }
        return new InputValues() {
            @Override
            public @Nullable String text(@NotNull String key) {
                return response.getText(key);
            }

            @Override
            public @Nullable Boolean bool(@NotNull String key) {
                return response.getBoolean(key);
            }

            @Override
            public @Nullable Float number(@NotNull String key) {
                return response.getFloat(key);
            }
        };
    }
}
