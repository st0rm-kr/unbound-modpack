package dev.modmind.unbound_integration;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

import static dev.modmind.unbound_integration.GuideModel.*;

/** 先完整验证候选图，再由服务一次替换。只接受整数，不做字符串/浮点/布尔隐式转换。 */
record GuideBook(int version, List<Chapter> chapters, List<Node> nodes, Set<String> advancements) {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_.-]{1,96}");
    private static final Pattern RESOURCE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final int MAX = 2 * 1024 * 1024;
    static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    static boolean stable(String id) { return id != null && ID.matcher(id).matches(); }
    static boolean resource(String id) { return id != null && id.length() <= 256 && RESOURCE.matcher(id).matches(); }
    static boolean permission(String id) { return stable(id) || resource(id); }

    static GuideBook parse(String source, BiPredicate<String, String> exists) throws IOException {
        if (source.getBytes(StandardCharsets.UTF_8).length > MAX) throw error("配置超过 2 MiB");
        JsonObject root;
        try (JsonReader reader = new JsonReader(new StringReader(source))) {
            root = object(read(reader, 0), "version chapters nodes");
            if (reader.peek() != JsonToken.END_DOCUMENT) throw error("文件末尾多余内容");
        }
        int version = (int) number(root, "version", 1, Integer.MAX_VALUE, null);
        Map<String, Chapter> chapters = new LinkedHashMap<>();
        for (JsonElement e : array(root, "chapters", 1, 64)) {
            var o = object(e, "id title icon color x y");
            String id = id(o, "id");
            String color = field(o, "color", "#F6C969", 7);
            if (!color.matches("#[a-fA-F0-9]{6}")) throw error("章节颜色 " + id);
            String title = null;
            String icon = "minecraft:book";
            Chapter c = new Chapter(id, field(o, "title", title, 128),
                    check("item", field(o, "icon", icon, 256), exists), color, pos(o,"x"), pos(o,"y"));
            if (chapters.put(id, c) != null) throw error("重复章节 " + id);
        }

        Set<String> advancements = new HashSet<>();
        Map<String, Node> nodes = new LinkedHashMap<>();
        for (JsonElement e : array(root, "nodes", 1, 2048)) {
            var o = object(e, "id chapter title description icon x y scope category milestone hidden reveal requires mode goals rewards links");
            String id = id(o, "id");
            try {
                Chapter chapter = chapters.get(id(o, "chapter"));
                if (chapter == null) throw error("未知章节 " + o.get("chapter"));
                String scope = choice(o, "scope", "personal", "personal");
                String category = choice(o, "category", "main", "main", "side", "hidden");
                boolean hidden = bool(o, "hidden", category.equals("hidden"));
                List<String> requires = new ArrayList<>();
                for (JsonElement dep : array(o, "requires", 0, 64)) {
                    String key = string(dep, "requires", 96);
                    if (!stable(key) || requires.contains(key)) throw error("重复或无效前置 " + key);
                    requires.add(key);
                }
                List<Goal> goals = goals(o, "goals", advancements, exists);
                List<Goal> reveal = goals(o, "reveal", advancements, exists);
                if (!hidden && !reveal.isEmpty()) throw error("reveal 仅用于隐藏节点");
                var node = new Node(id, chapter.id(), field(o, "title", null, 128),
                        field(o, "description", "", 4096), check("item", field(o, "icon", chapter.icon(), 256), exists),
                        pos(o,"x"), pos(o,"y"), scope, category, bool(o,"milestone",false), hidden, reveal,
                        requires, choice(o,"mode","all","all","any"), goals, rewards(o, exists), links(o, exists));
                if (nodes.put(id, node) != null) throw error("重复节点");
            } catch (IllegalArgumentException bad) {
                throw error("节点 " + id + " " + bad.getMessage());
            }
        }
        var ordered = sorted(nodes);
        if (version >= 8) for (Node node : ordered) {
            for (String parent : node.dependencies()) {
                if (nodes.get(parent).hidden()) throw error("隐藏成就不能作为前置 " + parent);
            }
        }
        var book = new GuideBook(version, List.copyOf(chapters.values()), ordered, Set.copyOf(advancements));
        // 为每项目标计数预留 20 个字节和每个进度对象的固定开销。
        if (JSON.toJson(book).getBytes(StandardCharsets.UTF_8).length + 512L * nodes.size() > 4 * 1024 * 1024 - 4096)
            throw error("同步模型超过 4 MiB");
        return book;
    }

    private static List<Node> sorted(Map<String, Node> nodes) {
        Map<String, List<String>> children = new HashMap<>();
        Map<String, Integer> pending = new HashMap<>();
        Queue<Node> open = new ArrayDeque<>();
        for (Node node : nodes.values()) {
            List<String> edges = node.dependencies();
            pending.put(node.id(), edges.size());
            if (edges.isEmpty()) open.add(node);
            for (String parent : edges) {
                if (!nodes.containsKey(parent)) throw error(node.id() + " 未知前置 " + parent);
                children.computeIfAbsent(parent, ignored -> new ArrayList<>()).add(node.id());
            }
        }
        List<Node> sorted = new ArrayList<>();
        while (!open.isEmpty()) {
            Node node = open.remove();
            sorted.add(node);
            for (String child : children.getOrDefault(node.id(), List.of()))
                if (pending.merge(child, -1, Integer::sum) == 0) open.add(nodes.get(child));
        }
        if (sorted.size() != nodes.size())
            throw error("循环或依赖循环 " + pending.entrySet().stream().filter(e -> e.getValue() > 0).limit(6).toList());
        return List.copyOf(sorted);
    }

    private static List<Goal> goals(JsonObject node, String key,
                                    Set<String> advancements, BiPredicate<String,String> exists) {
        List<Goal> list = new ArrayList<>();
        for (JsonElement e : array(node, key, key.equals("goals") ? 1 : 0, 16)) {
            var o = object(e, "type id count");
            String type = choice(o, "type", null, "item","craft","use","meal","dimension","advancement");
            String id = field(o, "id", null, 256);
            if (type.equals("meal") && !GuideData.lunarDish(id)) throw error("未知月面餐点 " + id);
            check(type.equals("use") || type.equals("meal") ? "item" : type, id, exists);
            if (type.equals("advancement")) advancements.add(id);
            long max = type.equals("item") || type.equals("craft") ? Long.MAX_VALUE : 1;
            list.add(new Goal(type, id, number(o, "count", 1, max, 1L), null));
        }
        return list;
    }

    private static List<Reward> rewards(JsonObject node, BiPredicate<String,String> exists) {
        List<Reward> list = new ArrayList<>();
        for (JsonElement e : array(node, "rewards", 0, 16)) {
            var o = object(e, "type id amount");
            String type = choice(o, "type", null, "item","blueprint","permission");
            String id = field(o,"id",null,256);
            if ("permission".equals(type)) {
                if (o.has("amount") || !permission(id)) throw error("权限奖励无效 " + id);
                list.add(new Reward(type, id, 1));
            } else {
                list.add(new Reward(type, check(type,id,exists), number(o,"amount",1,2304,null)));
            }
        }
        return list;
    }

    private static List<Link> links(JsonObject node, BiPredicate<String,String> exists) {
        List<Link> list = new ArrayList<>();
        for (JsonElement e : array(node, "links", 0, 16)) {
            var o = object(e, "type id");
            String type = choice(o,"type",null,"jei","ponder","planet");
            String id = field(o,"id",null,256);
            if (type.equals("jei") || type.equals("ponder")) check("item", id, exists);
            else if (!id.isEmpty() && !resource(id)) throw error("跳转 ID " + id);
            list.add(new Link(type, id));
        }
        return list;
    }

    private static String check(String type, String id, BiPredicate<String,String> exists) {
        if (!resource(id) || !exists.test(type,id)) throw error("未知 " + type + " " + id);
        return id;
    }

    private static JsonElement read(JsonReader r, int depth) throws IOException {
        if (depth > 10) throw error("嵌套太深");
        return switch (r.peek()) {
            case BEGIN_OBJECT -> {
                JsonObject o = new JsonObject();
                r.beginObject();
                while (r.hasNext()) {
                    String key = r.nextName();
                    if (o.has(key)) throw error("重复字段 " + key);
                    o.add(key, read(r, depth+1));
                }
                r.endObject();
                yield o;
            }
            case BEGIN_ARRAY -> {
                JsonArray a = new JsonArray();
                r.beginArray();
                while (r.hasNext()) {
                    if (a.size() >= 2048) throw error("数组超长");
                    a.add(read(r, depth+1));
                }
                r.endArray();
                yield a;
            }
            case STRING -> new JsonPrimitive(r.nextString());
            case BOOLEAN -> new JsonPrimitive(r.nextBoolean());
            case NUMBER -> new JsonPrimitive(Long.parseLong(r.nextString()));
            default -> throw error("不接受空值 " + r.getPath());
        };
    }

    private static JsonObject object(JsonElement e, String allowed) {
        if (!e.isJsonObject()) throw error("应为对象");
        var o = e.getAsJsonObject();
        var fields = Arrays.asList(allowed.split(" "));
        for (String key : o.keySet()) if (!fields.contains(key)) throw error("未知字段 " + key);
        return o;
    }

    private static JsonArray array(JsonObject o, String key, int min, int max) {
        if (!o.has(key) && min == 0) return new JsonArray();
        if (!o.has(key) || !o.get(key).isJsonArray()) throw error("缺失或非数组 " + key);
        var a = o.getAsJsonArray(key);
        if (a.size() < min || a.size() > max) throw error("数量越界 " + key);
        return a;
    }

    private static String id(JsonObject o, String key) {
        String value = field(o,key,null,96);
        if (!stable(value)) throw error("无效 ID " + value);
        return value;
    }

    private static String string(JsonElement e, String key, int max) {
        if (!(e instanceof JsonPrimitive p) || !p.isString() || p.getAsString().length() > max
                || (!key.equals("description") && p.getAsString().isBlank())) throw error("无效字符串 " + key);
        return p.getAsString();
    }

    private static String field(JsonObject o, String key, String fallback, int max) {
        return !o.has(key) && fallback != null ? fallback : string(o.get(key),key,max);
    }

    private static String choice(JsonObject o, String key, String fallback, String... values) {
        String s = field(o,key,fallback,32);
        if (!Arrays.asList(values).contains(s)) throw error("未知 " + key + " " + s);
        return s;
    }

    private static boolean bool(JsonObject o, String key, boolean fallback) {
        if (!o.has(key)) return fallback;
        if (o.get(key) instanceof JsonPrimitive p && p.isBoolean()) return p.getAsBoolean();
        throw error("应为布尔值 " + key);
    }

    private static int pos(JsonObject o, String key) { return (int) number(o,key,-1000000,1000000,0L); }

    private static long number(JsonObject o, String key, long min, long max, Long fallback) {
        if (!o.has(key) && fallback != null) return fallback;
        if (o.get(key) instanceof JsonPrimitive p && p.isNumber()) {
            long n = p.getAsLong();
            if (n >= min && n <= max) return n;
        }
        throw error("应为范围内整数 " + key);
    }

    private static IllegalArgumentException error(String message) { return new IllegalArgumentException(message); }
}
