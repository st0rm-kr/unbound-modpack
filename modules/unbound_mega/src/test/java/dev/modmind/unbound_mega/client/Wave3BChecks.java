package dev.modmind.unbound_mega.client;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class Wave3BChecks {
    private static void check(boolean result,String message) {
        if(!result) throw new AssertionError(message);
    }
    public static void run() throws java.io.IOException {
        var zh=JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/unbound_mega/lang/zh_cn.json"))).getAsJsonObject();
        Map.of("solar_system","太阳系","thalassia_system","塔拉西亚星系","proxima_system","比邻星星系",
                "kepheus_system","刻甫斯星系","interrift","裂隙间域","interstellar","星际深空")
                .forEach((key,value)->check(value.equals(zh.get("dimension.unbound."+key).getAsString()),key));
        var client=Path.of("src/main/java/dev/modmind/unbound_mega/client");
        try(var paths=Files.walk(client)) {
            for(var path:paths.filter(p->p.toString().endsWith(".java")).toList()) {
                String source=Files.readString(path);
                check(source.indexOf(0x2039)<0&&source.indexOf(0x203A)<0,path.toString());
            }
        }
        check(MegaTerminalUi.formatFe(1_000_000).equals("1.0M"),"megafe");
        check(MegaTerminalUi.formatFe(50_000).equals("50.0k"),"kilofe");
        check(MegaTerminalUi.formatFe(999).equals("999"),"exact FE");
        String screen=Files.readString(client.resolve("HolotableScreen.java"));
        check(!screen.replaceAll("\\s+","").contains("need+\"/\"+function"),"duplicate drawer prose");
        System.out.println("Wave3BChecks passed");
    }
}
