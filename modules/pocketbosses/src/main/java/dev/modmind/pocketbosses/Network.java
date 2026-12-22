package dev.modmind.pocketbosses;

import java.util.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import dev.modmind.pocketbosses.api.PetSkillSlot;

public final class Network {
    public record CastUltimatePayload() implements CustomPacketPayload {
        static final Type<CastUltimatePayload> TYPE=new Type<>(ModMindEntry.id("cast"));
        public Type<CastUltimatePayload> type() { return TYPE; }
    }
    public record Choice(String action) implements CustomPacketPayload {
        static final Type<Choice> TYPE=new Type<>(ModMindEntry.id("choice"));
        public Type<Choice> type() { return TYPE; }
    }
    public record Book(List<BossDefinition> roster,PlayerCodexData data) implements CustomPacketPayload {
        static final Type<Book> TYPE=new Type<>(ModMindEntry.id("book"));
        static final Codec<Book> CODEC=RecordCodecBuilder.create(b -> b.group(
            BossDefinition.CODEC.listOf().fieldOf("roster").forGetter(Book::roster),
            PlayerCodexData.CODEC.fieldOf("codex").forGetter(Book::data)).apply(b,Book::new));
        public Type<Book> type() { return TYPE; }
    }
    public static Book clientBook=new Book(List.of(),new PlayerCodexData());
    static void castUltimate(ServerPlayer owner) {
        var data=PlayerCodexData.of(owner);
        var pet=following(owner,data,24);
        if (data.cosmeticsOnly || pet==null || pet.cooldown()>0) {
            owner.displayClientMessage(Component.translatable("msg.pocketbosses."+(data.cosmeticsOnly?"cosmetic":
                pet==null?"missing":"cooldown"),pet==null?0:(pet.cooldown()+19)/20),true);
        } else Skills.use(pet,owner,PetSkillSlot.ULTIMATE_PRIMARY);
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        var registrar=e.registrar("1");
        registrar.playToServer(CastUltimatePayload.TYPE,StreamCodec.unit(new CastUltimatePayload()),
            (payload,ctx) -> castUltimate((ServerPlayer)ctx.player()));
        registrar.playToServer(Choice.TYPE,ByteBufCodecs.stringUtf8(256).map(Choice::new,Choice::action),(payload,ctx) -> {
            ServerPlayer owner=(ServerPlayer)ctx.player();
            var data=PlayerCodexData.of(owner);
            if (payload.action.equals("toggle")) data.cosmeticsOnly=!data.cosmeticsOnly;
            else {
                var id=ResourceLocation.tryParse(payload.action);
                if (id==null || !data.unlockedBosses.contains(id) || !BossRegistry.active().containsKey(id)) return;
                data.preferredPrimaryBoss=id;
                data.preferredPet=null;
            }
            sync(owner);
        });
        registrar.playToClient(Book.TYPE,ByteBufCodecs.fromCodecWithRegistries(Book.CODEC),
            (payload,ctx) -> clientBook=payload);
    }
    public static void sync(ServerPlayer p) {
        if (p.isFakePlayer() || p.connection==null || !p.connection.hasChannel(Book.TYPE)) return;
        PacketDistributor.sendToPlayer(p,new Book(List.copyOf(BossRegistry.active().values()),PlayerCodexData.of(p)));
    }
    public static PocketBossEntity following(Player p,PlayerCodexData data,int range) {
        return p.level().getEntitiesOfClass(PocketBossEntity.class,p.getBoundingBox().inflate(range),
            e -> e.isAwake() && e.isAlive() && e.isOwnedBy(p) && !e.isInSittingPose() && !e.isOrderedToSit() &&
            e.distanceToSqr(p)<=range*range && (p.level().isClientSide || BossRegistry.active().containsKey(e.bossId())))
            .stream().min(Comparator.<PocketBossEntity>comparingInt(pet -> pet.getUUID().equals(data.preferredPet)?0:
                pet.bossId().equals(data.preferredPrimaryBoss)?1:2).thenComparingDouble(p::distanceToSqr)
                .thenComparing(PocketBossEntity::getUUID)).orElse(null);
    }
}
