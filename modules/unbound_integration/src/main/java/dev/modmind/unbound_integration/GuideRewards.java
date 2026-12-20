package dev.modmind.unbound_integration;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static dev.modmind.unbound_integration.GuideData.Wallet;
import static dev.modmind.unbound_integration.GuideModel.*;

final class GuideRewards {
    private static final String KEY = "unbound_integration:guide_wallet_v1";
    private record Personal(UUID owner, Wallet wallet) {}

    enum Result {
        SUCCESS("已领取"), LOCKED("当前不可领取"), ALREADY("本人已领过"), SPACE("背包空间不足或物品不可用"),
        CONFLICT("奖励与待结算记录冲突，请联系管理员"),
        STALE("会话或任务已变化，请刷新"), BUSY("操作过快，请稍后重试");
        final String message;
        Result(String message) { this.message = message; }
    }

    /** 物品与个人收据保存在同一份玩家 NBT，镜像仅用于离线查看。原版重生会保留 PlayerPersisted。 */
    static void login(ServerPlayer player, GuideData data) {
        var person = data.player(player.getUUID());
        var saved = readWallet(player.getPersistentData(), player.getUUID(), person.wallet);
        if (!saved.equals(person.wallet)) {
            person.wallet = saved;
            data.setDirty();
        }
    }

