package dev.modmind.unbound_mega.client.render;

import static java.lang.Math.*;

/** CPU-only atlas sampler. All output channels use NativeImage's ABGR byte order. */
public final class PlanetAtlas {
    public static final int WIDTH = 1024, HEIGHT = 512;
    public static final double PERIOD = 4800;
    public static double orbitalAngle(double ticks) { return (ticks % PERIOD) * (2 * PI / PERIOD); }
    public static double sunlight(double x, double y, double z, double angle) {
        return (x * sin(.34) - y * cos(.34)) * sin(angle) + z * cos(angle);
    }
    private static int hash(int x, int y) {
        int n = x * 1597334677 ^ y * 381201580;
        n = (n ^ n >>> 16) * 0x7feb352d;
        return n ^ n >>> 15;
    }
    private static double random(int x, int y) { return (hash(x,y) & 65535) / 32768.0 - 1; }
    private static double smooth(double x) { return x*x*(3-2*x); }
    private static double mix(double a, double b, double t) { return a + (b-a)*t; }
    private static double noise(double u, double v, int n) {
        double x = u*n, y = v*n;
        int i = (int)floor(x), j = (int)floor(y);
        double a = smooth(x-i), b = smooth(y-j);
        int left = floorMod(i,n), right = (left+1)%n;
        return mix(mix(random(left,j),random(right,j),a),mix(random(left,j+1),random(right,j+1),a),b);
    }
    private static int clamp8(double x) { return max(0,min(255,(int)x)); }
    public static int abgr(int rgb, double k, int alpha) {
        return alpha<<24 | clamp8((rgb&255)*k)<<16 | clamp8((rgb>>8&255)*k)<<8 | clamp8((rgb>>16&255)*k);
    }

    public record Pixel(int surface, int cloud, int night) {}
    public static Pixel sample(String preset, int x, int y) {
        double u = x/(double)WIDTH, v = y/(double)HEIGHT, lat = (v-.5)*PI;
        double warp = noise(u,v,16), detail = noise(u,v,128) + .45*noise(u,v,256);
        double field = noise(u+.018*warp,v,8) + .45*warp + .23*noise(u,v,32)
                + .14*noise(u,v,64) + .064*detail;
        double wisps = noise(u,v+.045*warp,24) + .46*noise(u,v+.02*warp,64) + .25*detail;
        double brightness = .97 + .08*detail + .1*field;
        int night = 0, clouds = 0;
        int base = switch (preset) {
            case "earth" -> {
                clouds = abgr(0xf1fcff,1,clamp8((wisps-.02)*245));
                if (abs(lat) > 1.24 + .09*field) yield 0xceefff;
                if (abs(lat) > .99 && abs(lat) < 1.11 + .04*warp)
                    night = abgr(0x3afcb6,1,clamp8(85+80*wisps));
                if (field < .13) yield field < -.26 ? 0x0a397c : field < .075 ? 0x0b65b2 : 0x21b6c4;
                if (field < .37 && random(x,y) > .79 && noise(u,v,48) > .12) night = abgr(0xffca73,1,245);
                yield field > .84 ? 0xccbe9c : abs(lat) < .49 && warp > .22 ? 0xc8a569 :
                        field > .48 ? 0x719150 : 0x387358;
            }
            case "moon", "mercury" -> {
                for (int n=12; n<=96; n*=2) {
                    double a = u*n, b = v*n/2;
                    int i=(int)a, j=(int)b;
                    double r = .21 + .13*random(i,j);
                    double d = hypot(a-i-.5+.12*random(j,i),b-j-.5+.12*random(i+7,j))/r;
                    if (d<1.17) brightness *= d<.87 ? .65+.27*(a-i) : 1.32;
                }
                yield preset.equals("moon") ? field<-.27 ? 0x797f96 : 0xbac0cc : field<0 ? 0x86604d : 0xc49771;
            }
            case "mars" -> abs(lat)>1.23+field*.12 ? 0xffeadc :
                    abs(lat-.12-.17*sin(u*2*PI)-.035*warp)<.052 && u>.18 && u<.6 ? 0x6f3024 :
                    field>.28 ? 0xe99864 : field<-.35 ? 0x933c27 : 0xc85c37;
            case "jupiter" -> {
                double eye=hypot((u-.5)*31,(lat+.35)*8);
                double bands=sin(35*lat+.5*field+.22*wisps)+.4*cos(82*lat+field);
                yield eye<.7 ? 0xba4924 : eye<1 ? 0xf17c49 : eye<1.2 ? 0xffdfaf :
                        bands>.65 ? 0xffefd1 : bands>-.18 ? 0xe6b489 : bands<-.8 ? 0x975036 : 0xc77d51;
            }
            case "sun_dyson" -> wisps>.72 ? 0xffffce : field>.25 ? 0xffdd58 : wisps<-.59 ? 0xff6423 : 0xffac2a;
            case "black_hole" -> 0x010104;
            case "mantle_drill" -> abs(field)<.09 ? 0xffd55a : abs(field)<.19 ? 0xff4211 : field>.4 ? 0x952324 : 0x40121e;
            default -> java.awt.Color.HSBtoRGB((preset.hashCode() & 1023)/1024f,.42f,(float)min(1,max(.25,.67+field*.22+wisps*.08)));
        };
        return new Pixel(abgr(base,brightness,255),clouds,night);
    }
}
