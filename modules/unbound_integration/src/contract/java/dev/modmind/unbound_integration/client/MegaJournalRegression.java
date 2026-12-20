package dev.modmind.unbound_integration.client;

import com.google.gson.JsonParser;
import dev.modmind.unbound_mega_api.journal.MegaJournalProvider;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.*;
import net.minecraft.resources.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Two isolated JVMs, one with the real contract jar and one without. No game bootstrap. */
public final class MegaJournalRegression {
    private static void require(boolean condition,String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static byte[] resource(String path) throws Exception {
        try (var in=MegaJournalRegression.class.getResourceAsStream("/"+path)) {
            if (in==null) throw new AssertionError(path);
            return in.readAllBytes();
        }
    }

    public static void main(String[] args) throws Exception {
        boolean api=Boolean.parseBoolean(args[0]);
        ClassLoader loader=MegaJournalRegression.class.getClassLoader();
        require((loader.getResource("dev/modmind/unbound_mega_api/journal/MegaJournalProvider.class")!=null)==api,
                "wrong API classpath");
        for (String name:List.of("client.PackJournalScreen","client.GuideClient","mixin.JournalFrameMixin")) {
            Class<?> type=Class.forName("dev.modmind.unbound_integration."+name,false,loader);
            type.getDeclaredMethods();
            type.getDeclaredFields();
        }
        require(!MegaJournalAccess.hasProvider(false),"API absent must not resolve the view");
        if (api) ProviderChecks.run();

        byte[] bytes=resource("unbound_integration/journal.json");
        require(Arrays.equals(bytes,Files.readAllBytes(Path.of(args[1]))),"wrong production catalog");
        var guide=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
        var nodes=guide.getAsJsonArray("nodes");
        for (String locale:List.of("zh_cn","en_us")) {
            var lang=JsonParser.parseString(new String(resource("assets/unbound_integration/lang/"+locale+".json"),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            require(lang.get("tab.unbound_integration.unbound_frontier").getAsString().equals(
                    locale.equals("zh_cn") ? "Unbound: 无垠开拓" : "Unbound: Frontier"),locale);
            require(lang.has("tab.unbound_integration.mega") && lang.has("mega.unbound_integration.wonders"),locale);
            require(lang.keySet().stream().filter(k -> k.startsWith("guide.unbound_integration.node.")).count()
                    ==3L*nodes.size(),"stale catalog keys");
            for (var element:nodes) {
                var node=element.getAsJsonObject();
                String key="guide.unbound_integration.node."+node.get("id").getAsString();
                for (String suffix:List.of(".title",".text",".task"))
                    require(node.get(suffix.equals(".title") ? "title" : "description").equals(lang.get(key+suffix)),key);
            }
        }
        Path out=Path.of(args[2]);
        Files.createDirectories(out.getParent());
        String report="PASS "+(api ? "API only / empty provider / live snapshots / stable selection / stages / long counts / top 5"
                : "API absent / required client and mixin descriptors")+" / production guide "+
                guide.getAsJsonArray("chapters").size()+" chapters, "+nodes.size()+" nodes / zh_cn + en_us";
        Files.writeString(out,report+"\n");
        System.out.println(report);
    }

    private static final class ProviderChecks {
        static Entry row(String id,String group,int order,boolean unlocked,int stage,int total) {
            var key=ResourceLocation.parse("test:"+id);
            return new Entry(key,group,order,key,"title","summary","mechanics","access",unlocked,stage,total,
                    List.of(new Material(key,0),new Material(key,Long.MAX_VALUE)),
                    List.of(new Contributor("A",4),new Contributor("B",Long.MAX_VALUE),new Contributor("C",1),
                            new Contributor("D",3),new Contributor("E",2),new Contributor("F",6)));
        }

        static void run() {
            var data=new MegaJournalData();
            require(!MegaJournalAccess.hasProvider(true) && MegaJournalData.read().entries().isEmpty(),"API without provider");
            MegaJournalProvider.register(MegaJournalSnapshot::empty);
            require(MegaJournalAccess.hasProvider(true) && !data.update(MegaJournalData.read()) && data.selected()==null,"empty");
            Entry a=row("a","hub",2,true,1,2), b=row("b","hub",1,true,2,2);
            Entry c=row("c","forge",0,false,0,2), d=row("d","hub",3,true,0,0);
            MegaJournalProvider.register(() -> new MegaJournalSnapshot(List.of(a,c,b,d)));
            require(data.update(MegaJournalData.read()) && data.entries().equals(List.of(b,a,d,c)),"category order");
            require(data.completed()==1 && data.selected()==b,"zero stages are not complete");
            require(MegaJournalData.missing(a).equals(List.of(new Material(a.id(),Long.MAX_VALUE))),"missing counts");
            require(MegaJournalData.top(a).stream().map(Contributor::name).toList().equals(List.of("B","F","A","D","E")),"top");
            data.select(a);
            Entry updated=row("a","hub",2,true,2,2);
            MegaJournalProvider.register(() -> new MegaJournalSnapshot(List.of(c,updated,b)));
            require(!data.update(MegaJournalData.read()) && data.selected()==updated && data.completed()==2,"refresh");
            require(data.update(new MegaJournalSnapshot(List.of(c))) && data.selected()==c,"removed selection");
            require(data.update(MegaJournalSnapshot.empty()) && data.completed()==0 && data.selected()==null,"reset");
        }
    }
}
