package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The menus an item can open: the inventories, the dialogs and the Bedrock forms. An inventory, a dialog and a form may
 * have the same key, so a dialog is written {@code dialog/zmenu:shop} on its item and in commands, and a form
 * {@code bedrock/zmenu:shop}.
 */
public final class OpenItemMenus {

    private static final String DIALOG = "dialog/";
    private static final String BEDROCK = "bedrock/";

    private final Supplier<MenuPlugin> plugin;
    private final PendingUses pendingUses;

    /**
     * @param plugin      zMenu, only read once a menu is needed
     * @param pendingUses the menus being opened with an item
     */
    public OpenItemMenus(@NotNull Supplier<MenuPlugin> plugin, @NotNull PendingUses pendingUses) {
        this.plugin = plugin;
        this.pendingUses = pendingUses;
    }

    /**
     * @return what names a menu among the ones of every kind: its key, after its kind when it is not an inventory
     */
    static @NotNull String id(@NotNull Menu menu) {
        String key = menu.key().asString();
        return switch (menu) {
            case DialogInventory dialog -> DIALOG + key;
            case BedrockInventory<?, ?, ?> form -> BEDROCK + key;
            default -> key;
        };
    }

    private @Nullable DialogService dialogs() {
        return this.plugin.get().getDialogManager();
    }

    private @Nullable BedrockService forms() {
        return this.plugin.get().getBedrockManager();
    }

    /**
     * @return every loaded menu
     */
    @NotNull List<Menu> all() {
        List<Menu> menus = new ArrayList<>(this.plugin.get().getInventoryManager().getInventories());
        DialogService dialogs = this.dialogs();
        if (dialogs != null) menus.addAll(dialogs.getDialogs());
        BedrockService forms = this.forms();
        if (forms != null) menus.addAll(forms.getBedrockInventory());
        return menus;
    }

    /**
     * Opens a menu of any kind, with the use of the item it costs.
     */
    @NotNull OpenResult open(@NotNull MenuOpenRequest request, @NotNull PendingUse pendingUse) {
        OpenResult[] result = {OpenResult.FAILED};
        this.pendingUses.offerDuring(pendingUse, () -> result[0] = switch (request.menu()) {
            case DialogInventory dialog -> this.dialogs() == null ? OpenResult.FAILED : this.dialogs().open(request);
            case BedrockInventory<?, ?, ?> form -> this.forms() == null ? OpenResult.FAILED : this.forms().open(request);
            default -> this.plugin.get().getInventoryManager().open(request);
        });
        return result[0];
    }

    /**
     * Finds the menu named in a command or an action. A name alone is an inventory, else a dialog, else a form; one that
     * opens with an item is preferred.
     *
     * @param reference the name of an inventory, a dialog or a form, or {@code dialog/<name>} or {@code bedrock/<name>}
     */
    public @NotNull Optional<Menu> find(@NotNull String reference) {
        Optional<Menu> inventory = this.plugin.get().getInventoryManager().findInventory(reference);
        String lower = reference.toLowerCase(Locale.ROOT);
        if (inventory.isEmpty() && lower.startsWith(DIALOG)) return this.dialog(reference.substring(DIALOG.length()));
        if (inventory.isEmpty() && lower.startsWith(BEDROCK)) return this.form(reference.substring(BEDROCK.length()));
        List<Menu> found = Stream.of(inventory, this.dialog(reference), this.form(reference)).flatMap(Optional::stream).toList();
        return found.stream().filter(menu -> menu.openItem() != null).findFirst().or(() -> found.stream().findFirst());
    }

    private Optional<Menu> dialog(String name) {
        DialogService dialogs = this.dialogs();
        return dialogs == null ? Optional.empty() : dialogs.getDialog(name).map(Function.identity());
    }

    private Optional<Menu> form(String name) {
        BedrockService forms = this.forms();
        return forms == null ? Optional.empty() : forms.getBedrockInventory(name).map(Function.identity());
    }

    /**
     * @return the names {@link #find(String)} reads of the dialogs and the forms that open with an item, with their kind
     */
    public @NotNull List<String> formNames() {
        List<String> names = new ArrayList<>();
        DialogService dialogs = this.dialogs();
        if (dialogs != null) addNames(names, DIALOG, dialogs.getDialogNames(), this::dialog);
        BedrockService forms = this.forms();
        if (forms != null) addNames(names, BEDROCK, forms.getBedrockInventoryNames(), this::form);
        return names;
    }

    private static void addNames(List<String> names, String kind, Collection<String> references, Function<String, Optional<Menu>> menus) {
        for (String reference : references) {
            if (menus.apply(reference).filter(menu -> menu.openItem() != null).isEmpty()) continue;
            boolean own = reference.toLowerCase(Locale.ROOT).startsWith("zmenu:");
            names.add(kind + (own ? reference.substring("zmenu:".length()) : reference));
        }
    }
}
