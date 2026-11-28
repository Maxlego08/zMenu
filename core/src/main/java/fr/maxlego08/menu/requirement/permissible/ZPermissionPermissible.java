package fr.maxlego08.menu.requirement.permissible;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.type.PermissionPermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Implementation of the {@link PermissionPermissible} interface that checks player permissions
 * based on a specific permission node and an optional reverse flag.
 */
public class ZPermissionPermissible extends PermissionPermissible {

    private final boolean isReverse;
    private final TextTemplate permission;

    public ZPermissionPermissible(String permission, List<Action> denyActions, List<Action> successActions) {
        super(denyActions, successActions);
        String[] processedPermission = this.processPermission(permission);
        this.permission = TextService.text(processedPermission[0]);
        this.isReverse = Boolean.parseBoolean(processedPermission[1]);
    }

    /**
     * Constructs a ZPermissionPermissible with the specified permission node.
     *
     * @param permission The permission node to check.
     */
    public ZPermissionPermissible(String permission) {
        super(new ArrayList<>(), new ArrayList<>());
        String[] processedPermission = this.processPermission(permission);
        this.permission = TextService.text(processedPermission[0]);
        this.isReverse = Boolean.parseBoolean(processedPermission[1]);
    }

    private String[] processPermission(String permission) {
        boolean isReverse = permission != null && permission.startsWith("!");
        if (isReverse) permission = permission.substring(1);
        return new String[]{permission, String.valueOf(isReverse)};
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        return this.isReverse != player.hasPermission(TextService.render(this.permission, placeholders, player));
    }

    /**
     * Checks whether the ZPermissionPermissible instance is valid.
     *
     * @return {@code true} if the instance is valid, otherwise {@code false}.
     */
    @Override
    public boolean isValid() {
        if (this.permission == null) Logger.info("Permission is null !", Logger.LogType.WARNING);
        return this.permission != null;
    }

    /**
     * Gets the permission node associated with this permissible.
     *
     * @return The permission node.
     */
    @Override
    public @NonNull String getPermission() {
        return TextService.source(this.permission);
    }

    /**
     * Checks whether the permission check should be reversed.
     *
     * @return {@code true} if the permission check should be reversed, otherwise {@code false}.
     */
    @Override
    public boolean isReverse() {
        return this.isReverse;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "permission");
        map.put("permission", this.isReverse ? "!" + TextService.source(this.permission) : TextService.source(this.permission));
    }

}
