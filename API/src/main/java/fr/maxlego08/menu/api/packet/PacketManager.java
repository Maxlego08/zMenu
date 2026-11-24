package fr.maxlego08.menu.api.packet;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public interface PacketManager {

    void onLoad();

    void onEnable();

    default boolean isReady() {
        return true;
    }

    void onPostEnable();

    void onDisable();

    void editInventoryTitleName(@NotNull Player player, @NotNull Component title);

    void editInventoryTitleName(@NotNull Player player, @NotNull String title);
}
