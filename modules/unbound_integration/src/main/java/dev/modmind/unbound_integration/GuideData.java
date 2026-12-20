package dev.modmind.unbound_integration;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static dev.modmind.unbound_integration.GuideModel.Reward;

/** 兼容原有个人奖励和进度。旧存档的额外字段由 Gson 忽略。 */
final class GuideData extends SavedData {
    static final String NAME = "unbound_integration_guide";

    record Wallet(Set<String> claimed, Set<String> permissions, Map<String,List<Reward>> pending) {
        Wallet() { this(new HashSet<>(), new HashSet<>(), new HashMap<>()); }
        Wallet {
            if (!claimed.stream().allMatch(GuideBook::stable) || !permissions.stream().allMatch(GuideBook::permission)
                    || !pending.keySet().stream().allMatch(GuideBook::stable) || !Collections.disjoint(claimed, pending.keySet()))
                throw new IllegalArgumentException("领奖记录异常");
        }
    }

    static final class Person {
        final Map<String, Long> scores = new HashMap<>();
        Wallet wallet = new Wallet();
        boolean opened;
        String tracked = "";
    }

    private record State(Map<UUID, Person> people) {}
    private final State state;
    private final RuntimeException error;

    GuideData() { this(new State(new HashMap<>()), null); }
    private GuideData(State state, RuntimeException error) {
        this.state = state;
        this.error = error;
    }

    void check() {
        if (error != null) throw new IllegalStateException("U16 存档损坏或版本不兼容，停止写入", error);
    }

    Person find(UUID actor) {
        check();
        return state.people.get(actor);
    }

    Person player(UUID actor) {
        check();
        return state.people.computeIfAbsent(actor, key -> {
            setDirty();
            return new Person();
        });
    }

    void observe(UUID actor, String type, String id, long n) {
        if (n <= 0) return;
        var scores = player(actor).scores;
        String key = type + "/" + id;
        long old = scores.getOrDefault(key, 0L);
        long next = type.equals("craft") ? old + Math.min(n, Long.MAX_VALUE - old) : Math.max(old, n);
        if (next != old) {
            scores.put(key, next);
            setDirty();
        }
    }

    static boolean lunarDish(String id) {
        return id.equals("farmersdelight:fried_rice") || id.equals("minecraft:pumpkin_pie");
    }

    void finishedMeal(UUID actor, String dimension, String id) {
        if (!lunarDish(id)) return;
        observe(actor,"use",id,1);
        if (dimension.equals("unbound:moon")) observe(actor,"meal",id,1);
    }

    void restoreStat(UUID actor, String type, String item, int total) {
        if (total <= 0) return;
        if (type.equals("use")) observe(actor,type,item,1);
        if (type.equals("craft") && total > player(actor).scores.getOrDefault("craft/"+item,0L)) {
            player(actor).scores.put("craft/"+item,(long)total);
            setDirty();
        }
    }

    static GuideData load(CompoundTag tag, HolderLookup.Provider registries) {
        try {
            if (!tag.contains("schema", Tag.TAG_INT) || tag.getInt("schema") != 1) throw new IllegalArgumentException("未知版本");
            State state = decode(tag.getByteArray("data"), State.class);
            state.people.forEach((actor,p) -> {
                Objects.requireNonNull(actor);
                Objects.requireNonNull(p.wallet);
                Objects.requireNonNull(p.tracked);
                if (p.scores.values().stream().anyMatch(n -> n < 0))
                    throw new IllegalArgumentException("个人进度异常");
            });
            return new GuideData(state, null);
        } catch (RuntimeException failure) {
            return new GuideData(null, failure);
        }
    }

    static byte[] encode(Object value) { return GuideBook.JSON.toJson(value).getBytes(StandardCharsets.UTF_8); }
    static <T> T decode(byte[] bytes, Class<T> type) {
        return Objects.requireNonNull(GuideBook.JSON.fromJson(new String(bytes, StandardCharsets.UTF_8), type));
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        check();
        tag.putInt("schema", 1);
        tag.putByteArray("data", encode(state));
        return tag;
    }
}
