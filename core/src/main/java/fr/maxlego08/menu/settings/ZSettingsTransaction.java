package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.SettingResult;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsSnapshot;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

final class ZSettingsTransaction implements SettingsTransaction {

    private final ZSettings settings;
    private final SettingsSnapshot base;
    private SettingsSnapshot pending;

    ZSettingsTransaction(@NotNull ZSettings settings, @NotNull SettingsSnapshot base) {
        this.settings = settings;
        this.base = base;
        this.pending = base;
    }

    @Override
    public @NotNull Settings settings() {
        return this.settings;
    }

    @Override
    public @NotNull SettingsSnapshot base() {
        return this.base;
    }

    @Override
    public @NotNull SettingsSnapshot pending() {
        return this.pending;
    }

    @Override
    public @NotNull <T> SettingsTransaction set(@NotNull Setting<T> setting, @NotNull T value) {
        this.pending = this.pending.with(setting, value);
        return this;
    }

    @Override
    public @NotNull <T> SettingResult<T> setText(@NotNull Setting<T> setting, @NotNull String text) {
        SettingResult<T> result = setting.parse(text);
        if (result.isSuccess()) {
            this.set(setting, result.value());
        }
        return result;
    }

    @Override
    public @NotNull SettingsTransaction revert(@NotNull Setting<?> setting) {
        return this.restore(setting, this.base);
    }

    @Override
    public @NotNull SettingsTransaction reset(@NotNull Setting<?> setting) {
        return this.restore(setting, this.settings.schema().defaults());
    }

    private <T> SettingsTransaction restore(Setting<T> setting, SettingsSnapshot source) {
        return this.set(setting, source.get(setting));
    }

    @Override
    public @NotNull List<SettingChange<?>> changes() {
        return this.pending.changesSince(this.base);
    }

    @Override
    public @NotNull Map<Setting<?>, List<SettingMessage>> validate() {
        Map<Setting<?>, List<SettingMessage>> problems = new LinkedHashMap<>();
        for (SettingChange<?> change : this.changes()) {
            List<SettingMessage> found = validate(change);
            if (!found.isEmpty()) {
                problems.put(change.setting(), found);
            }
        }
        return problems;
    }

    private static <T> List<SettingMessage> validate(SettingChange<T> change) {
        return change.setting().validate(change.newValue()).problems();
    }

    @Override
    public @NotNull CompletableFuture<SettingsCommitResult> commit(@Nullable CommandSender actor) {
        return this.settings.commit(this, actor);
    }
}
