package dev.modmind.unbound_mega.client.render;

import dev.modmind.unbound_mega.machine.CosmosNetwork.ShuttleFlightPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import java.util.ArrayDeque;

@EventBusSubscriber(modid="unbound_mega",value=Dist.CLIENT)
public final class ShuttleFlightManager {
    private record Flight(ClientLevel level,long start,Vec3 from,Vec3 to,boolean direct) {}
    private static final ArrayDeque<Flight> flights=new ArrayDeque<>();
    static void clear() { flights.clear(); }
    static void receive(ShuttleFlightPayload packet) {
        var level=Minecraft.getInstance().level;
        if (level==null || packet.count()<=0) return;
        if (flights.size()>=96) flights.removeFirst();
        flights.addLast(new Flight(level,level.getGameTime(),Vec3.atCenterOf(packet.fromPos()).add(0,.36,0),
                Vec3.atCenterOf(packet.toPos()).add(0,.36,0),packet.fromPos().distSqr(packet.toPos())<=256*256));
    }
    private static Vec3 path(Flight flight,double fraction) {
        var delta=flight.to.subtract(flight.from);
        double length=delta.length();
        if (flight.direct) return flight.from.lerp(flight.to,fraction).add(0,4*fraction*(1-fraction)*(4+length*.22),0);
        boolean inbound=fraction>=.5;
        double travel=(inbound?1-fraction:fraction)*2;
        var bearing=new Vec3(delta.x,0,delta.z).normalize();
        return (inbound?flight.to:flight.from).add(bearing.scale((inbound?-1:1)*110*travel*travel)).add(0,62*travel*(2-travel),0);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES || ShaderPass.SHADOW.getAsBoolean()) return;
        var game=Minecraft.getInstance();
        flights.removeIf(flight -> flight.level!=game.level || flight.level.getGameTime()-flight.start>100);
        if (flights.isEmpty()) return;
        var buffers=game.renderBuffers().bufferSource();
        var pose=event.getPoseStack();
        pose.pushPose();
        var draw=new MachineRenderer.Draw(pose,buffers,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        for (var flight:flights) {
            double fraction=(flight.level.getGameTime()-flight.start+event.getPartialTick().getGameTimeDeltaPartialTick(false))/100.;
            fraction=Math.clamp(fraction,0,1);
            var point=path(flight,fraction);
            var offset=point.subtract(event.getCamera().getPosition());
            if (offset.lengthSqr()>320*320) continue;
            var delta=flight.to.subtract(flight.from);
            pose.pushPose();
            pose.translate(offset.x,offset.y,offset.z);
            draw.yaw(Math.atan2(-delta.x,-delta.z));
            float scale=!flight.direct?(float)Math.min(1,Math.abs(fraction-.5)*18):1;
            if (scale>.01f) {
                pose.scale(scale,scale,scale);
                draw.part("cargo_shuttle",0);
                if (fraction>.88) draw.glow(-1,.19f,1,0xc6aaffff);
            }
            pose.popPose();
            for (int index=1;index<=16;index++) {
                double previous=fraction-index*.003;
                if (previous<0 || !flight.direct && fraction>=.5 && previous<.5) break;
                var tail=path(flight,previous).subtract(event.getCamera().getPosition());
                pose.pushPose();
                pose.translate(tail.x,tail.y,tail.z);
                draw.glow(.15f,.14f-index*.007f,.13f,(210-index*12)<<24|0x57eeff);
                pose.popPose();
            }
        }
        pose.popPose();
        buffers.endBatch();
    }
}
