package dev.modmind.unbound_integration;

import java.util.*;
import static dev.modmind.unbound_integration.GuideModel.*;

final class GuideProgress {
    private final UUID actor;
    private final GuideData.Person person;

    GuideProgress(GuideData data, UUID actor) {
        this.actor = actor;
        var known = data.find(actor);
        person = known == null ? new GuideData.Person() : known;
    }

    Snapshot evaluate(GuideBook book, UUID token) {
        Set<String> achieved = new HashSet<>();
        List<Progress> result = new ArrayList<>();
        String tracked = "";
        for (Node n : book.nodes()) {
            if (n.hidden()) {
                var triggers = n.reveal().isEmpty() ? n.goals() : n.reveal();
                if (!triggers.stream().allMatch(goal -> score(goal) >= goal.count())) continue;
            }
            boolean open = n.requires().isEmpty() || (n.mode().equals("all")
                    ? achieved.containsAll(n.requires()) : n.requires().stream().anyMatch(achieved::contains));
            boolean done = open;
            List<Long> counts = new ArrayList<>();
            for (Goal g : n.goals()) {
                long current = score(g);
                if (PackJournal.welcomeGoal(n.id(),g)) {
                    // One objective, one node receipt. Never grant an unrelated star-journal item fact.
                    long held = person.scores.getOrDefault("item/"+PackJournal.ITEM,0L);
                    current = Math.max(current, person.wallet.claimed().contains(n.id()) ? 1L : Math.min(1L,held));
                }
                counts.add(current);
                if (current < g.count()) done = false;
            }
            boolean claimed = person.wallet.claimed().contains(n.id());
            Status status = !open ? Status.LOCKED : !done ? Status.ACTIVE
                    : claimed || n.rewards().isEmpty() ? Status.COMPLETE : Status.READY;
            if (done) achieved.add(n.id());
            if (person.tracked.equals(n.id())) tracked = n.id();
            result.add(new Progress(n, status, counts, claimed));
        }
        return new Snapshot(actor, token, book.version(), person.opened, tracked, book.chapters(), result);
    }

    private long score(Goal g) { return person.scores.getOrDefault(g.type() + "/" + g.id(), 0L); }
}
