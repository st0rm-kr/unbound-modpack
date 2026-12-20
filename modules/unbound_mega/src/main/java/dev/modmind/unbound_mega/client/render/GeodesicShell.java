package dev.modmind.unbound_mega.client.render;

import java.util.*;
import org.joml.Vector3f;

/** Precomputed frequency-2 icosahedral geodesic sphere (42 vertices, 120 edges, 80 faces) sorted by sweep angle. */
final class GeodesicShell {
    static final Vector3f[] VERTICES;
    static final int[][] EDGES;
    static final int[][] FACES;
    static final Vector3f[] FACE_NORMALS;

    static {
        float phi = (float)((1.0 + Math.sqrt(5.0)) / 2.0);
        float[][] rawV = {
            {-1, phi, 0}, {1, phi, 0}, {-1, -phi, 0}, {1, -phi, 0},
            {0, -1, phi}, {0, 1, phi}, {0, -1, -phi}, {0, 1, -phi},
            {phi, 0, -1}, {phi, 0, 1}, {-phi, 0, -1}, {-phi, 0, 1}
        };
        int[][] rawF = {
            {0,11,5}, {0,5,1}, {0,1,7}, {0,7,10}, {0,10,11},
            {1,5,9}, {5,11,4}, {11,10,2}, {10,7,6}, {7,1,8},
            {3,9,4}, {3,4,2}, {3,2,6}, {3,6,8}, {3,8,9},
            {4,9,5}, {2,4,11}, {6,2,10}, {8,6,7}, {9,8,1}
        };
        List<Vector3f> verts = new ArrayList<>(42);
        for (float[] v : rawV) verts.add(new Vector3f(v[0], v[1], v[2]).normalize());
        Map<Long, Integer> midCache = new HashMap<>();
        List<int[]> faces = new ArrayList<>(80);
        for (int[] f : rawF) {
            int a = f[0], b = f[1], c = f[2];
            int ab = midpoint(verts, midCache, a, b);
            int bc = midpoint(verts, midCache, b, c);
            int ca = midpoint(verts, midCache, c, a);
            faces.add(new int[]{a, ab, ca});
            faces.add(new int[]{b, bc, ab});
            faces.add(new int[]{c, ca, bc});
            faces.add(new int[]{ab, bc, ca});
        }
        // Sort faces cleanly from the +X (Control Hub side) hemisphere outward so partial shells grow organically like Blueprint #2.
        faces.sort(Comparator.comparingDouble(f -> {
            Vector3f center = new Vector3f(verts.get(f[0])).add(verts.get(f[1])).add(verts.get(f[2])).div(3f);
            return -center.x + 0.18 * Math.abs(center.y) - 0.12 * center.z;
        }));
        Set<Long> edgeKeys = new LinkedHashSet<>();
        List<int[]> edges = new ArrayList<>(120);
        for (int[] f : faces) {
            addEdge(edgeKeys, edges, f[0], f[1]);
            addEdge(edgeKeys, edges, f[1], f[2]);
            addEdge(edgeKeys, edges, f[2], f[0]);
        }
        VERTICES = verts.toArray(Vector3f[]::new);
        EDGES = edges.toArray(int[][]::new);
        FACES = faces.toArray(int[][]::new);
        FACE_NORMALS = new Vector3f[FACES.length];
        for (int i = 0; i < FACES.length; i++) {
            int[] f = FACES[i];
            FACE_NORMALS[i] = new Vector3f(VERTICES[f[0]]).add(VERTICES[f[1]]).add(VERTICES[f[2]]).normalize();
        }
    }

    private static int midpoint(List<Vector3f> verts, Map<Long, Integer> cache, int a, int b) {
        long key = ((long)Math.min(a, b) << 32) | Math.max(a, b);
        return cache.computeIfAbsent(key, k -> {
            Vector3f m = new Vector3f(verts.get(a)).add(verts.get(b)).normalize();
            verts.add(m);
            return verts.size() - 1;
        });
    }

    private static void addEdge(Set<Long> seen, List<int[]> out, int a, int b) {
        int lo = Math.min(a, b), hi = Math.max(a, b);
        long key = ((long)lo << 32) | hi;
        if (seen.add(key)) out.add(new int[]{lo, hi});
    }

    private GeodesicShell() {}
}
