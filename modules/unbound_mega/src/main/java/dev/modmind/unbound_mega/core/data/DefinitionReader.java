package dev.modmind.unbound_mega.core.data;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import dev.modmind.unbound_mega_api.compat.UnlockCondition;
import dev.modmind.unbound_mega_api.definition.*;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** The API records validate intrinsic invariants. This reader enforces the JSON schema and references. */
public final class DefinitionReader {
    private static final Gson GSON = new Gson();
    private static final Set<String> CONDITIONS = Set.of("discovered", "reached", "landed", "landed_or_discovered",
            "reached_or_landed", "journal_key", "journal_node", "constellation_completed", "in_dimension");
    private final Predicate<ResourceLocation> itemExists;

    public DefinitionReader(Predicate<ResourceLocation> itemExists) {
        this.itemExists = itemExists;
    }

    public MegastructureDef read(ResourceLocation fileId, Reader source) throws IOException {
        JsonReader reader = new JsonReader(source);
        JsonObject root = GSON.getAdapter(JsonElement.class).read(reader).getAsJsonObject();
        if (reader.peek() != JsonToken.END_DOCUMENT) throw new IllegalArgumentException("trailing JSON");
        ResourceLocation id = id(root, "id");
        if (!fileId.equals(id)) throw new IllegalArgumentException("id does not match file: " + id);
        JsonObject orbit = object(root, "space_anchor");
        JsonObject unlock = object(root, "unlock");
        JsonObject zone = object(root, "zone");
        JsonObject sky = object(root, "skybox");
        JsonObject behavior = object(root, "behavior_config");
        JsonObject journal = object(root, "journal");
        UnlockCondition trigger = new UnlockCondition(text(unlock, "mode"), text(unlock, "condition"), id(unlock, "target"));
        if (!trigger.mode().equals("server_any_player") || !CONDITIONS.contains(trigger.condition())) {
            throw new IllegalArgumentException("unknown unlock rule: " + trigger);
        }
        return new MegastructureDef(id, id(root, "type"), integer(root, "tier"), text(root, "category"),
                id(root, "host_body"), id(root, "host_dimension"),
                new SpaceAnchor(id(orbit, "space_dimension"), number(orbit, "orbit_radius"),
                        number(orbit, "orbit_speed"), number(orbit, "dock_radius")), trigger,
                new OrbitalZone(integer(zone, "slot_index"), (float) number(zone, "gravity"),
                        number(zone, "pressurized_radius"), list(zone, "buildable_boxes", 0, 1024,
                        box -> new BuildableBox(point(box, "min"), point(box, "max")))),
                new SkyboxProfile(id(sky, "preset"), id(sky, "planet_texture"), number(sky, "planet_scale"),
                        number(sky, "rotation_speed"), bool(sky, "has_extraction_beam"), text(sky, "beam_color")),
                list(root, "stages", 1, 1024, this::stage),
                new BehaviorConfig(count(behavior, "energy_per_cycle"), integer(behavior, "cycle_ticks"),
                        list(behavior, "outputs", 0, 1024, out -> new WeightedOutput(item(out, "item"),
                                count(out, "count"), integer(out, "weight")))),
                new JournalSpec(integer(journal, "order"), item(journal, "icon"), text(journal, "summary_key"),
                        text(journal, "mechanics_key"), text(journal, "access_key")));
    }

    private StageSpec stage(JsonObject stage) {
        Set<ResourceLocation> seen = new HashSet<>();
        List<MaterialRequirement> materials = list(stage, "requirements", 1, 128, req -> {
            ResourceLocation item = item(req, "item");
            if (!seen.add(item)) throw new IllegalArgumentException("duplicate material " + item);
            return new MaterialRequirement(item, count(req, "count"));
        });
        return new StageSpec(integer(stage, "stage"), text(stage, "title_key"), id(stage, "structure"), materials);
    }

    private ResourceLocation item(JsonObject obj, String key) {
        ResourceLocation id = id(obj, key);
        if (!itemExists.test(id) || id.toString().equals("minecraft:air")) throw new IllegalArgumentException("invalid item " + id);
        return id;
    }

    private static ResourceLocation id(JsonObject obj, String key) {
        String s = text(obj, key);
        if (s.indexOf(':') <= 0 || s.endsWith(":") || s.contains("..") || s.contains("//")) {
            throw new IllegalArgumentException("invalid namespaced id: " + s);
        }
        return ResourceLocation.parse(s);
    }

    private static JsonElement field(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        if (value == null || value.isJsonNull()) throw new IllegalArgumentException("missing " + key);
        return value;
    }

    private static JsonObject object(JsonObject obj, String key) {
        return field(obj, key).getAsJsonObject();
    }

    private static String text(JsonObject obj, String key) {
        var value = field(obj, key).getAsJsonPrimitive();
        if (!value.isString() || !value.getAsString().matches("[!-~]{1,160}")) {
            throw new IllegalArgumentException("invalid identifier or key: " + key);
        }
        return value.getAsString();
    }

    private static boolean bool(JsonObject obj, String key) {
        var value = field(obj, key).getAsJsonPrimitive();
        if (!value.isBoolean()) throw new IllegalArgumentException("expected boolean: " + key);
        return value.getAsBoolean();
    }

    private static double number(JsonObject obj, String key) {
        var value = field(obj, key).getAsJsonPrimitive();
        if (!value.isNumber() || !Double.isFinite(value.getAsDouble())) throw new IllegalArgumentException("invalid " + key);
        return value.getAsDouble();
    }

    private static long exact(JsonElement value, String key) {
        if (!value.getAsJsonPrimitive().isNumber()) throw new IllegalArgumentException("expected number: " + key);
        return value.getAsBigDecimal().longValueExact();
    }

    private static long count(JsonObject obj, String key) {
        return exact(field(obj, key), key);
    }

    private static int integer(JsonObject obj, String key) {
        return Math.toIntExact(count(obj, key));
    }

    private static BlockPos point(JsonObject obj, String key) {
        JsonArray array = field(obj, key).getAsJsonArray();
        if (array.size() != 3) throw new IllegalArgumentException("expected three coordinates: " + key);
        return new BlockPos(Math.toIntExact(exact(array.get(0), key)), Math.toIntExact(exact(array.get(1), key)),
                Math.toIntExact(exact(array.get(2), key)));
    }

    private static <T> List<T> list(JsonObject obj, String key, int min, int max, Function<JsonObject, T> parse) {
        JsonArray values = field(obj, key).getAsJsonArray();
        if (values.size() < min || values.size() > max) throw new IllegalArgumentException("invalid list size: " + key);
        List<T> result = new ArrayList<>(values.size());
        for (var value : values) result.add(parse.apply(value.getAsJsonObject()));
        return result;
    }
}
