package fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContentPacketAccessTest {

    static final class LegacyList<T> extends ArrayList<T> {
    }

    record RecordShape(int containerId, int stateId, List<String> items, String carriedItem) {
    }

    static final class LegacyShape {

        private final int containerId;
        private final int stateId;
        private final LegacyList<String> items;
        private final String carriedItem;

        LegacyShape(int containerId, int stateId, LegacyList<String> items, String carriedItem) {
            this.containerId = containerId;
            this.stateId = stateId;
            this.items = items;
            this.carriedItem = carriedItem;
        }

        public int getContainerId() {
            return this.containerId;
        }

        public int getStateId() {
            return this.stateId;
        }

        public List<String> getItems() {
            return this.items;
        }

        public String getCarriedItem() {
            return this.carriedItem;
        }
    }

    static final class NoConstructorShape {

        NoConstructorShape(String only) {
        }

        public int containerId() {
            return 0;
        }

        public int stateId() {
            return 0;
        }

        public List<String> items() {
            return List.of();
        }

        public String carriedItem() {
            return "";
        }
    }

    record MissingAccessorShape(int containerId, int stateId, List<String> items) {
    }

    record FailingShape(int containerId, int stateId, List<String> items, String carriedItem) {

        @Override
        public int containerId() {
            throw new IllegalStateException("broken");
        }
    }

    private static <P> ContentPacketAccess<P, String> resolve(Class<P> type) {
        return ContentPacketAccess.resolve(type, String.class, LegacyList.class, items -> {
            LegacyList<String> list = new LegacyList<>();
            list.addAll(items);
            return list;
        });
    }

    @Test
    void readsAndBuildsTheRecordShapeOfSince1_21_5() {
        ContentPacketAccess<RecordShape, String> access = resolve(RecordShape.class);
        assertNotNull(access);
        assertEquals("List constructor", access.shape());

        RecordShape packet = new RecordShape(3, 7, List.of("a", "b"), "cursor");
        assertEquals(3, access.containerId(packet));
        assertEquals(7, access.stateId(packet));
        assertEquals(List.of("a", "b"), access.items(packet));
        assertEquals("cursor", access.carriedItem(packet));

        List<String> items = List.of("x");
        RecordShape built = access.create(4, 9, items, "c");
        assertEquals(new RecordShape(4, 9, items, "c"), built);
        assertSame(items, built.items());
    }

    @Test
    void readsAndBuildsTheClassShapeOf1_21_4WithItsOwnListType() {
        ContentPacketAccess<LegacyShape, String> access = resolve(LegacyShape.class);
        assertNotNull(access);
        assertEquals("LegacyList constructor", access.shape());

        LegacyList<String> list = new LegacyList<>();
        list.add("a");
        LegacyShape packet = new LegacyShape(1, 2, list, "cursor");
        assertEquals(1, access.containerId(packet));
        assertEquals(2, access.stateId(packet));
        assertEquals(List.of("a"), access.items(packet));
        assertEquals("cursor", access.carriedItem(packet));

        LegacyShape built = access.create(5, 6, List.of("x", "y"), "c");
        assertEquals(5, built.getContainerId());
        assertEquals(6, built.getStateId());
        assertInstanceOf(LegacyList.class, built.getItems());
        assertEquals(List.of("x", "y"), built.getItems());
        assertEquals("c", built.getCarriedItem());
    }

    @Test
    void aPacketWithoutOneOfTheAccessorsIsNotSupported() {
        assertNull(resolve(MissingAccessorShape.class));
    }

    @Test
    void aPacketWithoutAKnownConstructorIsNotSupported() {
        assertNull(resolve(NoConstructorShape.class));
    }

    @Test
    void anAccessorThatThrowsPassesItsExceptionOn() {
        ContentPacketAccess<FailingShape, String> access = resolve(FailingShape.class);
        assertNotNull(access);
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> access.containerId(new FailingShape(1, 1, List.of(), "c")));
        assertEquals("broken", exception.getMessage());
    }

    @Test
    void theServerPacketOf1_21_4IsFound() {
        ContentPacketAccess<?, ?> access = ContentPacketAccess.forServer();
        assertNotNull(access);
        assertEquals("NonNullList constructor", access.shape());
    }
}
