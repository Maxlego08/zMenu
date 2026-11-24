package fr.maxlego08.menu.zcore.utils.commands;

import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.common.utils.ZUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.Locale;

public abstract class Arguments extends ZUtils {

    protected String[] args;
    protected int parentCount = 0;

    protected String argAsString(int index) {
        try {
            return this.args[index + this.parentCount];
        } catch (Exception e) {
            return null;
        }
    }

    protected String argAsString(int index, String defaultValue) {
        try {
            return this.args[index + this.parentCount];
        } catch (Exception e) {
            return defaultValue;
        }
    }


    protected boolean argAsBoolean(int index) {
        return Boolean.parseBoolean(this.argAsString(index));
    }

    protected boolean argAsBoolean(int index, boolean defaultValue) {
        try {
            return Boolean.parseBoolean(this.argAsString(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected int argAsInteger(int index) {
        return Integer.parseInt(this.argAsString(index));
    }

    protected int argAsInteger(int index, int defaultValue) {
        try {
            return Integer.parseInt(this.argAsString(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected long argAsLong(int index) {
        return Long.parseLong(this.argAsString(index));
    }

    protected long argAsLong(int index, long defaultValue) {
        try {
            return Long.parseLong(this.argAsString(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected double argAsDouble(int index, double defaultValue) {
        try {
            return Double.parseDouble(this.argAsString(index).replace(",", "."));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected double argAsDouble(int index) {
        return Double.parseDouble(this.argAsString(index).replace(",", "."));
    }

    protected Player argAsPlayer(int index) {
        return Bukkit.getPlayer(this.argAsString(index));
    }

    protected Player argAsPlayer(int index, Player defaultValue) {
        try {
            return Bukkit.getPlayer(this.argAsString(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected OfflinePlayer argAsOfflinePlayer(int index) {
        return OfflinePlayerCache.get(this.argAsString(index));
    }

    protected OfflinePlayer argAsOfflinePlayer(int index, OfflinePlayer defaultValue) {
        try {
            return OfflinePlayerCache.get(this.argAsString(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected Location argAsLocation(int index) {
        return this.changeStringLocationToLocationEye(this.argAsString(index));
    }

    protected Location argAsLocation(int index, Location defaultValue) {
        try {
            return this.changeStringLocationToLocationEye(this.argAsString(index));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected EntityType argAsEntityType(int index) {
        return EntityType.valueOf(this.argAsString(index).toUpperCase(Locale.ROOT));
    }

    protected EntityType argAsEntityType(int index, EntityType defaultValue) {
        try {
            return EntityType.valueOf(this.argAsString(index).toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    protected World argAsWorld(int index) {
        try {
            return Bukkit.getWorld(this.argAsString(index));
        } catch (Exception e) {
            return null;
        }
    }

    protected World argAsWorld(int index, World world) {
        try {
            return Bukkit.getWorld(this.argAsString(index));
        } catch (Exception e) {
            return world;
        }
    }
}
