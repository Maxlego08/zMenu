package fr.maxlego08.menu.dialog.canvas.vanilla;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.maxlego08.menu.dialog.canvas.pack.PackFormat;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VanillaAssetsPackFormatTest {

    private static Optional<PackFormat.Format> read(String json) {
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        return VanillaAssets.packFormat(object);
    }

    @Test
    void readsMajorAndMinor() {
        assertEquals(Optional.of(new PackFormat.Format(97, 1)),
                read("{\"pack_version\":{\"resource_major\":97,\"resource_minor\":1,\"data_major\":121,\"data_minor\":0}}"));
    }

    @Test
    void readsOldForms() {
        assertEquals(Optional.of(new PackFormat.Format(63, 0)), read("{\"pack_version\":{\"resource_major\":63}}"));
        assertEquals(Optional.of(new PackFormat.Format(46, 0)), read("{\"pack_version\":46}"));
    }

    @Test
    void missingOrBrokenIsEmpty() {
        assertEquals(Optional.empty(), read("{}"));
        assertEquals(Optional.empty(), read("{\"pack_version\":{\"resource\":\"x\"}}"));
        assertEquals(Optional.empty(), read("{\"pack_version\":{\"resource_major\":\"x\"}}"));
    }
}
