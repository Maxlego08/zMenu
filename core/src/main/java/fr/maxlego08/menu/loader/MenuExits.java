package fr.maxlego08.menu.loader;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.type.SwitchButton;
import fr.maxlego08.menu.api.menu.option.SwitchCaseButton;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.button.buttons.PaginationButton;
import fr.maxlego08.menu.button.buttons.PaginationNextButton;
import fr.maxlego08.menu.button.buttons.PaginationPreviousButton;
import fr.maxlego08.menu.button.buttons.ZJumpButton;
import fr.maxlego08.menu.button.buttons.ZNextButton;
import fr.maxlego08.menu.button.buttons.ZNoneButton;
import fr.maxlego08.menu.button.buttons.ZPreviousButton;
import fr.maxlego08.menu.button.buttons.ZSwitchButton;
import fr.maxlego08.menu.requirement.actions.ActionBarAction;
import fr.maxlego08.menu.requirement.actions.BroadcastAction;
import fr.maxlego08.menu.requirement.actions.BroadcastMessageAction;
import fr.maxlego08.menu.requirement.actions.BroadcastSoundAction;
import fr.maxlego08.menu.requirement.actions.BroadcastTitleAction;
import fr.maxlego08.menu.requirement.actions.CurrencyDepositAction;
import fr.maxlego08.menu.requirement.actions.CurrencyWithdrawAction;
import fr.maxlego08.menu.requirement.actions.DataAction;
import fr.maxlego08.menu.requirement.actions.DiscordAction;
import fr.maxlego08.menu.requirement.actions.DiscordComponentAction;
import fr.maxlego08.menu.requirement.actions.ItemEditAction;
import fr.maxlego08.menu.requirement.actions.ItemGiveAction;
import fr.maxlego08.menu.requirement.actions.MessageAction;
import fr.maxlego08.menu.requirement.actions.MessageToAction;
import fr.maxlego08.menu.requirement.actions.RefreshAction;
import fr.maxlego08.menu.requirement.actions.RefreshInventoryAction;
import fr.maxlego08.menu.requirement.actions.RefreshSlotAction;
import fr.maxlego08.menu.requirement.actions.ResetPaginationAction;
import fr.maxlego08.menu.requirement.actions.SetItemAction;
import fr.maxlego08.menu.requirement.actions.SoundAction;
import fr.maxlego08.menu.requirement.actions.TakeItemAction;
import fr.maxlego08.menu.requirement.actions.TitleAction;
import fr.maxlego08.menu.requirement.actions.ToastAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Tells whether something in a menu can close it, for the warning of a {@code prevent-close} menu nothing closes. Only
 * the buttons and actions of zMenu known to keep the menu open count as such: a command, an addon's button or an
 * addon's action may close it in its own way.
 */
final class MenuExits {

    private static final Set<Class<?>> STAYING_BUTTONS = Set.of(ZNoneButton.class, ZNextButton.class, ZPreviousButton.class, ZJumpButton.class,
            PaginationButton.class, PaginationNextButton.class, PaginationPreviousButton.class, ZSwitchButton.class);
    private static final Set<Class<?>> STAYING_ACTIONS = Set.of(ActionBarAction.class, BroadcastAction.class, BroadcastMessageAction.class,
            BroadcastSoundAction.class, BroadcastTitleAction.class, CurrencyDepositAction.class, CurrencyWithdrawAction.class, DataAction.class,
            DiscordAction.class, DiscordComponentAction.class, ItemEditAction.class, ItemGiveAction.class, MessageAction.class, MessageToAction.class,
            RefreshAction.class, RefreshInventoryAction.class, RefreshSlotAction.class, ResetPaginationAction.class, SetItemAction.class,
            SoundAction.class, TakeItemAction.class, TitleAction.class, ToastAction.class);

    private MenuExits() {
    }

    static boolean canClose(@NotNull Collection<Button> buttons) {
        return buttons.stream().anyMatch(MenuExits::canClose);
    }

    private static boolean canClose(@Nullable Button button) {
        if (button == null) return false;
        if (button.closeInventory() || !STAYING_BUTTONS.contains(button.getClass()) || !button.getOptions().isEmpty()) return true;
        if (anyCloses(button.getActions()) || canClose(button.getElseButton()) || canClose(button.getViewRequirement())) return true;
        if (button.getClickRequirements().stream().anyMatch(MenuExits::canClose)) return true;
        return button instanceof SwitchButton switchButton && switchButton.getButtons().stream().map(SwitchCaseButton::button).anyMatch(MenuExits::canClose);
    }

    private static boolean canClose(@Nullable Requirement requirement) {
        if (requirement == null) return false;
        if (anyCloses(requirement.getSuccessActions()) || anyCloses(requirement.getDenyActions())) return true;
        for (Permissible permissible : requirement.getRequirements()) {
            if (anyCloses(permissible.getSuccessActions()) || anyCloses(permissible.getDenyActions())) return true;
        }
        return false;
    }

    private static boolean anyCloses(List<Action> actions) {
        return actions.stream().anyMatch(action -> !STAYING_ACTIONS.contains(action.getClass()));
    }
}
