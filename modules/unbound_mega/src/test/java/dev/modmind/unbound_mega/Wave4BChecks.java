package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.client.CargoLayout;
import dev.modmind.unbound_mega.client.render.Windshield;
import dev.modmind.unbound_mega.core.travel.TravelNetwork.Transit;
import dev.modmind.unbound_mega.compat.unbound.UnboundTransitOverlay;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.network.FriendlyByteBuf;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class Wave4BChecks {
    private static void check(boolean ok,String message) {
        if(!ok) throw new AssertionError(message);
    }
    static void run() throws Exception {
        checkFonts();
        dev.modmind.unbound_mega.compat.unbound.NativeSpaceChecks.run();
        dev.modmind.unbound_mega.client.render.GeometryChecks.run();
        var nativeHooks=Files.readString(Path.of("src/main/resources/unbound_mega.mixins.json"));
        for(String hook:new String[]{"ShipTargetsMixin","SpaceZoomMixin","SystemMapMixin","SpaceEyeMixin"})
            check(nativeHooks.contains(hook),"native space hook "+hook);
        for (String item : new String[]{"zero_g_starfruit","corona_pepper","mantle_truffle","void_frostberry"}) {
            var assets=Path.of("src/main/resources/assets/unbound_mega");
            var image=javax.imageio.ImageIO.read(assets.resolve("textures/item/"+item+".png").toFile());
            check(image.getWidth()==16 && image.getHeight()==16 && image.getColorModel().hasAlpha(),item);
            check(Files.readString(assets.resolve("models/item/"+item+".json")).contains("unbound_mega:item/"+item),item);
            for (String lang : new String[]{"zh_cn","en_us"})
                check(Files.readString(assets.resolve("lang/"+lang+".json")).contains("item.unbound_mega."+item),lang+" "+item);
        }
        System.out.println("WAVE_5A_OK Native hook registration and four bilingual 16x16 ingredient assets");
        for(int dir=-3;dir<=3;dir++) {
            var packet=dir==0?Transit.NONE:new Transit(dir,5_000_000_000L,"地球 · 轨道中枢","太阳系",Math.abs(dir)==3?"泊位对接":"轨道转运");
            var buf=new FriendlyByteBuf(Unpooled.buffer());
            try {
                Transit.CODEC.encode(buf,packet);
                check(packet.equals(Transit.CODEC.decode(buf)) && !buf.isReadable(),"transit codec "+dir);
            } finally { buf.release(); }
        }
        check(UnboundTransitOverlay.opacity(0,1)==0 && UnboundTransitOverlay.opacity(1,-1)==0,"cancel or future");
        check(UnboundTransitOverlay.opacity(-1,96)==1 && UnboundTransitOverlay.opacity(-2,0)==1,"arrival continuity");
        check(UnboundTransitOverlay.opacity(2,16)==0 && UnboundTransitOverlay.opacity(-3,44)==0,"fade out");
        int layouts=0;
        for(var resolution:new int[][]{{320,240},{854,480},{1280,720},{1366,768},{1920,1080},{2560,1440},{3440,1440},{3840,2160}}) {
            for(int gui=1;resolution[0]/gui>=320 && resolution[1]/gui>=240;gui++) {
                float width=resolution[0]/(float)gui,height=resolution[1]/(float)gui;
                float scale=Math.min(width/1920,height/1080);
                var grid=CargoLayout.at(scale,Math.round((width-1920*scale)/2),Math.round((height-1080*scale)/2));
                layouts++;
                for(int i=0;i<63;i++) {
                    int x=grid.x(i),y=grid.y(i);
                    check(x>=0 && x+16<=width && y>=0 && y+16<=height,"slot bounds "+i+" scale "+scale);
                    check(grid.contains(x,y,x,y) && grid.contains(x,y,x+15.99,y+15.99),"item hit");
                    for(int j=0;j<i;j++) {
                        check(Math.abs(grid.x(j)-x)>=grid.pitch() || Math.abs(grid.y(j)-y)>=grid.pitch(),"cell overlap");
                        check(!grid.contains(x,y,grid.x(j)+8,grid.y(j)+8),"ambiguous hit");
                    }
                }
            }
        }
        var matrix=new Matrix4f().perspective((float)Math.PI/2,16f/9,.1f,128);
        var center=Windshield.project(matrix.transform(new Vector4f(0,0,-10000,1)),1920,1080);
        check(center.visible() && center.x()==960 && center.y()==540,"far station");
        for(int z:new int[]{-1,0,1}) for(int sign:new int[]{-1,1}) {
            var p=Windshield.project(matrix.transform(new Vector4f(10*sign,2,z,1)),1920,1080);
            check(!p.visible() && p.dx()*sign>0 && p.dy()<0 && p.x()>=31 && p.x()<=1889,"edge direction");
            check(Math.abs(Math.hypot(p.dx(),p.dy())-1)<.0001,"unit vector");
        }
        var rear=Windshield.project(new Vector4f(0,0,1,-1),1920,1080);
        check(!rear.visible() && rear.y()==1044 && rear.dy()==1,"directly behind");
        var root=Path.of("src/main/java/dev/modmind/unbound_mega");
        for(String screen:new String[]{"MachineScreen","HolotableScreen","TargetScreen"})
            check(Files.readString(root.resolve("client/"+screen+".java")).contains("new UnboundLiveUi()"),screen);
        var resources=Path.of("src/main/resources");
        check(Files.readString(resources.resolve("META-INF/neoforge.mods.toml")).contains("unbound_mega.mixins.json")
                && Files.readString(resources.resolve("unbound_mega.mixins.json")).contains("SlotPosition"),"slot accessor registration");
        System.out.println("WAVE_4B_OK 7 transit packets, "+layouts+" layouts x 63 slots, projection and UI wiring");
    }

    static void checkFonts() throws Exception {
        var forbidden=java.util.Set.of(0x2194,0x25A0,0x25CB,0x25CF,0x26A0,0x2705,0x2713,0x3010,0x3011,0x7AE3,0x7EBD);
        var glyphs=new java.util.TreeSet<Integer>();
        for(String folder:new String[]{"src/main/java","src/main/resources/assets/unbound_mega/lang"}) {
            try(var files=Files.walk(Path.of(folder))) {
                for(var file:files.filter(p->p.toString().endsWith(".java")||p.toString().endsWith(".json")).toList()) {
                    var source=Files.readString(file);
                    source.codePoints().filter(forbidden::contains).forEach(cp->{
                        throw new AssertionError(file+" unsupported U+"+Integer.toHexString(cp));
                    });
                    source.codePoints().filter(cp->cp>127).forEach(glyphs::add);
                }
            }
        }
        var fonts=new java.util.HashMap<String,java.util.BitSet>();
        try(var jar=new java.util.zip.ZipFile("../../mods/unbound-neoforge-1.21.1-0.18.2.jar");
            var pack=new java.util.zip.ZipInputStream(jar.getInputStream(jar.getEntry("META-INF/jarjar/unbound_pack.jar")))) {
            for(var e=pack.getNextEntry();e!=null;e=pack.getNextEntry()) {
                if(e.getName().matches("assets/unbound/fonts/.*[.]ttf"))
                    fonts.put(Path.of(e.getName()).getFileName().toString(),
                            coverage(java.nio.ByteBuffer.wrap(pack.readAllBytes())));
            }
        }
        check(fonts.size()==7,"Unbound font set");
        for(String face:new String[]{"title","text","strong","label","display"}) {
            var latin=fonts.get(face+".ttf");
            var missing=glyphs.stream().filter(cp->!latin.get(cp)
                    && !(fonts.get("han.ttf").get(cp) && fonts.get("han_bold.ttf").get(cp))).toList();
            check(missing.isEmpty(),face+" missing glyphs "+missing);
        }
        System.out.println("WAVE_4C_FONT_OK "+glyphs.size()+" non-ASCII glyphs, 11 forbidden code points checked");
    }

    // Unbound 0.18.2 strips font names. Read its shared Unicode BMP cmap (format 4) directly.
    private static java.util.BitSet coverage(java.nio.ByteBuffer font) {
        for(int i=0;i<font.getChar(4);i++) {
            int record=12+16*i;
            if(font.getInt(record)!=0x636d6170) continue; // cmap
            int cmap=font.getInt(record+8);
            int table=cmap+font.getInt(cmap+8);
            check(font.getChar(cmap+4)==0 && font.getChar(table)==4,"unexpected font cmap");
            int stride=font.getChar(table+6);
            var result=new java.util.BitSet();
            for(int end=table+14;end<table+14+stride;end+=2) {
                int start=end+stride+2, delta=start+stride, range=delta+stride;
                int first=font.getChar(start), offset=font.getChar(range);
                for(int cp=first;cp<=font.getChar(end);cp++) {
                    int glyph=offset==0?cp:font.getChar(range+offset+2*(cp-first));
                    if((offset==0 || glyph!=0) && (glyph+font.getShort(delta)&0xffff)!=0) result.set(cp);
                }
            }
            return result;
        }
        throw new AssertionError("missing cmap");
    }
}
