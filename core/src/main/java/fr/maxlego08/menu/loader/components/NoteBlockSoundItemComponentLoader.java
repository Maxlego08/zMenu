package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.NoteBlockSoundComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class NoteBlockSoundItemComponentLoader extends ItemComponentLoader {

    public NoteBlockSoundItemComponentLoader(){
        super("note-block-sound");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        ResolvableNamespacedKey resolvableNamespacedKey = ResolvableNamespacedKey.autoOrNull(configuration.getString(path));
        if (resolvableNamespacedKey == null) return null;
        return new NoteBlockSoundComponent(resolvableNamespacedKey);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        Key noteBlockSound = itemStack.getData(DataComponentTypes.NOTE_BLOCK_SOUND);
        if (noteBlockSound == null) return null;
        NamespacedKey key = NamespacedKey.fromString(noteBlockSound.asString());
        return key == null ? null : new NoteBlockSoundComponent(ResolvableNamespacedKey.of(key));
    }
}
