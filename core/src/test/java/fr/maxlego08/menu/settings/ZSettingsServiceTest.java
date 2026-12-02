package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.registry.ZRegistryManager;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ZSettingsServiceTest {

    private static final SettingCategory GENERAL = SettingCategory.of("general", "General");
    private static final SettingCategory SECURITY = SettingCategory.builder("security").permission("server.admin").build();
    private static final Setting<Boolean> DEBUG = Setting.bool("enable-debug").category(GENERAL).defaultValue(false).build();
    private static final Setting<String> MAIN_MENU = Setting.text("main-menu").category(GENERAL).defaultValue("example").permission("menus.main").build();
    private static final Setting<Boolean> OP_COMMANDS = Setting.bool("op-commands").category(SECURITY).defaultValue(false).sensitive().build();
    private static final SettingsSchema SCHEMA = SettingsSchema.builder("zmenu").categories(GENERAL, SECURITY).settings(DEBUG, MAIN_MENU, OP_COMMANDS).build();

    @TempDir
    Path folder;

    private ZSettingsService service;

    @BeforeEach
    public void setUp() {
        ZSettingsTexts texts = new ZSettingsTexts(this.folder.resolve("settings-texts.yml").toFile(), Logger.getAnonymousLogger(), () -> "Other");
        this.service = new ZSettingsService(SettingsTestSupport.proxy(MenuPlugin.class, "zMenu", Set.of()), new ZRegistryManager(), texts);
    }

    private ZSettings settings() {
        return new ZSettings(ZMenuKeys.fileKey("zMenu", "zmenu"), SettingsTestSupport.plugin("zMenu"), SCHEMA,
                new SettingsFileStore(this.folder.resolve("config.yml").toFile(), null), new SettingsTestSupport.DirectRuntime());
    }

    @Test
    public void permissionIsThePluginAndTheSchema() {
        assertEquals("zmenu.settings.zmenu.zmenu", this.service.permission(this.settings()));
    }

    @Test
    public void theConsoleMayDoEverything() {
        ZSettings settings = this.settings();
        this.service.setSensitiveInGame(false);

        assertTrue(this.service.canView(SettingsTestSupport.console(), settings, SECURITY));
        assertTrue(this.service.canEdit(SettingsTestSupport.console(), settings, OP_COMMANDS));
    }

    @Test
    public void theBasePermissionGivesEveryCategoryAndACategoryPermissionOnlyItsOwn() {
        ZSettings settings = this.settings();
        Player admin = SettingsTestSupport.player("Admin", "zmenu.settings.zmenu.zmenu", "menus.main", "server.admin");
        Player helper = SettingsTestSupport.player("Helper", "zmenu.settings.zmenu.zmenu.general");
        Player nobody = SettingsTestSupport.player("Nobody");

        assertTrue(this.service.canView(admin, settings, GENERAL));
        assertTrue(this.service.canView(admin, settings, SECURITY));
        assertTrue(this.service.canView(helper, settings, GENERAL));
        assertFalse(this.service.canView(helper, settings, SECURITY));
        assertFalse(this.service.canView(helper, settings, null));
        assertFalse(this.service.canView(nobody, settings, GENERAL));

        assertTrue(this.service.canEdit(helper, settings, DEBUG));
        assertFalse(this.service.canEdit(helper, settings, MAIN_MENU), "the setting's own permission is needed too");
        assertTrue(this.service.canEdit(admin, settings, MAIN_MENU));
    }

    @Test
    public void aCategoryPermissionIsNeededInAddition() {
        Player withoutCategoryPermission = SettingsTestSupport.player("Admin", "zmenu.settings.zmenu.zmenu");

        assertFalse(this.service.canView(withoutCategoryPermission, this.settings(), SECURITY));
    }

    @Test
    public void sensitiveSettingsNeedThePermissionAndTheServerFlag() {
        ZSettings settings = this.settings();
        Player admin = SettingsTestSupport.player("Admin", "zmenu.settings.zmenu.zmenu", "server.admin", "zmenu.settings.zmenu.zmenu.sensitive");
        Player withoutSensitive = SettingsTestSupport.player("Admin", "zmenu.settings.zmenu.zmenu", "server.admin");

        this.service.setSensitiveInGame(false);
        assertFalse(this.service.canEdit(admin, settings, OP_COMMANDS));

        this.service.setSensitiveInGame(true);
        assertTrue(this.service.canEdit(admin, settings, OP_COMMANDS));
        assertFalse(this.service.canEdit(withoutSensitive, settings, OP_COMMANDS));
    }

    @Test
    public void foreignSettingsCannotBeEdited() {
        Setting<Boolean> foreign = Setting.bool("foreign").defaultValue(false).build();
        Player admin = SettingsTestSupport.player("Admin", "zmenu.settings.zmenu.zmenu");

        assertFalse(this.service.canEdit(admin, this.settings(), foreign));
    }
}
