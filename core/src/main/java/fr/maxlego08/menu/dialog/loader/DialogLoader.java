package fr.maxlego08.menu.dialog.loader;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.click.ClickItemLoader;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.dialog.button.body.DialogCanvasBody;
import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.dialog.button.InputButton;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.dialog.option.DialogFallback;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.exception.InventoryButtonException;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.dialog.inventory.AbstractDialogInventory;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.registry.data.dialog.DialogBase;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.*;
import java.util.function.BiConsumer;

public class DialogLoader implements Loader<AbstractDialogInventory> {
    private final MenuPlugin menuPlugin;
    private final ZDialogManager manager;

    public DialogLoader(MenuPlugin menuPlugin, ZDialogManager manager) {
        this.menuPlugin = menuPlugin;
        this.manager = manager;
    }

    @Override
    public AbstractDialogInventory load(@NotNull LoadContext context) throws InventoryException {
        YamlConfiguration configuration = context.configuration();
        String path = context.path();
        File file = context.file();

        String name = configuration.getString("name", "");
        String externalTitle = configuration.getString("external-title", configuration.getString("external_title", ""));

        String typeString = configuration.getString("type", "NOTICE");
        DialogType dialogType;
        try {
            dialogType = DialogType.valueOf(typeString.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InventoryException("Invalid dialog type: " + typeString);
        }


        Optional<DialogInventoryTypeLoader<?>> dialogInventoryTypeLoader = CoreRegistries.dialogType(this.menuPlugin, dialogType);
        if (dialogInventoryTypeLoader.isEmpty()) {
            throw new InventoryException("No loader found for dialog type: " + dialogType);
        }
        AbstractDialogInventory dialogInventory = dialogInventoryTypeLoader.get().load(this.menuPlugin, file, configuration, name, externalTitle);

        boolean canCloseWithEscape = configuration.getBoolean("can-close-with-escape", true);
        dialogInventory.setCanCloseWithEscape(canCloseWithEscape);

        EscapeActionCheck.refreshOnEscape(configuration, dialogType).ifPresent(button -> Logger.info("The dialog " + file.getName() + " runs canvas-refresh in its "
                + button + " button, which Escape also runs: pressing Escape opens the dialog again. Put canvas-refresh on another button (a multi_action"
                + " button, or a canvas button with refresh: true)", Logger.LogType.WARNING));

        boolean pause = configuration.getBoolean("pause", false);
        dialogInventory.setPause(pause);

        String afterActionString = configuration.getString("after-action", configuration.getString("after_action","CLOSE"));
        ResolvableEnum<DialogBase.DialogAfterAction> afterAction = ResolvableEnum.auto(DialogBase.DialogAfterAction.class, afterActionString);
        if (afterAction.isDynamic() && !Resolvable.isExpression(afterActionString)) {
            throw new InventoryException("Invalid after action: " + afterActionString);
        }
        dialogInventory.setAfterActionResolvable(afterAction);
        if (configuration.isConfigurationSection("open-requirement")){
            try {
                Requirement openRequirement = this.loadRequirement(configuration, "open-requirement.", file);
                dialogInventory.setOpenRequirement(openRequirement);
            } catch (InventoryException e) {
                Logger.info("Failed to load open requirement: " + e.getMessage(), Logger.LogType.WARNING);
            }
        }
        dialogInventory.setOpenActions(this.menuPlugin.getButtonManager().loadActions(configuration, "open-actions", file));
        dialogInventory.setCloseActions(this.menuPlugin.getButtonManager().loadActions(configuration, "close-actions", file));
        dialogInventory.setOpenItem(ClickItemLoader.load((ZMenuPlugin) this.menuPlugin, configuration, file));
        try {
            dialogInventory.setSettings(MenuSettingsSupport.readFormSettings(configuration));
        } catch (IllegalArgumentException exception) {
            throw new InventoryException(exception.getMessage() + " in " + file.getAbsolutePath(), exception);
        }
        if (configuration.isConfigurationSection("inventory-replacement")) {
            ConfigurationSection inventorySection = configuration.getConfigurationSection("inventory-replacement");
            if (inventorySection != null) {
                InventoryReplacement inventoryReplacement = InventoryReplacement.deserialize(inventorySection);
                if (inventoryReplacement != null) {
                    dialogInventory.setInventoryReplacement(inventoryReplacement);
                } else {
                    Logger.info("The inventory-replacement of the dialog " + file.getName() + " has no name, it will be ignored.", Logger.LogType.WARNING);
                }
            }
        }
        if (configuration.isConfigurationSection("fallback-inventory")) {
            String fallbackName = configuration.getString("fallback-inventory.name", "");
            String fallbackPlugin = configuration.getString("fallback-inventory.plugin", InventoryReplacement.DEFAULT_PLUGIN);
            int fallbackPage = configuration.getInt("fallback-inventory.page", 1);
            DialogFallback dialogFallback = new DialogFallback(fallbackName, fallbackPlugin, fallbackPage);
            if (!dialogFallback.isValid()) {
                Logger.info("The fallback-inventory of the dialog " + file.getName() + " has no name, it will be ignored.", Logger.LogType.WARNING);
            } else {
                dialogInventory.setFallbackInventory(dialogFallback);
            }
        }

        List<BodyButton> bodyButtons = this.loadButtons(configuration, file, "body", BodyButton.class, null);
        dialogInventory.setBodyButtons(bodyButtons);

        if (!configuration.contains("after-action") && !configuration.contains("after_action") && !pause && bodyButtons.stream().anyMatch(body -> body instanceof DialogCanvasBody canvas && canvas.hasClickableElements())) {
            dialogInventory.setAfterAction("NONE");
        }

        List<InputButton> inputButtons = this.loadButtons(configuration, file, "inputs", InputButton.class, InputButton::setKey);
        dialogInventory.setInputButtons(inputButtons);

        dialogInventory.setFile(file);
        dialogInventory.setTargetPlayerNamePlaceholder(configuration.getString(path + "target-player-name-placeholder", configuration.getString(path + "target_player_name_placeholder", "%player_name%")));

        for (MenuOption option : this.menuPlugin.getInventoryManager().getRegistries().registry(Registries.MENU_OPTION)) {
            option.load(context, dialogInventory);
        }
        return dialogInventory;
    }

    /**
     * Loads buttons from the configuration
     */
    private <T extends Button> List<T> loadButtons(
            YamlConfiguration configuration,
            File file,
            String sectionKey,
            Class<T> buttonClass,
            BiConsumer<T, String> postProcess
    ) {
        List<T> buttons = new ArrayList<>();

        ConfigurationSection section = configuration.getConfigurationSection(sectionKey);

        if (section == null) {
            return buttons;
        }

        Loader<Button> loader = this.menuPlugin.getButtonManager()
                .getLoaderButton(this.menuPlugin, file, 54, new HashMap<>());

        for (String key : section.getKeys(false)) {
            String path = sectionKey + "." + key + ".";
            try {
                Button button = loader.load(ZLoadContext.of(this.menuPlugin, this.menuPlugin, file, configuration).at(path));
                T typedButton = this.getButtonType(button, buttonClass, path, file);

                if (postProcess != null) {
                    Button current = button.getMasterParentButton();
                    while (current != null) {
                        if (buttonClass.isInstance(current)) {
                            postProcess.accept(buttonClass.cast(current), key);
                        }
                        current = current.getElseButton();
                    }
                }

                buttons.add(typedButton);
            } catch (Exception exception) {
                Logger.info(exception.getMessage(), Logger.LogType.ERROR);
            }
        }
        return buttons;
    }

    protected Requirement loadRequirement(YamlConfiguration configuration, String path, File file) throws InventoryException {
        return this.menuPlugin.getButtonManager().loadRequirement(configuration, path, file);
    }

    @SuppressWarnings("unchecked")
    protected <T extends Button> T getButtonType(Button button, Class<T> verifClass, String path, File file) throws InventoryButtonException {
        if (verifClass.isInstance(button)) {
            if (button.getElseButton() != null){
                return this.getButtonType(button.getElseButton(), verifClass, path, file);
            }
            return (T) button;
        } else {
            throw new InventoryButtonException("The type " + button.getName() + " for the button " + path + " is not valid for this section" + file.getAbsolutePath());
        }
    }
}