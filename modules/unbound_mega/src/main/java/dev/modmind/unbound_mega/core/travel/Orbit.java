package dev.modmind.unbound_mega.core.travel;

import dev.modmind.unbound_mega_api.definition.SpaceAnchor;
import net.minecraft.world.phys.Vec3;

public final class Orbit {
    public static Vec3 anchor(Vec3 center, SpaceAnchor orbit, double ticks) {
        return center.add(orbit.orbitRadius(),0,0);
    }

    public static double radius(String type,double configured,double body,boolean mid) {
        return switch (type) {
            case "ringworld" -> body*2.55+240;
            case "dyson_ring" -> body*2.15+160;
            case "stellar_forge" -> body*1.95+180;
            case "mantle_drill" -> body*1.38+42;
            case "wormhole_tap" -> body*3.2+240;
            default -> Math.max(configured,body*1.48+56)+(mid ? 52 : 0);
        };
    }

    public static Vec3 position(String type,Vec3 center,double radius,double angle) {
        if (type.equals("stellar_forge")) {
            double y=Math.clamp(center.y+Math.min(1150,radius*.42),-1150,1150);
            double dy=y-center.y, horizontal=Math.sqrt(Math.max(0,radius*radius-dy*dy));
            return center.add(horizontal*Math.cos(angle),dy,horizontal*Math.sin(angle));
        }
        return type.equals("wormhole_tap") ? center.add(radius,90,-180)
                : center.add(radius*Math.cos(angle),0,radius*Math.sin(angle));
    }

    public static double angle(String id) {
        return Integer.toUnsignedLong(id.hashCode()*0x9e3779b9) * (2*Math.PI/4294967296.0);
    }

    public static Vec3 approach(Vec3 dock, Vec3 center) {
        Vec3 outward = dock.subtract(center).normalize();
        // A slight lateral offset frames the ring and keeps the pole in view.
        Vec3 side = Math.abs(outward.y) > .95 ? new Vec3(1,0,0) : outward.cross(new Vec3(0,1,0)).normalize();
        var point=dock.add(outward.scale(128)).add(side.scale(96));
        return new Vec3(point.x,Math.clamp(point.y,-1350,1350),point.z);
    }

    public static int swarm(long sails,long nodes) {
        double launched = Math.max(0L,sails) + (double)Math.max(0L,nodes);
        if (launched == 0) return 0;
        double t = Math.min(1,(launched-1)/8191);
        return 16+(int)Math.round(496*(.55*Math.log1p(t*8191)/Math.log(8192)+.45*t));
    }

    public static boolean within(Vec3 position, Vec3 anchor, double radius) {
        return position.distanceToSqr(anchor) <= radius * radius;
    }
}
