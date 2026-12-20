package dev.modmind.unbound_mega;

import com.google.gson.*;
import dev.modmind.unbound_mega.core.state.GlobalMegaState;
import dev.modmind.unbound_mega.orbit.*;
import java.nio.file.*;
import java.util.*;
import static dev.modmind.unbound_mega.orbit.OrbitalJurisdiction.*;

public final class Wave5BChecks {
    private static void check(boolean condition,String label) {
        if (!condition) throw new AssertionError(label);
    }
    public static void main(String[] args) throws Exception {
        String earth="minecraft:overworld", mars="unbound:mars";
        check(hosts("earth_orbital_hub",earth,earth,false),"legacy earth hub");
        check(!hosts("earth_orbital_hub",mars,mars,true),"never borrow Earth");
        check(!hosts("mars_hub",mars,mars,false),"uncommissioned");
        check(!hosts("mars_hub",mars,earth,true) && hosts("mars_hub",mars,mars,true),"host binding");
        for (int here=0;here<=2;here++) for (int there=0;there<=2;there++) {
            check(allows(true,here,there)==(here>0),"local stage");
            check(allows(false,here,there)==(here==2 && there==2),"dual relay");
        }
        var state=new GlobalMegaState();
        state.charge(Integer.MAX_VALUE);
        check(state.capacitor()==500_000_000 && !state.draw(500_000_001),"capacitor limit");
        check(IonStrike.TIERS.equals(List.of(new IonStrike.Tier(8,5_000_000,80),new IonStrike.Tier(16,25_000_000,200),
                new IonStrike.Tier(24,100_000_000,500))),"ion tiers");
        for (var tier : IonStrike.TIERS) check(state.draw(tier.cost()),"charge");
        check(state.capacitor()==370_000_000,"strike debit");
        check(IonStrike.natural(true,false,false,1) && !IonStrike.natural(true,true,false,1)
                && !IonStrike.natural(true,false,true,1) && !IonStrike.natural(false,false,false,1)
                && !IonStrike.natural(true,false,false,-1),"preserve containers, machines, bedrock");
        int grace=0;
        for (int position=0;position<=180;position++) {
            boolean covered=Station.inside(position*position) || Station.inside((position-90)*(position-90))
                    || Station.inside((position-180)*(position-180));
            grace=AntigravNetwork.remaining(covered,grace);
            check(grace==61,"continuous overlapping flight");
        }
        for (int tick=60;tick>0;tick--) {
            grace=AntigravNetwork.remaining(false,grace);
            check(grace==tick,"three-second grace");
        }
        check(AntigravNetwork.remaining(false,grace)==0 && AntigravNetwork.remaining(true,grace)==61,"exit or reenter");
        check(!AntigravNetwork.stop(true,true) && !AntigravNetwork.stop(false,false) && AntigravNetwork.stop(true,false),"independent flight");
        check(Station.cropArea(24,-8,0) && Station.cropArea(0,12,24) && !Station.cropArea(24,0,1)
                && !Station.cropArea(0,-9,0) && !Station.cropArea(0,13,0),"crop volume");
        check(Station.inside(2304) && !Station.inside(2305),"explosion boundary");
        check(Station.repel(2304,-1) && !Station.repel(2304,1) && !Station.repel(5500,-1),"incoming only");
        check(Supply.aggregate(Supply.aggregate(10,27),64)==101 && Supply.aggregate(Long.MAX_VALUE,1)==Long.MAX_VALUE,"port aggregation");
        for (String path : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            String name=Path.of(path).getFileName().toString();
            check(!name.startsWith("appliedenergistics2-") && !name.startsWith("create-1.21"),"optional runtime: "+name);
        }
        for (String name : List.of("Caller","Station","Surface","GlobalSupplyNetwork","Supply"))
            Class.forName("dev.modmind.unbound_mega.orbit."+name,false,Wave5BChecks.class.getClassLoader()).getDeclaredMethods();
        verifyResources();
        Wave4BChecks.checkFonts();
        System.out.println("WAVE_5B_OK dual relay, ion, FE, flight, crops, shield, supply, seven fonts, eight recipes, no AE2/Create runtime");
    }
    private static JsonObject read(Path path) throws Exception { return JsonParser.parseString(Files.readString(path)).getAsJsonObject(); }
    private static void verifyResources() throws Exception {
        var assets=Path.of("src/main/resources/assets/unbound_mega");
        var data=Path.of("src/main/resources/data/unbound_mega");
        var icon=javax.imageio.ImageIO.read(assets.resolve("textures/item/orbital_caller.png").toFile());
        check(icon.getWidth()==16 && icon.getHeight()==16,"caller icon");
        var ids=new ArrayList<String>();
        for (var kind : Surface.Kind.values()) ids.add(kind.name().toLowerCase(Locale.ROOT));
        check(ids.size()==7,"seven stations");
        ids.add("orbital_caller");
        for (var id : ids) {
            boolean block=!id.equals("orbital_caller");
            for (var language : List.of("zh_cn","en_us")) check(read(assets.resolve("lang/"+language+".json")).has(
                    (block?"block.":"item.")+"unbound_mega."+id),language+" "+id);
            check(read(data.resolve("recipe/"+id+".json")).getAsJsonObject("result").get("id").getAsString().equals("unbound_mega:"+id),id);
            check(read(assets.resolve("models/item/"+id+".json")).has("parent"),id);
            if (!block) continue;
            check(read(data.resolve("loot_table/blocks/"+id+".json")).toString().contains("unbound_mega:"+id),id);
            check(read(assets.resolve("blockstates/"+id+".json")).has("variants"),id);
            var model=read(assets.resolve("models/block/"+id+".json"));
            check(model.getAsJsonArray("elements").size()>=6,id);
            for (var texture : model.getAsJsonObject("textures").entrySet()) check(Files.exists(assets.resolve("textures/"+
                    texture.getValue().getAsString().split(":")[1]+".png")),id+" texture");
        }
    }
}