    static Wallet readWallet(CompoundTag root, UUID actor, Wallet mirror) {
        if (root.contains(Player.PERSISTED_NBT_TAG) && !root.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND))
            throw new IllegalStateException("玩家持久化数据无效");
        CompoundTag tag = root.getCompound(Player.PERSISTED_NBT_TAG);
        Wallet loaded = new Wallet();
        if (tag.contains(KEY)) {
            Personal saved = GuideData.decode(tag.getByteArray(KEY), Personal.class);
            if (!actor.equals(saved.owner()) || saved.wallet() == null) throw new IllegalStateException("收据归属无效");
            loaded = saved.wallet();
        }
        if (!loaded.claimed().containsAll(mirror.claimed()) || !loaded.permissions().containsAll(mirror.permissions()))
            throw new IllegalStateException("玩家档与已结算收据不一致，暂停领奖");
        for (var entry : mirror.pending().entrySet()) {
            if (loaded.claimed().contains(entry.getKey())) continue;
            var pending = loaded.pending().putIfAbsent(entry.getKey(),entry.getValue());
            if (pending != null && !pending.equals(entry.getValue())) throw new IllegalStateException("未结算奖励冲突");
        }
        return loaded;
    }

    static void writeWallet(CompoundTag root, UUID actor, Wallet wallet) {
        CompoundTag tag = root.getCompound(Player.PERSISTED_NBT_TAG);
        tag.putByteArray(KEY, GuideData.encode(new Personal(actor,wallet)));
        root.put(Player.PERSISTED_NBT_TAG,tag);
    }

    static boolean registered(String type, String id) {
        var key = ResourceLocation.parse(id);
        var item = BuiltInRegistries.ITEM.getOptional(key).orElse(Items.AIR);
        if (item == Items.AIR) return false;
        if (!type.equals("blueprint")) return true;
        return Arrays.stream(key.getPath().split("[./_-]")).anyMatch(s -> s.equals("blueprint") || s.equals("schematic"))
                || item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID,"blueprints")));
    }

    // Older saves may contain a reserved reward list. Keep the node receipt and conflict check.
    private static Reward migrateReward(Reward reward) {
        return reward.type().equals("coin") ? new Reward("item","minecraft:emerald",reward.amount()) : reward;
    }

    interface Payout {
        boolean stage(Reward reward);
        /** 必须先验证全部槽位，失败时不改动任一槽位。 */
        boolean commit();
    }

    static Result settle(Progress progress, Wallet wallet, Payout payout,
                         BooleanSupplier current, Consumer<Wallet> save) {
        if (progress == null) return Result.LOCKED;
        var node = progress.node();
        String id = node.id();
        if (wallet.claimed().contains(id)) return Result.ALREADY;
        if (progress.status() != Status.READY || node.rewards().isEmpty()) return Result.LOCKED;
        List<Reward> pending = wallet.pending().get(id);
        if (pending != null && !pending.stream().map(GuideRewards::migrateReward).toList().equals(node.rewards())) return Result.CONFLICT;
        Set<String> permissions = new HashSet<>(wallet.permissions());
        for (var r : node.rewards()) {
            switch (r.type()) {
                case "permission" -> permissions.add(r.id());
                case "item", "blueprint" -> { if (!payout.stage(r)) return Result.SPACE; }
                default -> { return Result.CONFLICT; }
            }
        }
        Set<String> claimed = new HashSet<>(wallet.claimed());
        claimed.add(id);
        var other = new HashMap<>(wallet.pending());
        other.remove(id);
        var finished = new Wallet(claimed, permissions, other);
        if (!current.getAsBoolean()) return Result.STALE;
        if (!payout.commit()) return Result.SPACE;
        save.accept(finished);
        return Result.SUCCESS;
    }

    /** -1 为物品或组件不兼容，0 为空槽，正数为同组件原堆数。先合堆，再分新槽。 */
    static int[] allocate(int[] before, int limit, int count) {
        if (limit <= 0 || count <= 0) return null;
        int[] after = before.clone();
        for (int pass = 0; pass < 2 && count > 0; pass++) {
            for (int i = 0; i < after.length && count > 0; i++) {
                if (pass == 0 ? before[i] <= 0 : before[i] != 0) continue;
                int moved = Math.min(count, limit - before[i]);
                if (moved > 0) {
                    after[i] += moved;
                    count -= moved;
                }
            }
        }
        return count == 0 ? after : null;
    }

    static Result claim(ServerPlayer player, Progress progress, GuideData data, BooleanSupplier current) {
        UUID actor = player.getUUID();
        var inventory = player.getInventory();
        var person = data.player(actor);
        var original = inventory.items.stream().map(ItemStack::copy).toList();
        var staged = original.stream().map(ItemStack::copy).toArray(ItemStack[]::new);
        var result = settle(progress, person.wallet, new Payout() {
            @Override public boolean stage(Reward reward) {
                if (!registered(reward.type(),reward.id())) return false;
                ItemStack gift = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(reward.id())));
                if (GuideModel.FINALE.equals(progress.node().id()) && gift.is(Items.AMETHYST_SHARD)) {
                    gift.set(DataComponents.CUSTOM_NAME,Component.literal("无垠 · 归航星印"));
                    gift.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
                    gift.set(DataComponents.LORE,new ItemLore(List.of(
                            Component.literal("献给开拓者 " + player.getGameProfile().getName()),
                            Component.literal("你把一颗恒星的光，带回了第一盏灯下。"))));
                }
                int[] before = new int[staged.length];
                for (int i = 0; i < staged.length; i++) {
                    var stack = staged[i];
                    before[i] = stack.isEmpty() ? 0
                            : ItemStack.isSameItemSameComponents(stack,gift) ? stack.getCount() : -1;
                }
                int[] after = allocate(before,inventory.getMaxStackSize(gift),(int)reward.amount());
                if (after == null) return false;
                for (int i = 0; i < staged.length; i++)
                    if (after[i] != before[i]) staged[i] = gift.copyWithCount(after[i]);
                return true;
            }
            @Override public boolean commit() {
                if (inventory.items.size() != staged.length) return false;
                for (int i = 0; i < staged.length; i++)
                    if (!ItemStack.matches(original.get(i),inventory.items.get(i))) return false;
                for (int i = 0; i < staged.length; i++)
                    if (!ItemStack.matches(original.get(i),staged[i])) inventory.items.set(i, staged[i]);
                return true;
            }
        }, current, wallet -> {
            writeWallet(player.getPersistentData(),actor,wallet);
            person.wallet = wallet;
            data.setDirty();
        });
        if (result == Result.SUCCESS) {
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
        }
        return result;
    }
}
