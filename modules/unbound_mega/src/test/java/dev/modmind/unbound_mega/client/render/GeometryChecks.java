package dev.modmind.unbound_mega.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Proxy;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class GeometryChecks {
    public static void run() {
        int[] count={0};
        var sink=(VertexConsumer)Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class},(proxy,method,args)->{
                    if(method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy,method,args);
                    if(method.getName().equals("addVertex")) {
                        for(Object v:args) if(v instanceof Float f && !Float.isFinite(f)) throw new AssertionError("Invalid vertex");
                        count[0]++;
                    }
                    return proxy;
                });
        for(String type:new String[]{"dyson_ring","stellar_forge","orbital_hub","orbital_harvester","mantle_drill","wormhole_tap","ringworld"}) {
            var tag=new CompoundTag();
            tag.putString("type",type);
            tag.putDouble("bodyRadius",1500);
            tag.putDouble("x",2800);
            tag.putDouble("y",1150);
            tag.putLong("sails",256);
            tag.putLong("nodes",64);
            for(int stage:new int[]{1,3}) {
                tag.putInt("stage",stage);
                tag.putBoolean("dockable",stage==3);
                for(int distance:new int[]{130,3000}) {
                    int start=count[0];
                    new SpaceGeometry(sink,new Matrix4f().rotateX(.3f),123.5)
                            .station(tag,new Vec3(2800,1150,distance),224);
                    if(count[0]==start || (count[0]-start)%4!=0) throw new AssertionError(type);
                }
            }
        }
        System.out.println("ROUND6_GEOMETRY_OK 24 samples, "+count[0]+" finite vertices");
    }
}
