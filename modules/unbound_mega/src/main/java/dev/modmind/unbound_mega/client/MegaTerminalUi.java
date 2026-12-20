package dev.modmind.unbound_mega.client;

import java.util.*;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;

public final class MegaTerminalUi {
    static String formatFe(long fe) {
        if (fe>=1_000_000) return String.format(Locale.ROOT,"%.1fM",fe/1_000_000.0);
        if (fe>=1_000) return String.format(Locale.ROOT,"%.1fk",fe/1_000.0);
        return Long.toString(fe);
    }
    static String tr(String key) { return I18n.get("terminal.unbound_mega."+key); }
    static String name(String key,String id) {
        if (!key.isEmpty() && I18n.exists(key)) return I18n.get(key);
        if (!key.isEmpty() && !key.contains(".") && !key.contains(":")) return key;
        var path=id.substring(id.indexOf(':')+1);
        return path.isEmpty() ? "—" : Character.toUpperCase(path.charAt(0))+path.substring(1).replace('_',' ');
    }
    public static String body(String id) {
        if (id.isEmpty()) return "—";
        var loc=ResourceLocation.parse(id);
        for (var prefix : List.of("body","dimension","planet","space_body")) {
            var key=loc.toLanguageKey(prefix);
            if (I18n.exists(key)) return I18n.get(key);
        }
        return name("",id);
    }
    public static String blueprint(String id) { return name(ResourceLocation.parse(id).toLanguageKey("blueprint"),id); }
    static String item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(i->name(i.getDescriptionId(),id)).orElseGet(()->name("",id));
    }
    static String materials(CompoundTag tag) {
        var out=new StringJoiner("  ·  ");
        tag.getAllKeys().stream().sorted().forEach(k->out.add(item(k)+" ×"+tag.getLong(k)));
        return out.toString();
    }
    static List<CompoundTag> rows(CompoundTag data,String key) {
        return data.getList(key,10).stream().map(t->(CompoundTag)t).toList();
    }
    public static String station(String id) {
        var key=ResourceLocation.parse(id).toLanguageKey("mega");
        if (I18n.exists(key)) return I18n.get(key);
        var path=ResourceLocation.parse(id).getPath().split("/");
        return path.length>=4 && path[0].equals("project")
                ?body(path[1]+":"+path[path.length-2])+" · "+blueprint("unbound_mega:"+path[path.length-1])
                :name(key,id);
    }
}
