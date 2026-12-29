package dev.modmind.unbound_integration;

import dev.modmind.unbound_integration.enchant.EnchantRerollNetwork;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.function.Consumer;

final class GuideNetwork {
    static final int CHUNK = 64 * 1024, LIMIT = 64;
    enum Op { REFRESH, OPEN, TRACK, CLAIM }

    record Request(Op op, int version, UUID token, String node) implements CustomPacketPayload {
        Request {
            if (version < 1 || !(node.isEmpty() ? op != Op.CLAIM
                    : (op == Op.CLAIM || op == Op.TRACK) && GuideBook.stable(node)))
                throw new IllegalArgumentException("非法开拓操作");
        }
        static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID,"guide_action"));
        static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC = StreamCodec.of(
                (b,r) -> {
                    b.writeEnum(r.op);
                    b.writeVarInt(r.version);
                    b.writeUUID(r.token);
                    b.writeUtf(r.node,96);
                }, b -> new Request(b.readEnum(Op.class),b.readVarInt(),b.readUUID(),b.readUtf(96)));
        @Override public Type<Request> type() { return TYPE; }
        boolean matches(GuideModel.Snapshot state) {
            return state != null && version == state.version() && token.equals(state.token());
        }
    }

    record Part(UUID player, UUID batch, int index, int total, byte[] bytes) implements CustomPacketPayload {
        Part {
            if (total <= 0 || total > LIMIT || index < 0 || index >= total || bytes.length == 0
                    || bytes.length > CHUNK || index != total - 1 && bytes.length != CHUNK)
                throw new IllegalArgumentException("非法开拓分片");
        }
        static final Type<Part> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID,"guide_view"));
        static final StreamCodec<RegistryFriendlyByteBuf,Part> CODEC = StreamCodec.of(
                (b,p) -> {
                    b.writeUUID(p.player);
                    b.writeUUID(p.batch);
                    b.writeVarInt(p.index);
                    b.writeVarInt(p.total);
                    b.writeByteArray(p.bytes);
                }, b -> new Part(b.readUUID(),b.readUUID(),b.readVarInt(),b.readVarInt(),b.readByteArray(CHUNK)));
        @Override public Type<Part> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        var channel = event.registrar("journal.2");
        channel.playToServer(Request.TYPE,Request.CODEC,(r,c) -> {
            if (c.player() instanceof ServerPlayer p)
                GuideServer.get(p.server).action(p,r);
        });
        channel.playToClient(Part.TYPE,Part.CODEC,(part,c) -> ClientGuide.receive(c.player().getUUID(),part));
        EnchantRerollNetwork.registerOn(channel);
    }

    static void send(ServerPlayer player, GuideModel.Snapshot view) {
        split(view, p -> PacketDistributor.sendToPlayer(player,p));
    }

    static void split(GuideModel.Snapshot view, Consumer<Part> out) {
        byte[] bytes = GuideData.encode(view);
        if (bytes.length > CHUNK * LIMIT) throw new IllegalArgumentException("同步任务包超长");
        int total = (bytes.length + CHUNK - 1) / CHUNK;
        UUID batch = UUID.randomUUID();
        for (int i = 0; i < total; i++)
            out.accept(new Part(view.player(),batch,i,total,Arrays.copyOfRange(bytes, i*CHUNK, Math.min(bytes.length,(i+1)*CHUNK))));
    }

    static final class Receiver {
        private UUID batch;
        private int next, total;
        private ByteArrayOutputStream buffer;

        void clear() {
            batch = null;
            buffer = null;
        }

        GuideModel.Snapshot accept(UUID self, Part part) {
            if (!self.equals(part.player)) return null;
            if (part.index == 0) {
                batch = part.batch;
                next = 0;
                total = part.total;
                buffer = new ByteArrayOutputStream();
            }
            if (!part.batch.equals(batch) || part.total != total || part.index != next) {
                clear();
                return null;
            }
            buffer.writeBytes(part.bytes);
            if (++next != total) return null;
            byte[] bytes = buffer.toByteArray();
            clear();
            var view = GuideData.decode(bytes, GuideModel.Snapshot.class);
            return self.equals(view.player()) && view.version() > 0 && view.nodes().size() <= 2048
                    && view.chapters().size() <= 64 ? view : null;
        }
    }
}
