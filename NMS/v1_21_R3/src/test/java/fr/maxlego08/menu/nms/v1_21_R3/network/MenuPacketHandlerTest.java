package fr.maxlego08.menu.nms.v1_21_R3.network;

import io.netty.channel.ChannelFuture;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuPacketHandlerTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private static final Player PLAYER_ENTITY = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> PLAYER;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "player";
                default -> throw new UnsupportedOperationException(method.getName());
            });

    private final List<OutgoingRewriter> rewriters = new CopyOnWriteArrayList<>();
    private final List<IncomingListener> incomingListeners = new CopyOnWriteArrayList<>();
    private final List<Throwable> failures = new ArrayList<>();
    private final MenuPacketHandler handler = new MenuPacketHandler(new EmbeddedChannel(), PLAYER_ENTITY, this.rewriters, this.incomingListeners,
            (hook, exception) -> this.failures.add(exception));
    private final EmbeddedChannel channel = new EmbeddedChannel(this.handler);

    @AfterEach
    void close() {
        this.channel.finishAndReleaseAll();
    }

    private record FakePacket(String name) implements Packet<ClientGamePacketListener> {

        @Override
        public PacketType<? extends Packet<ClientGamePacketListener>> type() {
            return null;
        }

        @Override
        public void handle(ClientGamePacketListener listener) {
        }
    }

    private record OtherPacket(String name) implements Packet<ClientGamePacketListener> {

        @Override
        public PacketType<? extends Packet<ClientGamePacketListener>> type() {
            return null;
        }

        @Override
        public void handle(ClientGamePacketListener listener) {
        }
    }

    @SafeVarargs
    private static ClientboundBundlePacket bundle(Packet<? super ClientGamePacketListener>... packets) {
        return new ClientboundBundlePacket(List.of(packets));
    }

    private static List<Packet<? super ClientGamePacketListener>> subPackets(Object bundle) {
        List<Packet<? super ClientGamePacketListener>> packets = new ArrayList<>();
        assertInstanceOf(ClientboundBundlePacket.class, bundle).subPackets().forEach(packets::add);
        return packets;
    }

    private ChannelFuture write(Object msg) {
        ChannelFuture future = this.channel.writeAndFlush(msg);
        this.channel.runPendingTasks();
        return future;
    }

    @Test
    void withoutRewritersEveryPacketGoesThroughUntouched() {
        FakePacket packet = new FakePacket("a");
        this.write(packet);
        assertSame(packet, this.channel.readOutbound());
    }

    @Test
    void aRewriterReplacesThePacket() {
        FakePacket replacement = new FakePacket("b");
        this.rewriters.add((uuid, packet) -> replacement);
        this.write(new FakePacket("a"));
        assertSame(replacement, this.channel.readOutbound());
    }

    @Test
    void aRewriterReturningNullDropsThePacketAndCompletesTheWrite() {
        this.rewriters.add((uuid, packet) -> null);
        ChannelFuture future = this.write(new FakePacket("a"));
        assertNull(this.channel.readOutbound());
        assertTrue(future.isSuccess());
    }

    @Test
    void rewritersRunInOrderAndReceiveThePlayer() {
        List<UUID> seen = new ArrayList<>();
        this.rewriters.add((uuid, packet) -> {
            seen.add(uuid);
            return new FakePacket(((FakePacket) packet).name() + "1");
        });
        this.rewriters.add((uuid, packet) -> new FakePacket(((FakePacket) packet).name() + "2"));
        this.write(new FakePacket("a"));
        assertEquals(new FakePacket("a12"), this.channel.readOutbound());
        assertEquals(List.of(PLAYER), seen);
    }

    @Test
    void discardRulesRunBeforeTheRewriters() {
        List<Packet<?>> seen = new ArrayList<>();
        this.rewriters.add((uuid, packet) -> {
            seen.add(packet);
            return packet;
        });
        this.handler.discardRules.add(FakePacket.class);
        ChannelFuture future = this.write(new FakePacket("a"));
        assertNull(this.channel.readOutbound());
        assertTrue(future.isSuccess());
        assertTrue(seen.isEmpty());
    }

    @Test
    void packetsSentByZMenuAreNeverRewritten() {
        this.rewriters.add((uuid, packet) -> null);
        FakePacket packet = new FakePacket("a");
        this.channel.writeAndFlush(packet, new ForceChannelPromise(this.channel));
        assertSame(packet, this.channel.readOutbound());
    }

    @Test
    void messagesThatAreNotPacketsGoThroughUntouched() {
        this.rewriters.add((uuid, packet) -> null);
        String message = "raw";
        this.write(message);
        assertSame(message, this.channel.readOutbound());
    }

    @Test
    void anUnchangedBundleIsSentAsItIs() {
        this.rewriters.add((uuid, packet) -> packet);
        ClientboundBundlePacket bundle = bundle(new FakePacket("a"), new FakePacket("b"));
        this.write(bundle);
        assertSame(bundle, this.channel.readOutbound());
    }

    @Test
    void aBundleIsRebuiltWithItsRewrittenAndKeptPacketsInOrder() {
        this.rewriters.add((uuid, packet) -> packet instanceof FakePacket fake && fake.name().equals("b") ? new FakePacket("B") : packet);
        this.handler.discardRules.add(OtherPacket.class);
        this.write(bundle(new FakePacket("a"), new OtherPacket("x"), new FakePacket("b"), new FakePacket("c")));
        assertEquals(List.of(new FakePacket("a"), new FakePacket("B"), new FakePacket("c")), subPackets(this.channel.readOutbound()));
    }

    @Test
    void aBundleWhoseEveryPacketIsDroppedIsNotSent() {
        this.rewriters.add((uuid, packet) -> null);
        ChannelFuture future = this.write(bundle(new FakePacket("a"), new FakePacket("b")));
        assertNull(this.channel.readOutbound());
        assertTrue(future.isSuccess());
    }

    @Test
    void aFailingRewriterIsReportedAndSkipped() {
        IllegalStateException failure = new IllegalStateException("boom");
        this.rewriters.add((uuid, packet) -> new FakePacket("first"));
        this.rewriters.add((uuid, packet) -> {
            throw failure;
        });
        this.rewriters.add((uuid, packet) -> new FakePacket(((FakePacket) packet).name() + "-third"));
        this.write(new FakePacket("a"));
        assertEquals(new FakePacket("first-third"), this.channel.readOutbound());
        assertEquals(List.of(failure), this.failures);
    }

    @Test
    void incomingListenersSeeThePacketAndThePlayerAndTheServerStillGetsIt() {
        List<Object> seen = new ArrayList<>();
        this.incomingListeners.add((player, packet) -> {
            seen.add(player);
            seen.add(packet);
        });
        FakePacket packet = new FakePacket("click");
        this.channel.writeInbound(packet);
        assertEquals(List.of(PLAYER_ENTITY, packet), seen);
        assertSame(packet, this.channel.readInbound());
    }

    @Test
    void aRewriterBuiltForAnotherPacketShapeIsReportedAndSkipped() {
        NoSuchMethodError failure = new NoSuchMethodError("ClientboundContainerSetContentPacket.items()");
        this.rewriters.add((uuid, packet) -> {
            throw failure;
        });
        this.write(new FakePacket("a"));
        assertEquals(new FakePacket("a"), this.channel.readOutbound());
        assertEquals(List.of(failure), this.failures);
    }

    @Test
    void aFailingIncomingListenerIsReportedAndThePacketStillReachesTheServer() {
        IllegalStateException failure = new IllegalStateException("boom");
        List<Packet<?>> seen = new ArrayList<>();
        this.incomingListeners.add((player, packet) -> {
            throw failure;
        });
        this.incomingListeners.add((player, packet) -> seen.add(packet));
        FakePacket packet = new FakePacket("click");
        this.channel.writeInbound(packet);
        assertEquals(List.of(failure), this.failures);
        assertEquals(List.of(packet), seen);
        assertSame(packet, this.channel.readInbound());
    }

    @Test
    void incomingListenersAreNotAskedAboutOutgoingPackets() {
        List<Packet<?>> seen = new ArrayList<>();
        this.incomingListeners.add((player, packet) -> seen.add(packet));
        this.write(new FakePacket("a"));
        assertTrue(seen.isEmpty());
    }

    @Test
    void rewritersAddedLaterApplyToTheNextPackets() {
        FakePacket first = new FakePacket("a");
        this.write(first);
        assertSame(first, this.channel.readOutbound());
        this.rewriters.add((uuid, packet) -> null);
        this.write(new FakePacket("b"));
        assertNull(this.channel.readOutbound());
    }
}
