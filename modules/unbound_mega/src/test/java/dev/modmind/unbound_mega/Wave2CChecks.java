package dev.modmind.unbound_mega;

import com.google.gson.JsonParser;
import dev.modmind.unbound_mega.machine.TerminalLayout;
import dev.modmind.unbound_mega_api.definition.OrbitRole;
import dev.modmind.unbound_mega_api.compat.TargetKind;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

final class Wave2CChecks {
    private static void check(boolean condition,String message) {
        if (!condition) throw new AssertionError(message);
    }
    static void run() throws Exception {
        for(int i=0;i<63;i++) {
            int x=TerminalLayout.x(i),y=TerminalLayout.y(i);
            check(x>=1 && x+17<=TerminalLayout.PANEL && x+17<=TerminalLayout.WIDTH &&
                    y>=26 && y+17<=TerminalLayout.HEIGHT && (i<27?y+17<=88:y>=114),"Slot bounds "+i);
            for(int j=0;j<i;j++) check(Math.abs(x-TerminalLayout.x(j))>=18 ||
                    Math.abs(y-TerminalLayout.y(j))>=18,"Overlap "+i+"/"+j);
        }
        var root=Path.of("src/main/java/dev/modmind/unbound_mega");
        var required=new TreeSet<>(List.of("stage need done building online offline grid sails nodes mapped unknown locked overview focus focused first confirm commission hub projects channels pads channel ready standby cargo needle board empty notice finished match bind apply SUPPLY DEMAND send receive blocks full low working fleet pool siphon idle input output STAR PLANET GAS_GIANT MOON EXOPLANET VENT_DOMAIN RIFT_DOMAIN LOW_ORBIT MID_ORBIT EQUATORIAL_DYSON POLAR_FORGE MANTLE_PIERCE RIFT_SIPHON dyson_ring stellar_forge orbital_hub orbital_harvester mantle_drill wormhole_tap".split(" ")));
        for(var role:OrbitRole.values()) required.add(role.name());
        for(var kind:TargetKind.values()) required.add(kind.name());
        var literal=Pattern.compile("tr\\(\"([a-zA-Z_]+)\"\\)");
        try(var paths=Files.walk(root)) {
            for(var path:paths.filter(p->p.toString().endsWith(".java")).toList()) {
                var source=Files.readString(path);
                if (!path.startsWith(root.resolve("compat/unbound")) && !path.startsWith(root.resolve("mixin")))
                    check(!source.contains("me.moltea."+"unbound."),path.toString());
                if (path.startsWith(root.resolve("client"))) {
                    var match=literal.matcher(source);
                    while(match.find()) required.add(match.group(1));
                }
            }
        }
        for(String screen:List.of("HolotableScreen","MachineScreen","TargetScreen")) {
            var source=Files.readString(root.resolve("client/"+screen+".java"));
            check(source.contains("MegaTerminalUi") && !source.contains("Button.builder"),screen);
            check(Class.forName("dev.modmind.unbound_mega.client."+screen,false,Wave2CChecks.class.getClassLoader())!=null,screen);
        }
        for(String locale:List.of("zh_cn","en_us")) {
            var lang=JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/unbound_mega/lang/"+locale+".json"))).getAsJsonObject();
            for(String key:required) {
                var value=lang.get("terminal.unbound_mega."+key);
                check(value!=null && !value.getAsString().isBlank(),locale+" "+key);
            }
        }
        System.out.println("WAVE_2C_OK 63 slots, "+required.size()+" bilingual keys, 3 screens, compatibility boundary");
    }
}