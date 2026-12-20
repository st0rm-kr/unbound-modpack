package dev.modmind.unbound_equipment;

import dev.modmind.unbound_equipment.client.Displays;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.List;
import static dev.modmind.unbound_equipment.ModMindEntry.id;

public final class Network {
    public record Control(int flags) implements CustomPacketPayload {
        static final Type<Control> TYPE=new Type<>(id("control"));
        public Type<Control> type(){return TYPE;}
    }
    public record Scan(float gravity,boolean air,int oxygen,float heat,float acid,List<BlockPos> targets) implements CustomPacketPayload {
        static final Type<Scan> TYPE=new Type<>(id("scan"));
        public Type<Scan> type(){return TYPE;}
    }
    public record Adjust(int action, boolean offhand) implements CustomPacketPayload {
        static final Type<Adjust> TYPE=new Type<>(id("adjust_atmosphere"));
        public Type<Adjust> type(){return TYPE;}
    }
    static void register(RegisterPayloadHandlersEvent event){
        var r=event.registrar("2");
        r.playToServer(Adjust.TYPE,StreamCodec.composite(ByteBufCodecs.VAR_INT,Adjust::action,
            ByteBufCodecs.BOOL,Adjust::offhand,Adjust::new),
            (msg,ctx)->Regulator.apply((ServerPlayer)ctx.player(),msg));
        r.playToServer(Control.TYPE,StreamCodec.composite(ByteBufCodecs.VAR_INT,Control::flags,Control::new),
            (msg,ctx)->Systems.input((ServerPlayer)ctx.player(),msg.flags()));
        StreamCodec<RegistryFriendlyByteBuf,Scan> codec=StreamCodec.composite(
            ByteBufCodecs.FLOAT,Scan::gravity,ByteBufCodecs.BOOL,Scan::air,ByteBufCodecs.VAR_INT,Scan::oxygen,
            ByteBufCodecs.FLOAT,Scan::heat,ByteBufCodecs.FLOAT,Scan::acid,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(12)),Scan::targets,Scan::new);
        r.playToClient(Scan.TYPE,codec,(msg,ctx)->Displays.show(msg));
    }
}
