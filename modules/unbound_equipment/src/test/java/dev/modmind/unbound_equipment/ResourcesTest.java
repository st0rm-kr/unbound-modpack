package dev.modmind.unbound_equipment;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ResourcesTest {
    private static final String ASSETS="/assets/unbound_equipment/";
    private static InputStream resource(String path){
        return Objects.requireNonNull(ResourcesTest.class.getResourceAsStream(path),path);
    }
    private static JsonObject json(String path) throws IOException {
        try(var in=new InputStreamReader(resource(path+".json"),StandardCharsets.UTF_8)){
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }
    @Test void everyItemHasARecipeTranslationsModelAndTexture() throws Exception {
        var ids=new ArrayList<>(Modules.ALL);
        var forgeOnly=Set.of("unbound_helmet","unbound_chestplate","unbound_leggings","unbound_boots");
        ids.addAll(List.of("stellar_alloy","coronal_crystal","stellar_core_matter","singularity_crystal","unbound_alloy",
            "unbound_helmet","unbound_chestplate","unbound_leggings","unbound_boots","stellar_scanner","atmosphere_regulator","exo_refit_station"));
        var en=json(ASSETS+"lang/en_us");
        var zh=json(ASSETS+"lang/zh_cn");
        assertEquals(en.keySet(),zh.keySet());
        for(String id:ids){
            if(forgeOnly.contains(id)){
                assertNull(ResourcesTest.class.getResourceAsStream("/data/unbound_equipment/recipe/"+id+".json"),
                    id+" must be Stellar Forge exclusive");
            } else {
                var recipe=json("/data/unbound_equipment/recipe/"+id);
                assertEquals("unbound_equipment:"+id,recipe.getAsJsonObject("result").get("id").getAsString());
                var keys=new HashSet<String>();
                for(var row:recipe.getAsJsonArray("pattern")){
                    assertEquals(3,row.getAsString().length());
                    for(char c:row.getAsString().toCharArray()) if(c!=' ') keys.add(String.valueOf(c));
                }
                assertEquals(keys,recipe.getAsJsonObject("key").keySet());
                for(var ingredient:recipe.getAsJsonObject("key").entrySet()){
                    var name=ingredient.getValue().getAsJsonObject().get("item").getAsString();
                    if(name.startsWith("unbound_equipment:")) assertTrue(ids.contains(name.split(":")[1]));
                }
            }
            String kind=id.equals("exo_refit_station")?"block":"item";
            assertTrue(en.has(kind+".unbound_equipment."+id));
            assertTrue(json(ASSETS+"models/item/"+id).has("parent"));
            try(var in=resource(ASSETS+"textures/"+kind+"/"+id+".png")){
                var image=ImageIO.read(in);
                assertTrue(image.getWidth()==16 || image.getWidth()==32);
                assertEquals(image.getWidth(),image.getHeight());
            }
        }
    }
    @Test void regulatorRecipeUsesOnlySurvivalMaterials() throws Exception {
        var recipe=json("/data/unbound_equipment/recipe/atmosphere_regulator");
        assertEquals("minecraft:crafting_shaped",recipe.get("type").getAsString());
        assertEquals(3,recipe.getAsJsonArray("pattern").size());
        assertEquals(1,recipe.getAsJsonObject("result").get("count").getAsInt());
        var ingredients=new HashSet<String>();
        for(var value:recipe.getAsJsonObject("key").entrySet())
            ingredients.add(value.getValue().getAsJsonObject().get("item").getAsString());
        assertEquals(Set.of("minecraft:iron_ingot","minecraft:copper_ingot","minecraft:clock",
            "minecraft:redstone","minecraft:glass","minecraft:lightning_rod"),ingredients);
        assertEquals("unbound_equipment:item/atmosphere_regulator",
            json(ASSETS+"models/item/atmosphere_regulator").getAsJsonObject("textures").get("layer0").getAsString());
        try(var in=resource(ASSETS+"textures/item/atmosphere_regulator.png")){
            assertEquals(16,ImageIO.read(in).getWidth());
        }
    }
    @Test void animationTargetsRealBones() throws Exception {
        var bones=json(ASSETS+"geo/unbound.geo").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
        var names=new HashSet<String>();
        for(var b:bones) assertTrue(names.add(b.getAsJsonObject().get("name").getAsString()));
        var animation=json(ASSETS+"animations/unbound.animation").getAsJsonObject("animations").getAsJsonObject("animation.unbound.orbit");
        assertTrue(names.containsAll(animation.getAsJsonObject("bones").keySet()));
        assertEquals(10,names.size());
    }
}
