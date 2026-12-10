package fr.maxlego08.menu.dialog.canvas.pack;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PackVersionsTest {

    @Test
    void defaultsAreServerToNewest() {
        assertEquals(new PackVersions("26.2", PackFormat.newestKnownVersion()), PackVersions.resolve(null, null, "26.2"));
        assertEquals(new PackVersions("26.2", PackFormat.newestKnownVersion()), PackVersions.resolve(" Server ", "NEWEST", "26.2"));
        assertEquals(new PackVersions("26.2", PackFormat.newestKnownVersion()), PackVersions.resolve("", "", "26.2"));
    }

    @Test
    void explicitValues() {
        assertEquals(new PackVersions("1.21.11", "26.3"), PackVersions.resolve("1.21.11", "26.3", "26.2"));
    }

    @Test
    void minIsRaisedToDialogsAndMaxToMin() {
        assertEquals(new PackVersions("1.21.6", "26.1"), PackVersions.resolve("1.20.6", "26.1", "26.2"));
        assertEquals(new PackVersions("26.3", "26.3"), PackVersions.resolve("26.3", "26.1", "26.2"));
    }

    @Test
    void knownVersionsAndRange() {
        PackVersions versions = new PackVersions("26.2", "26.4");
        assertEquals(List.of("26.2", "26.3", "26.4"), versions.known());
        assertEquals(new PackFormat.Range(new PackFormat.Format(88, 0), new PackFormat.Format(104, 0)), versions.range(null));
        assertEquals(new PackFormat.Range(new PackFormat.Format(88, 1), new PackFormat.Format(104, 0)), versions.range(new PackFormat.Format(88, 1)));
        assertEquals(new PackFormat.Range(new PackFormat.Format(110, 0), new PackFormat.Format(110, 0)),
                new PackVersions("26.4", "26.4").range(new PackFormat.Format(110, 0)));
    }
}
