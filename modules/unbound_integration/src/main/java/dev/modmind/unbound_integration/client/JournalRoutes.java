package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.PackJournal;
import me.moltea.unbound.client.gui.PathLayout;
import me.moltea.unbound.client.gui.PathLayout.Entry;
import me.moltea.unbound.client.gui.PathLayout.Link;
import java.util.*;

/** Pack indices are local to this path. The original journal never enters this solver. */
public final class JournalRoutes {
    private JournalRoutes() {}
    public static final int DX = 176, DY = 136;
    public record Result(int reach, String report) {}
    private record Bounds(float left, float top, float right, float bottom) {
        Bounds include(float x, float y, float rx, float ry) {
            return new Bounds(Math.min(left,x-rx), Math.min(top,y-ry), Math.max(right,x+rx), Math.max(bottom,y+ry));
        }
        static Bounds empty() { return new Bounds(Float.MAX_VALUE,Float.MAX_VALUE,-Float.MAX_VALUE,-Float.MAX_VALUE); }
    }

    public static Result place(List<Entry> entries, float[] x, float[] y, int[] primary, int[] side, List<Link> links) {
        int reach = 0;
        var chapters = new TreeMap<Integer,List<Integer>>();
        var index = new HashMap<String,Integer>();
        for (int i=0; i<entries.size(); i++) {
            Entry e = entries.get(i);
            index.put(e.id(),i);
            if (!PackJournal.owns(e.id())) throw new IllegalArgumentException("Foreign node "+e.id());
            chapters.computeIfAbsent(e.chapter(), k -> new ArrayList<>()).add(i);
            reach=Math.max(reach,e.labelW()/2+18);
        }
        Bounds pack = Bounds.empty();
        int c=0, edges=0, roots=0;
        var ids = new ArrayList<Integer>();
        for (var group : chapters.values()) {
            // Four chapters per band. Alternate direction to keep successive chapters close.
            int band = c/4, column = (band%2==0 ? c%4 : 3-c%4);
            for (int n=0; n<group.size(); n++) {
                int i = group.get(n);
                Entry e = entries.get(i);
                int row=n/4, col=row%2==0 ? n%4 : 3-n%4;
                x[i] = (column*6 + col - 10)*DX;
                y[i] = (band*6 + row - 12)*DY;
                side[i] = PathLayout.BELOW;
                primary[i] = -1;
                ids.add(i);
                pack = pack.include(x[i],y[i],Math.max(16,e.labelW()/2f+4),20+e.labelH());
                for (String parent : e.parents()) {
                    if (!PackJournal.owns(parent)) throw new IllegalStateException("Foreign parent "+parent);
                    int j=index.get(parent);
                    boolean local = entries.get(j).chapter()==e.chapter();
                    links.add(new Link(j,i,local));
                    if (primary[i]<0 || local) primary[i]=j;
                    edges++;
                }
                if (primary[i]<0) roots++;
            }
            c++;
        }
        int overlaps=0, hits=0, cross=0;
        double min=Double.POSITIVE_INFINITY;
        for (int i : ids) for (int j : ids) if (i<j) {
            float dx=Math.abs(x[i]-x[j]), dy=Math.abs(y[i]-y[j]);
            min=Math.min(min, Math.hypot(dx,dy));
            if (dx < Math.max(32,(entries.get(i).labelW()+entries.get(j).labelW())/2f+8)
                    && dy < 36+Math.max(entries.get(i).labelH(),entries.get(j).labelH())) overlaps++;
        }
        for (Link edge : links) {
            int a=edge.from(), b=edge.to();
            if (PackJournal.owns(entries.get(a).id()) != PackJournal.owns(entries.get(b).id())) cross++;
            if (!PackJournal.owns(entries.get(a).id())) continue;
            float[] path=route(x[a],y[a],x[b],y[b],1);
            for (int j : ids) if (j!=a && j!=b) {
                float w=Math.max(16,entries.get(j).labelW()/2f+4);
                for (int k=0; k+3<path.length; k+=2) {
                    if (Math.max(path[k],path[k+2]) >= x[j]-w && Math.min(path[k],path[k+2]) <= x[j]+w
                            && Math.max(path[k+1],path[k+3]) >= y[j]-16
                            && Math.min(path[k+1],path[k+3]) <= y[j]+20+entries.get(j).labelH()) { hits++; break; }
                }
            }
        }
        String stats="pack="+ids.size()+" "+pack
                +" chapters="+chapters.size()+" roots="+roots+" edges="+edges+" minDistance="+min
                +" cross="+cross+" overlaps="+overlaps+" routeHits="+hits;
        return new Result(reach,stats);
    }

    // Horizontal ports, vertical lanes between columns and a return lane above the target row.
    public static float[] route(float ax,float ay,float bx,float by,float zoom) {
        float dx=DX*zoom, dy=DY*zoom;
        if (ay==by && Math.abs(ax-bx)<=dx+1) return new float[]{ax,ay,bx,by};
        float sign=bx>=ax ? 1 : -1;
        float u=ax+sign*dx*.5f, v=bx-sign*dx*.5f;
        if (ax==bx || Math.abs(u-v)<1.1f && ay!=by) return new float[]{ax,ay,u,ay,u,by,bx,by};
        float lane=by-dy*.37f;
        return new float[]{ax,ay,u,ay,u,lane,v,lane,v,by,bx,by};
    }
}
