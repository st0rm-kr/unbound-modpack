package dev.modmind.unbound_integration.client;

import dev.modmind.unbound_integration.GuideModel.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.regex.Pattern;

final class GuideText {
    private GuideText() {}
    private static final Pattern RESOURCE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    static ItemStack stack(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) return ItemStack.EMPTY;
        return BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    static String item(String id, String fallback) {
        if (id.equals(dev.modmind.unbound_integration.PackJournal.ITEM)) return "无垠日志";
        if (id.equals("unbound:star_journal")) return "星辰日志";
        ItemStack stack = stack(id);
        if (stack.isEmpty()) return fallback;
        String text = stack.getHoverName().getString();
        return text.equals(stack.getDescriptionId()) || RESOURCE.matcher(text).find() ? fallback : text;
    }

    static String world(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "主世界";
            case "minecraft:the_nether" -> "下界";
            case "minecraft:the_end" -> "末地";
            case "unbound:moon" -> "月球";
            case "unbound:mars" -> "火星";
            case "unbound:solar_system" -> "太阳系";
            case "unbound:interstellar" -> "星际空间";
            case "unbound_mega:orbital_space" -> "轨道空间";
            case "unbound_mega:ringworld" -> "环世界";
            default -> translate("dimension.", id, "目标星球");
        };
    }

    private static String translate(String prefix, String id, String fallback) {
        String key = prefix + id.replace(':','.').replace('/','.');
        return I18n.exists(key) ? I18n.get(key) : fallback;
    }

    static String clean(String text) {
        return RESOURCE.matcher(text).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(
            item(m.group(), world(m.group()).equals("目标星球") ? "目标" : world(m.group()))));
    }

    static String goal(Node node, Goal g) {
        return dev.modmind.unbound_integration.PackJournal.welcomeGoal(node.id(),g)
                ? "持有过 无垠日志或星辰日志" : goal(g);
    }

    static String goal(Goal g) {
        return switch (g.type()) {
            case "item" -> "持有过 " + item(g.id(),"目标物品");
            case "craft" -> "合成 " + item(g.id(),"目标物品");
            case "use" -> "亲自使用 " + item(g.id(),"目标物品");
            case "meal" -> "在月球吃完 " + item(g.id(),"餐点");
            case "dimension" -> "抵达 " + world(g.id());
            case "advancement" -> {
                var connection = Minecraft.getInstance().getConnection();
                var key = ResourceLocation.tryParse(g.id());
                var entry = connection == null || key == null ? null : connection.getAdvancements().get(key);
                yield "达成进度 · " + (entry == null ? "指定成就" : entry.value().display()
                    .map(display -> display.getTitle().getString()).orElse("指定成就"));
            }
            default -> "未知目标";
        };
    }

    private static String permission(String id) {
        if (id.equals("guide:unbound")) return "无垠 · 永久通关纪念";
        return id.equals("guide:lunar") ? "月球开拓授权" : translate("permission.",id,"开拓授权");
    }

    static String rewardHeading(Progress progress) {
        if (progress.node().rewards().isEmpty()) return "奖励";
        if (progress.claimed()) return "个人奖励 · 已领取";
        return progress.status() == Status.READY ? "个人奖励 · 可领取" : "个人奖励 · 未达成";
    }

    static String reward(Node node, Reward r) {
        if (r.type().equals("permission") && r.id().equals("guide:"+node.id().replace('.','_')))
            return "纪念章 · "+node.title()+"（仅作留念）";
        if (dev.modmind.unbound_integration.GuideModel.FINALE.equals(node.id()) && r.id().equals("minecraft:amethyst_shard"))
            return "无垠 · 归航星印 × "+r.amount();
        return reward(r);
    }

    static String reward(Reward r) {
        return switch (r.type()) {
            case "permission" -> permission(r.id());
            case "blueprint" -> "图纸 · " + item(r.id(),"工程蓝图") + " × " + r.amount();
            default -> item(r.id(),"物品奖励") + " × " + r.amount();
        };
    }

    static String link(Link l) {
        return switch (l.type()) {
            case "jei" -> "查配方";
            case "ponder" -> "思索";
            case "planet" -> "星球资料";
            default -> "未知链接";
        };
    }

    static String hint(Link l) {
        return switch (l.type()) {
            case "jei" -> "JEI 配方 · " + item(l.id(),"指定物品");
            case "ponder" -> "机械动力思索 · " + item(l.id(),"指定物品");
            case "planet" -> "世界 · " + world(l.id()) + "（需观测）";
            default -> "未知链接";
        };
    }

    static String status(Status status) {
        return switch (status) {
            case READY -> "待领取";
            case COMPLETE -> "已完成";
            case LOCKED -> "未解锁";
            case ACTIVE -> "可进行";
            case HIDDEN -> "未发现";
        };
    }
}
