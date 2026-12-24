package dev.modmind.unbound_integration.compat;

import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * Runtime reflection bridge between Shipping Box 1.3.2 and ViScriptShop 1.2.5+.
 * Lives outside the mixin package so Sponge Mixin never blocks classloading.
 */
public final class ShippingBoxViScriptBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("UnboundShippingCompat");

    private static volatile boolean initialized;
    private static Method getMoneyMethod;
    private static Method addMoneyMethod;
    private static boolean addMoneyTakesDouble;

    private ShippingBoxViScriptBridge() {}

    private static void init() {
        if (initialized) return;
        synchronized (ShippingBoxViScriptBridge.class) {
            if (initialized) return;
            try {
                Class<?> utilClass = Class.forName("com.viscriptshop.util.ViScriptShopServerUtil");
                getMoneyMethod = utilClass.getMethod("getMoney", ServerPlayer.class);
                try {
                    addMoneyMethod = utilClass.getMethod("addMoney", ServerPlayer.class, double.class);
                    addMoneyTakesDouble = true;
                } catch (NoSuchMethodException e) {
                    addMoneyMethod = utilClass.getMethod("addMoney", ServerPlayer.class, int.class);
                    addMoneyTakesDouble = false;
                }
                LOGGER.info("[UnboundShippingCompat] Bridged ShippingBox -> ViScriptShopServerUtil (double={})",
                        addMoneyTakesDouble);
            } catch (Throwable t) {
                LOGGER.warn("[UnboundShippingCompat] ViScriptShopServerUtil unavailable: {}", t.toString());
                getMoneyMethod = null;
                addMoneyMethod = null;
            }
            initialized = true;
        }
    }

    public static boolean isAvailable() {
        init();
        return getMoneyMethod != null && addMoneyMethod != null;
    }

    public static boolean addMoney(ServerPlayer player, int amount) {
        init();
        if (addMoneyMethod == null || player == null) return false;
        try {
            if (addMoneyTakesDouble) {
                addMoneyMethod.invoke(null, player, (double) amount);
            } else {
                addMoneyMethod.invoke(null, player, amount);
            }
            return true;
        } catch (Throwable t) {
            LOGGER.warn("[UnboundShippingCompat] Failed to addMoney({}, {}): {}",
                    player.getScoreboardName(), amount, t.toString());
            return false;
        }
    }

    public static int getMoney(ServerPlayer player) {
        init();
        if (getMoneyMethod == null || player == null) return 0;
        try {
            Object result = getMoneyMethod.invoke(null, player);
            if (result instanceof Number num) {
                return (int) Math.floor(num.doubleValue());
            }
            return 0;
        } catch (Throwable t) {
            LOGGER.warn("[UnboundShippingCompat] Failed to getMoney({}): {}",
                    player.getScoreboardName(), t.toString());
            return 0;
        }
    }
}
