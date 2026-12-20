package dev.modmind.unbound_integration.client;

import com.mojang.logging.LogUtils;
import dev.modmind.unbound_integration.GuideModel.Link;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.function.Consumer;

/** Only public entry points. No optional type appears in a class literal or descriptor. */
final class GuideLinks {
    static final String JOURNAL = "me.moltea.unbound.client.gui.JournalScreen";
    static final String FRAME = "me.moltea.unbound.client.gui.JournalFrame";
    private static final String API = "mezz.jei.api.";
    private GuideLinks() {}

    static boolean journal(Screen screen) {
        return screen != null && JOURNAL.equals(screen.getClass().getName());
    }

    static void open(Link link, Screen origin, Consumer<String> error) {
        Minecraft mc = Minecraft.getInstance();
        String title = GuideText.link(link);
        try {
            switch (link.type()) {
                case "planet" -> journalTab("BODIES",link.id(),origin,error);
                case "ponder", "jei" -> {
                    ItemStack stack = GuideText.stack(link.id());
                    if (stack.isEmpty()) {
                        error.accept(title + "失败，目标物品未注册");
                        return;
                    }
                    if (link.type().equals("ponder")) {
                        Class<?> ui = Class.forName("net.createmod.ponder.foundation.ui.PonderUI");
                        Object result = ui.getMethod("of",ItemStack.class).invoke(null,stack);
                        if (result instanceof Screen screen) mc.setScreen(screen);
                        else error.accept("此物品没有可用的思索场景");
                    } else if (!recipe(stack)) error.accept("JEI 尚未就绪或没有此物品的产出配方");
                }
                default -> error.accept("暂不支持此链接");
            }
        } catch (ClassNotFoundException | NoClassDefFoundError absent) {
            error.accept(title + "不可用，缺少" + (link.type().equals("jei") ? " JEI" : "思索组件"));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException problem) {
            LogUtils.getLogger().warn("[U16] {} 跳转失败",title,problem);
            error.accept(title + "失败，请检查联动版本或稍后重试");
        }
    }

    // Query through public JEI interfaces even when their implementation classes are non-public.
    private static boolean recipe(ItemStack stack) throws ReflectiveOperationException {
        Object runtime = Class.forName("mezz.jei.common.Internal").getMethod("getJeiRuntime").invoke(null);
        if (runtime instanceof Optional<?> opt) runtime = opt.orElse(null);
        if (runtime == null) return false;
        Class<?> api = Class.forName(API+"runtime.IJeiRuntime");
        var getHelpers = api.getMethod("getJeiHelpers");
        var getFactory = getHelpers.getReturnType().getMethod("getFocusFactory");
        Object factory = getFactory.invoke(getHelpers.invoke(runtime));
        Class<?> role = Class.forName(API+"recipe.RecipeIngredientRole");
        Object type = Class.forName(API+"constants.VanillaTypes").getField("ITEM_STACK").get(null);
        Object focus = getFactory.getReturnType()
            .getMethod("createFocus",role,Class.forName(API+"ingredients.IIngredientType"),Object.class)
            .invoke(factory,role.getField("OUTPUT").get(null),type,stack);
        var getGui = api.getMethod("getRecipesGui");
        Object gui = getGui.invoke(runtime);
        Screen before = Minecraft.getInstance().screen;
        Object shown = getGui.getReturnType().getMethod("show",Class.forName(API+"recipe.IFocus"))
            .invoke(gui,focus);
        return !Boolean.FALSE.equals(shown) && Minecraft.getInstance().screen != before;
    }

    static void journalTab(String name, String planet, Screen origin, Consumer<String> error) {
        Minecraft mc = Minecraft.getInstance();
        Screen before = mc.screen;
        try {
            Class<?> journal = Class.forName(JOURNAL);
            Class<?> tab = Class.forName(FRAME+"$Tab");
            Object target = tab.getField(name).get(null);
            var show = journal.getMethod("show",tab);
            Screen next = journal(origin) ? origin : (Screen) journal.getConstructor().newInstance();
            mc.setScreen(next);
            if (mc.screen != next) {
                error.accept("星辰日志未能打开");
                return;
            }
            show.invoke(next,target);
            if (planet != null) {
                // showNode is a PATH action. BODIES owns discovery and has no verified focus API.
                GuideClient.planetHint(next,GuideText.world(planet));
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException problem) {
            if (mc.screen != before && journal(mc.screen)) mc.setScreen(before);
            LogUtils.getLogger().warn("[U16] 原生日志跳转失败",problem);
            error.accept(problem instanceof ClassNotFoundException ? "未安装星辰日志组件" : "星辰日志接口不可用，请核对无垠版本");
        }
    }
}
