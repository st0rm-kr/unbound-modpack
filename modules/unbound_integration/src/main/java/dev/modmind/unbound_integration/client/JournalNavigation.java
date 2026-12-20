package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.GuideModel.Snapshot;
import dev.modmind.unbound_integration.GuideModel.Status;
import dev.modmind.unbound_integration.PackJournal;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/** Read-only navigation for one server snapshot. Chapter and node keys use the private book's namespace. */
public final class JournalNavigation {
    private final Map<String,String> entries = new HashMap<>();
    private final Map<String,String> goals = new HashMap<>();
    private String opening;
    private final Set<String> unlocked = new HashSet<>();

    public <T> List<T> visibleChapters(List<T> chapters, Function<T,String> id, boolean all) {
        if (all || chapters.isEmpty()) return chapters;
        return chapters.stream().filter(c -> c.equals(chapters.getFirst()) || unlocked.contains(id.apply(c))).toList();
    }

    public static int offset(int requested, int size, int rows) {
        return Math.clamp(requested, 0, Math.max(0, size - rows));
    }

    public JournalNavigation(Snapshot view, Predicate<String> inBook) {
        String tracked=null;
        for (var p : view.nodes()) {
            if (p.status()==Status.HIDDEN) continue;
            String key=PackJournal.PREFIX+p.node().id();
            if (!inBook.test(key)) continue;
            String chapter=PackJournal.PREFIX+p.node().chapter();
            if (p.status()==Status.ACTIVE || p.achieved() || p.node().id().equals(view.tracked()))
                unlocked.add(chapter);
            entries.putIfAbsent(chapter,key);
            if (p.status()==Status.ACTIVE) goals.putIfAbsent(chapter,key);
            if (opening==null || PackJournal.ENTRY.equals(key)) opening=key;
            if (view.opened() && p.node().id().equals(view.tracked())) {
                tracked=key;
                goals.put(chapter,key);
            }
        }
        if (tracked!=null) opening=tracked;
    }

    public String opening() { return opening==null ? PackJournal.ENTRY : opening; }
    public String entry(String chapter) { return entries.get(chapter); }
    public String goal(String chapter) { return goals.getOrDefault(chapter,entry(chapter)); }

    public static String fallbackLabel(Status status) {
        if (status==Status.LOCKED) return "state.locked";
        if (status==Status.HIDDEN) return "state.hidden";
        return "state.done";
    }

    // Use map units throughout. Keep the selection central, moving just enough
    // to fit the chapter entrance (or the next task) when it is close enough.
    public static float center(float selected,float other,int extent,float zoom) {
        float room=Math.max(0,extent/2f-56)/zoom;
        float distance=other-selected;
        if (Math.abs(distance)>room*1.5f) return selected;
        return other-Math.clamp(distance,-room,room);
    }
}
