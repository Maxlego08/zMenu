package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.zcore.logger.Logger;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.zcore.utils.discord.DiscordConfigurationComponent;
import fr.maxlego08.menu.zcore.utils.discord.DiscordWebhookComponent;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class DiscordComponentAction extends ActionHelper {

    private final DiscordConfigurationComponent configuration;

    public DiscordComponentAction(DiscordConfigurationComponent configuration) {
        this.configuration = configuration;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        var scheduler = context.plugin().getScheduler();
        DiscordWebhookComponent discordWebhook = new DiscordWebhookComponent(this.configuration.webhookUrl());
        this.configuration.apply(text -> text == null ? null : player == null ? text : TextService.get().flow().formatText(text, placeholders.values(), player), discordWebhook);

        scheduler.runAsync(w -> {
            try {
                discordWebhook.execute();
            } catch (Exception exception) {
                if (Configuration.enableDebug) {
                    Logger.error(exception);
                }
            }
        });
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "discord component");
        map.put("webhook", this.configuration.webhookUrl());
        if (this.configuration.avatarUrl() != null) map.put("avatar-url", this.configuration.avatarUrl());
        if (this.configuration.username() != null) map.put("username", this.configuration.username());
        if (this.configuration.json() != null) map.put("component", this.configuration.json());
    }
}
