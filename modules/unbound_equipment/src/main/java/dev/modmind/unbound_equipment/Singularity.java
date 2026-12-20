package dev.modmind.unbound_equipment;

final class Singularity {
    static final int BLINK_TICKS=10, STRIKE_TICKS=4;
    static final double RADIUS=4.5;
    static float damage(float maxHealth){
        return Math.max(120f,maxHealth*0.15f);
    }
    static boolean inWave(double distanceSquared){
        return distanceSquared<=RADIUS*RADIUS;
    }
}
