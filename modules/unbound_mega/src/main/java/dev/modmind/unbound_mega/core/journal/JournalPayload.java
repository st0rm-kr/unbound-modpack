package dev.modmind.unbound_mega.core.journal;

import dev.modmind.unbound_mega.ModMindEntry;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** One bounded clientbound packet. No command, inventory or write path exists on this channel. */
public record JournalPayload(MegaJournalSnapshot snapshot) implements CustomPacketPayload {
    public static final Type<JournalPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "journal_snapshot"));
    public static final StreamCodec<FriendlyByteBuf, JournalPayload> CODEC = StreamCodec.of(JournalPayload::write, JournalPayload::read);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> JournalCache.accept(payload.snapshot()));
    }

    @Override public Type<JournalPayload> type() { return TYPE; }

    private static void write(FriendlyByteBuf out, JournalPayload payload) {
        out.writeVarInt(payload.snapshot.entries().size());
        for (var e : payload.snapshot.entries()) {
            out.writeResourceLocation(e.id());
            out.writeUtf(e.category(), 160);
            out.writeVarInt(e.order());
            out.writeResourceLocation(e.icon());
            out.writeUtf(e.titleKey(), 165);
            out.writeUtf(e.summaryKey(), 160);
            out.writeUtf(e.mechanicsKey(), 160);
            out.writeUtf(e.accessKey(), 160);
            out.writeBoolean(e.unlocked());
            out.writeVarInt(e.currentStage());
            out.writeVarInt(e.totalStages());
            out.writeVarInt(e.missing().size());
            for (var material : e.missing()) {
                out.writeResourceLocation(material.item());
                out.writeVarLong(material.count());
            }
            out.writeVarInt(e.contributors().size());
            for (var c : e.contributors()) {
                out.writeUtf(c.name(), 32);
                out.writeVarLong(c.score());
            }
        }
    }

    private static int size(FriendlyByteBuf in, int max) {
        int size = in.readVarInt();
        if (size < 0 || size > max) throw new IllegalArgumentException("Invalid journal list length " + size);
        return size;
    }

    private static JournalPayload read(FriendlyByteBuf in) {
        int count = size(in, 488);
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            var id = ResourceLocation.parse(in.readUtf(160));
            String category = in.readUtf(160);
            int order = in.readVarInt();
            var icon = ResourceLocation.parse(in.readUtf(160));
            String title = in.readUtf(165);
            String summary = in.readUtf(160);
            String mechanics = in.readUtf(160);
            String access = in.readUtf(160);
            boolean unlocked = in.readBoolean();
            int stage = size(in, 1024);
            int total = size(in, 1024);
            List<Material> missing = new ArrayList<>();
            for (int j = size(in, 128); j > 0; j--) {
                missing.add(new Material(ResourceLocation.parse(in.readUtf(160)), in.readVarLong()));
            }
            List<Contributor> top = new ArrayList<>();
            for (int j = size(in, 5); j > 0; j--) top.add(new Contributor(in.readUtf(32), in.readVarLong()));
            entries.add(new Entry(id, category, order, icon, title, summary, mechanics, access, unlocked, stage, total, missing, top));
        }
        return new JournalPayload(new MegaJournalSnapshot(entries));
    }
}
