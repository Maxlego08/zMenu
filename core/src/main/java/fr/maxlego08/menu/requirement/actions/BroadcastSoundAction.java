package fr.maxlego08.menu.requirement.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.sound.SoundOption;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class BroadcastSoundAction extends Action {

    private final SoundOption soundOption;

    public BroadcastSoundAction(SoundOption soundOption) {
        this.soundOption = soundOption;
    }

    @Override
    protected void execute(@NonNull Player player, Button button, @NonNull InventoryEngine inventory, @NonNull Placeholders placeholders) {
        Bukkit.getOnlinePlayers().forEach(this.soundOption::play);
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "broadcast sound");
        this.soundOption.serialize(map);
    }
}
