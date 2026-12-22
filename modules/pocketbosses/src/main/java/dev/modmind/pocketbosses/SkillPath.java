package dev.modmind.pocketbosses;

import net.minecraft.world.phys.Vec3;

/** Locked world-space cast, or the same path relative to the VFX entity on the client. */
public record SkillPath(Vec3 origin, Vec3 end, Vec3 aim, Vec3 side) {
    public static final int TRAVEL = 12;
    public static final double RADIUS = 5;

    public static SkillPath of(Vec3 origin, Vec3 end, Vec3 aim) {
        Vec3 cross = aim.cross(new Vec3(0,1,0));
        return new SkillPath(origin,end,aim,cross.lengthSqr()<.001 ? new Vec3(1,0,0) : cross.normalize());
    }

    public Vec3 point(double t) { return origin.lerp(end,t); }
    public Vec3 volley(double t, double lane) {
        double arc = Math.sin(t*Math.PI);
        return point(t).add(side.scale(lane*2*arc)).add(0,.5*arc,0);
    }
    public Vec3 front(double t, double lane, boolean cone) {
        return point(t).add(side.scale(lane*(cone?t:.62))).add(0,cone?0:-.85,0);
    }
    public Vec3 storm(int ray) {
        return ray==0 ? end : end.add(Math.cos(ray*1.57)*2,0,Math.sin(ray*1.57)*2);
    }
    public Vec3 sweep(double t, double angle) {
        return origin.add(Math.cos(angle)*RADIUS*t,-.7+.35*Math.cos(angle*2),Math.sin(angle)*RADIUS*t);
    }
}
