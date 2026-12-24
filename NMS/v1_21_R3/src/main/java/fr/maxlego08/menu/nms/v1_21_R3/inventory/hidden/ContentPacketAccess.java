package fr.maxlego08.menu.nms.v1_21_R3.inventory.hidden;

import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.function.Function;

/**
 * Reads and builds the full content packet of a window, whose shape changed in 1.21.5: a class with getters and a
 * {@code NonNullList} constructor before, a record with a {@code List} constructor since. The NMS module is compiled
 * against 1.21.4 only, so both shapes are looked up once, at startup, with method handles.
 *
 * @param <P> the packet type
 * @param <I> the item type
 */
public final class ContentPacketAccess<P, I> {

    private final String shape;
    private final MethodHandle containerId;
    private final MethodHandle stateId;
    private final MethodHandle items;
    private final MethodHandle carriedItem;
    private final MethodHandle constructor;
    private final Function<List<I>, ? extends List<I>> constructorList;

    private ContentPacketAccess(String shape, MethodHandle containerId, MethodHandle stateId, MethodHandle items, MethodHandle carriedItem,
                                MethodHandle constructor, Function<List<I>, ? extends List<I>> constructorList) {
        this.shape = shape;
        this.containerId = containerId.asType(MethodType.methodType(int.class, Object.class));
        this.stateId = stateId.asType(MethodType.methodType(int.class, Object.class));
        this.items = items.asType(MethodType.methodType(List.class, Object.class));
        this.carriedItem = carriedItem.asType(MethodType.methodType(Object.class, Object.class));
        this.constructor = constructor.asType(MethodType.methodType(Object.class, int.class, int.class, List.class, Object.class));
        this.constructorList = constructorList;
    }

    /**
     * @return the access to {@link ClientboundContainerSetContentPacket} of the running server, or null when it has
     * neither shape
     */
    public static @Nullable ContentPacketAccess<ClientboundContainerSetContentPacket, ItemStack> forServer() {
        return resolve(ClientboundContainerSetContentPacket.class, ItemStack.class, NonNullList.class, items -> {
            NonNullList<ItemStack> list = NonNullList.withSize(items.size(), ItemStack.EMPTY);
            for (int index = 0; index < items.size(); index++) list.set(index, items.get(index));
            return list;
        });
    }

    /**
     * @param legacyListType the list type of the constructor before 1.21.5
     * @param toLegacyList   builds that list from the items, for that constructor
     * @return the access, or null when the packet has neither shape
     */
    static <P, I> @Nullable ContentPacketAccess<P, I> resolve(@NotNull Class<P> packetType, @NotNull Class<I> itemType, @NotNull Class<?> legacyListType,
                                                              @NotNull Function<List<I>, ? extends List<I>> toLegacyList) {
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        MethodHandle containerId = findGetter(lookup, packetType, int.class, "containerId", "getContainerId");
        MethodHandle stateId = findGetter(lookup, packetType, int.class, "stateId", "getStateId");
        MethodHandle items = findGetter(lookup, packetType, List.class, "items", "getItems");
        MethodHandle carriedItem = findGetter(lookup, packetType, itemType, "carriedItem", "getCarriedItem");
        if (containerId == null || stateId == null || items == null || carriedItem == null) return null;

        MethodHandle constructor = findConstructor(lookup, packetType, List.class, itemType);
        if (constructor != null) {
            return new ContentPacketAccess<>("List constructor", containerId, stateId, items, carriedItem, constructor, Function.identity());
        }
        constructor = findConstructor(lookup, packetType, legacyListType, itemType);
        if (constructor != null) {
            return new ContentPacketAccess<>(legacyListType.getSimpleName() + " constructor", containerId, stateId, items, carriedItem, constructor, toLegacyList);
        }
        return null;
    }

    private static @Nullable MethodHandle findGetter(MethodHandles.Lookup lookup, Class<?> owner, Class<?> returnType, String... names) {
        for (String name : names) {
            try {
                return lookup.findVirtual(owner, name, MethodType.methodType(returnType));
            } catch (NoSuchMethodException | IllegalAccessException ignored) {
            }
        }
        return null;
    }

    private static @Nullable MethodHandle findConstructor(MethodHandles.Lookup lookup, Class<?> owner, Class<?> listType, Class<?> itemType) {
        try {
            return lookup.findConstructor(owner, MethodType.methodType(void.class, int.class, int.class, listType, itemType));
        } catch (NoSuchMethodException | IllegalAccessException exception) {
            return null;
        }
    }

    /**
     * @return which constructor was found, for the logs
     */
    @NotNull String shape() {
        return this.shape;
    }

    public int containerId(@NotNull P packet) {
        try {
            return (int) this.containerId.invokeExact((Object) packet);
        } catch (Throwable throwable) {
            throw rethrow(throwable);
        }
    }

    public int stateId(@NotNull P packet) {
        try {
            return (int) this.stateId.invokeExact((Object) packet);
        } catch (Throwable throwable) {
            throw rethrow(throwable);
        }
    }

    @SuppressWarnings("unchecked")
    public @NotNull List<I> items(@NotNull P packet) {
        try {
            return (List<I>) this.items.invokeExact((Object) packet);
        } catch (Throwable throwable) {
            throw rethrow(throwable);
        }
    }

    @SuppressWarnings("unchecked")
    public @NotNull I carriedItem(@NotNull P packet) {
        try {
            return (I) this.carriedItem.invokeExact((Object) packet);
        } catch (Throwable throwable) {
            throw rethrow(throwable);
        }
    }

    @SuppressWarnings("unchecked")
    public @NotNull P create(int containerId, int stateId, @NotNull List<I> items, @NotNull I carriedItem) {
        List<I> list = this.constructorList.apply(items);
        try {
            return (P) this.constructor.invokeExact(containerId, stateId, (List<?>) list, (Object) carriedItem);
        } catch (Throwable throwable) {
            throw rethrow(throwable);
        }
    }

    private static RuntimeException rethrow(Throwable throwable) {
        if (throwable instanceof RuntimeException runtimeException) return runtimeException;
        if (throwable instanceof Error error) throw error;
        return new IllegalStateException(throwable);
    }
}
