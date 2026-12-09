package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.ZMenuItemStack;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.key.Key;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.text.toast.ToastType;
import fr.robie.minimessageflow.Template;
import fr.maxlego08.menu.loader.actions.ToastLoader;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;
import java.util.Optional;

public class ToastAction extends Action {

    private final MenuPlugin plugin;
    private final TextTemplate material;
    private final String message;
    private final ToastType toastType;
    private final TextTemplate modelId;
    private final boolean glowing;
    private final transient Template messageTemplate;

    public ToastAction(MenuPlugin plugin, String material, String message, ToastType toastType, String modelId, boolean glowing) {
        this.plugin = plugin;
        this.material = TextService.text(material);
        this.message = message;
        this.toastType = toastType;
        this.modelId = TextService.text(modelId);
        this.glowing = glowing;
        this.messageTemplate = TextService.get().flow().compile(message);
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();

        String finalMaterial = TextService.render(this.material, placeholders, player);
        String finalModelParsed = TextService.render(this.modelId, placeholders, player);
        Object finalModel;
        try {
            finalModel = Integer.parseInt(finalModelParsed);
        } catch (NumberFormatException e) {
            try {
                finalModel = Double.parseDouble(finalModelParsed);
            } catch (NumberFormatException ex) {
                try {
                    finalModel = Float.parseFloat(finalModelParsed);
                } catch (NumberFormatException exc) {
                    finalModel = finalModelParsed;
                }
            }
        }
        if (finalMaterial.contains(":")) {
            String[] values = finalMaterial.split(":", 2);

            if (values.length == 2) {

                String key = values[0];
                String value = values[1];

                Key loaderKey = ZMenuKeys.tryParse(key);
                Optional<MaterialLoader> optional = loaderKey == null ? Optional.empty() : this.plugin.getInventoryManager().getRegistries().registry(Registries.MATERIAL_LOADER).get(loaderKey);
                if (optional.isPresent()) {
                    MaterialLoader loader = optional.get();
                    var itemStack = ZMenuItemStack.loadCustomItem(loader, player, "", value);
                    if (itemStack != null) {
                        finalMaterial = itemStack.getType().toString();
                        if (itemStack.hasItemMeta() && itemStack.getItemMeta().hasCustomModelData()) {
                            finalModel = itemStack.getItemMeta().getCustomModelData();
                        }
                    }
                }
            }
        }

        if (context.view().map(view -> view.setting(ZMenuSettings.TOAST))
                .orElseGet(() -> context.menu() == null ? Configuration.enableToast : context.menu().getEffectiveSettings().resolve(ZMenuSettings.TOAST))) {
            this.plugin.getToastHelper().showToast(finalMaterial, TextService.legacy(this.messageTemplate, placeholders, player), this.toastType, finalModel, this.glowing, player);
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "toast");
        if (!ToastLoader.DEFAULT_MESSAGE.equals(this.message)) map.put("message", this.message);
        if (!ToastLoader.DEFAULT_MATERIAL.equals(TextService.source(this.material))) map.put("material", TextService.source(this.material));
        if (!ToastLoader.DEFAULT_MODEL_ID.equals(TextService.source(this.modelId))) map.put("model-id", TextService.source(this.modelId));
        if (this.toastType != ToastType.CHALLENGE) map.put("toast-type", this.toastType.name());
        if (this.glowing) map.put("glowing", true);
    }
}
