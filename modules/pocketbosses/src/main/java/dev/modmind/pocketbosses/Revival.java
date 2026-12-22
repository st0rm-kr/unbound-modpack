package dev.modmind.pocketbosses;

import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import static dev.modmind.pocketbosses.PocketBossEntity.REVIVE_DURATION;

/** Shared animation curves keep the server's particle paths aligned with the client model. */
public final class Revival {
    public static final int BEAM_HEIGHT=8;
    public static final int LANDING_TICKS=10;
    public static final float HEIGHT=1.25f;
    private static final DustParticleOptions GOLD=new DustParticleOptions(Vec3.fromRGB24(0xFFD84D).toVector3f(),1.05f);

    private Revival() {}

    public static float progress(int remaining,float partialTick) {
        return Mth.clamp(1f-(remaining-partialTick)/REVIVE_DURATION,0f,1f);
    }

    public static float smooth(float t) {
        t=Mth.clamp(t,0f,1f);
        return t*t*(3-2*t);
    }

    public static float lift(float t) {
        float easeOut=1-(1-t)*(1-t);
        return HEIGHT*easeOut+.046f*Mth.sin(t*4*Mth.PI)*Mth.sin(t*Mth.PI);
    }

    static void spiral(ServerLevel level,PocketBossEntity pet,int left) {
        float t=progress(left,0);
        float angle=t*Mth.TWO_PI*2.75f;
        double radius=.36+.18*Mth.sin(t*Mth.PI);
        double dx=radius*Mth.cos(angle), dz=radius*Mth.sin(angle);
        double x=pet.getX(), y=pet.getY()+lift(t)+.16+.44*t, z=pet.getZ();
        level.sendParticles(GOLD,x+dx,y,z+dz,2,.02,.035,.02,0);
        if (left%2==0)
            level.sendParticles(ParticleTypes.END_ROD,x-dx,y,z-dz,0,0,1,0,.045);
        if (left%5==0)
            level.sendParticles(ParticleTypes.WAX_ON,x,y-.1,z,3,.26,.16,.26,.025);
        if (left%12==0)
            pet.playSound(SoundEvents.AMETHYST_BLOCK_CHIME,.42f,.75f+t);
    }

    static void burst(ServerLevel level,PocketBossEntity pet) {
        double x=pet.getX(), y=pet.getY()+HEIGHT+.4, z=pet.getZ();
        level.sendParticles(GOLD,x,y,z,44,.42,.4,.42,.04);
        level.sendParticles(ParticleTypes.END_ROD,x,y,z,24,.27,.3,.27,.13);
        level.sendParticles(ParticleTypes.HEART,x,y+.36,z,6,.32,.21,.32,.02);
        pet.playSound(SoundEvents.BEACON_ACTIVATE,1,1.25f);
    }
}
