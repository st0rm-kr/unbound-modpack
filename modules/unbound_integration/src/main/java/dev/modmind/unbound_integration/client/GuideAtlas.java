package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.GuideModel.*;
import java.util.*;

final class GuideAtlas {
    static Progress hud(Snapshot view) {
        if (view == null || view.tracked().isEmpty()) return null;
        Progress p = view.find(view.tracked());
        return p != null && p.status() != Status.HIDDEN ? p : null;
    }

    static double fraction(Progress p) {
        if (p.achieved()) return 1;
        double value = 0;
        for (int i=0; i<p.counts().size(); i++)
            value += Math.clamp((double)p.counts().get(i)/p.node().goals().get(i).count(),0,1);
        return p.counts().isEmpty() ? 0 : value/p.counts().size();
    }

    static String count(long have, long goal) { return have + " / " + goal; }
    static List<Link> links(Node n) {
        List<Link> all = new ArrayList<>(n.links());
        // Keep the recipe action accessible even when a node declares the maximum number of links.
        int recipe = 0;
        while (recipe < all.size() && !all.get(recipe).type().equals("jei")) recipe++;
        all.addFirst(recipe == all.size() ? new Link("jei",n.icon()) : all.remove(recipe));
        return List.copyOf(all);
    }
}
