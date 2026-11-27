package fr.maxlego08.menu.api.bedrock;

import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import fr.maxlego08.menu.api.menu.session.MenuHistory;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface BedrockService {

    BedrockInventory<?,?,?> loadBedrockInventory(Plugin plugin, String fileName) throws DialogException;

    Optional<BedrockInventory<?,?,?>> getBedrockInventory(String name);

    Optional<BedrockInventory<?,?,?>> getBedrockInventory(String pluginName, String fileName);

    Optional<BedrockInventory<?,?,?>> getBedrockInventory(Plugin plugin, String fileName);

    void deleteBedrockInventory(String name);

    void deleteBedrockInventory(Plugin plugin);

    void loadBedrockInventory();

    BedrockInventory<?,?,?> loadInventory(Plugin plugin, String fileName) throws DialogException, InventoryException;

    BedrockInventory<?,?,?> loadInventory(Plugin plugin, File file) throws DialogException, InventoryException;

    BedrockInventory<?,?,?> loadInventory(Plugin plugin, String fileName, Class<? extends BedrockInventory<?,?,?>> dialogClass) throws DialogException, InventoryException;

    BedrockInventory<?,?,?> loadInventory(Plugin plugin, File file, Class<? extends BedrockInventory<?,?,?>> dialogClass) throws DialogException, InventoryException;

    void openBedrockInventory(Player player, BedrockInventory<?,?,?> bedrockInventory);

    void openBedrockInventory(Player player, BedrockInventory<?,?,?> bedrockInventory, MenuHistory history);

    Collection<BedrockInventory<?,?,?>> getBedrockInventory();

    Set<String> getBedrockInventoryNames();

    void reloadBedrockInventory();

    boolean isBedrockPlayer(Player player);

    boolean isBedrockPlayer(String playerName);
}
