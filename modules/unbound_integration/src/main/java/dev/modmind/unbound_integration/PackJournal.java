package dev.modmind.unbound_integration;

import me.moltea.unbound.progress.Goal;
import me.moltea.unbound.progress.Guide;
import me.moltea.unbound.progress.GuideNode;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Supplier;

/** A private client-side catalogue. Nothing is submitted to GuideAddons or ProgressManager. */
public final class PackJournal {
    public static final String PREFIX = "unbound_integration:";
    public static final String ITEM = PREFIX + "unbound_journal";
    public static final String WELCOME = "prologue.welcome";
    public static final String ENTRY = PREFIX + WELCOME;
    public static boolean owns(String id) { return id != null && id.startsWith(PREFIX); }
    public static boolean welcomeGoal(String node, GuideModel.Goal goal) {
        return WELCOME.equals(node) && goal.type().equals("item") && goal.id().equals("unbound:star_journal");
    }

    static GuideBook catalog() {
        try (var stream = PackJournal.class.getResourceAsStream("/unbound_integration/journal.json")) {
            if (stream == null) throw new IOException("missing journal.json");
            return GuideBook.parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8), (type,id) -> true);
        } catch (IOException e) {
            throw new IllegalStateException("Invalid journal catalog", e);
        }
    }

    private static final ThreadLocal<List<Guide.Chapter>> BUILDING = new ThreadLocal<>();
    public static List<Guide.Chapter> chapterDestination(String namespace, List<Guide.Chapter> original) {
        var local = BUILDING.get();
        return local != null && ModMindEntry.MOD_ID.equals(namespace) ? local : original;
    }

    private static final class Holder {
        static final PackJournal INSTANCE = new PackJournal(catalog());
    }
    public static PackJournal book() { return Holder.INSTANCE; }
    public final List<Guide.Chapter> chapters;
    public final List<GuideNode> nodes;
    private final Map<String,GuideNode> index;

    private static Supplier<Item> icon(String id) {
        var key = ResourceLocation.parse(id);
        return () -> BuiltInRegistries.ITEM.getOptional(key).orElse(Items.BOOK);
    }

    private PackJournal(GuideBook source) {
        var groups = new LinkedHashMap<String,Guide.Chapter>();
        var local = new ArrayList<Guide.Chapter>();
        BUILDING.set(local);
        try {
            for (var c : source.chapters()) {
                groups.put(c.id(), Guide.Chapter.addon(ModMindEntry.MOD_ID, c.id(), icon(c.icon())));
            }
        } finally {
            BUILDING.remove();
        }
        if (local.size() != groups.size()) throw new IllegalStateException("Private chapter registration failed");
        chapters = List.copyOf(local);
        var byKey = new LinkedHashMap<String,GuideNode>();
        for (var n : source.nodes()) {
            var parents = n.dependencies().stream().map(id -> PREFIX+id).toList();
            String key = PREFIX+n.id();
            byKey.put(key,new GuideNode(key,GuideNode.Tab.PATH,groups.get(n.chapter()),parents,n.hidden(),
                    "",icon(n.icon()),Goal.GRANTED));
        }
        nodes = List.copyOf(byKey.values());
        index = Map.copyOf(byKey);
    }

    public GuideNode node(String id) { return id == null ? null : index.get(id); }
}
