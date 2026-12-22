package dev.modmind.pocketbosses;

/** The contact phase always uses SkillPath.TRAVEL. These durations include the afterglow. */
public record VfxProfile(int duration, int core, int glow, int shadow) {
    public static VfxProfile of(Signature s) {
        return switch (s) {
            case ENDER_DRAGON -> new VfxProfile(32,0xffddff,0xed66ff,0x7222d8);
            case WITHER -> new VfxProfile(28,0xe5ffff,0x50ebff,0x152833);
            case WARDEN -> new VfxProfile(30,0xcaffff,0x21ffe9,0x125575);
            case ELDER_GUARDIAN -> new VfxProfile(32,0xfff3af,0x61ffed,0xff7029);
            case IGNIS -> new VfxProfile(29,0xffffad,0xffad25,0xe3360e);
            case NETHERITE_MONSTROSITY -> new VfxProfile(32,0xffda46,0xff5312,0x38222e);
            case ENDER_GUARDIAN -> new VfxProfile(34,0xffbaff,0xbe42ff,0x271043);
            case THE_HARBINGER -> new VfxProfile(28,0xffe8cf,0xff273e,0xb10424);
            case THE_LEVIATHAN -> new VfxProfile(36,0x8af7ff,0xf072ff,0x37259a);
            case ANCIENT_REMNANT -> new VfxProfile(32,0xffe8a3,0x4fffe0,0xbb7333);
            case MALEDICTUS -> new VfxProfile(30,0xe7ffef,0x42ffd5,0x09798c);
            case SCYLLA -> new VfxProfile(34,0xeaffff,0x45faff,0x10799e);
            case NIGHT_LICH -> new VfxProfile(30,0xeaffff,0x67dfff,0x3469cf);
            case GAUNTLET -> new VfxProfile(32,0xffe24b,0xff6614,0x332635);
            case OBSIDILITH -> new VfxProfile(36,0xfac9ff,0xce52ff,0x201539);
            case VOID_BLOSSOM -> new VfxProfile(36,0xffddf6,0xff65be,0x531448);
            case FROSTMAW -> new VfxProfile(30,0xf5ffff,0x91edff,0x468fdb);
            case FERROUS_WROUGHTNAUT -> new VfxProfile(28,0xfff5b4,0xffa02b,0xa33a1a);
            case UMVUTHI -> new VfxProfile(36,0xffffce,0xffd435,0xff8f0e);
            case YETI -> new VfxProfile(32,0xf0ffff,0x8deaff,0x277abc);
            case UNDERWORLD_KNIGHT -> new VfxProfile(30,0xc5ffff,0x12dfff,0x1447cd);
            case INFERNAL_DRAGON -> new VfxProfile(32,0xfff475,0xff790d,0xbf2110);
            case SANDWORM -> new VfxProfile(34,0xffebac,0xf4b34f,0x995428);
            case KRAKEN -> new VfxProfile(36,0x83ffff,0x28e0f8,0x17183e);
            case NAGA -> new VfxProfile(32,0xe0ff74,0x5dfa45,0x21863f);
            case TWILIGHT_LICH -> new VfxProfile(30,0xe6ffbd,0x66ff61,0x117942);
            case MINOSHROOM -> new VfxProfile(30,0xffefbd,0xffc14d,0xc32629);
            case HYDRA -> new VfxProfile(30,0xffed66,0xff6d10,0xa81a11);
            case KNIGHT_PHANTOM -> new VfxProfile(34,0xddfff4,0x74ffbd,0x1e826c);
            case UR_GHAST -> new VfxProfile(32,0xffc262,0xff3533,0x9c0928);
            case ALPHA_YETI -> new VfxProfile(32,0xf6ffff,0x9ceaff,0x3f89d9);
            case SNOW_QUEEN -> new VfxProfile(36,0xffffff,0x70f6ff,0x9874ff);
        };
    }

    public double opacity(double age) {
        return ease(age/3) * ease((duration-age)/9);
    }
    public static double ease(double t) {
        t = Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }
}
