package dev.modmind.unbound_integration.client;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Bridges Just Enough Characters (jecharacters) pinyin matching into custom mod search boxes
 * such as Hands-On / Diegesis 3D recipe books.
 */
public final class PinyinSearchHelper {
    private static volatile boolean initialized;
    private static volatile Method matchContains;

    private PinyinSearchHelper() {}

    public static boolean matchesWithPinyin(String query, String name, String id) {
        if (query == null) return true;
        String trimmed = query.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) return true;

        String safeName = name == null ? "" : name;
        String safeId = id == null ? "" : id;
        String haystack = (safeName + " " + safeId).toLowerCase(Locale.ROOT);

        String[] tokens = trimmed.split("\\s+");
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            if (haystack.contains(token)) continue;
            if (!pinyinContains(safeName, token)) return false;
        }
        return true;
    }

    private static boolean pinyinContains(String text, String query) {
        if (text.isEmpty() || query.isEmpty()) return false;
        Method m = resolveMatchContains();
        if (m == null) return false;
        try {
            Object result = m.invoke(null, text, query);
            return Boolean.TRUE.equals(result);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Method resolveMatchContains() {
        if (!initialized) {
            synchronized (PinyinSearchHelper.class) {
                if (!initialized) {
                    try {
                        Class<?> matchClass = Class.forName("me.towdium.jecharacters.utils.Match");
                        matchContains = matchClass.getMethod("contains", String.class, CharSequence.class);
                    } catch (Throwable ignored) {
                        matchContains = null;
                    } finally {
                        initialized = true;
                    }
                }
            }
        }
        return matchContains;
    }
}
