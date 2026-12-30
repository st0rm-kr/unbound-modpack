package dev.modmind.unbound_integration.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.LivingEntity;
import net.yirmiri.dungeonsdelight.common.util.misc.RottenHeartData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 修复 Dungeon's Delight 1.5.2 的 RottenHeartManager 线程安全恶性 Bug：
 * 原版使用非线程安全的 static WeakHashMap，在单人集成服下 Server thread 与
 * 客户端 Render thread 并发创建 LivingEntity（调用 setHealth）会导致
 * WeakHashMap 并发扩容成环，进而使 Server thread 永久卡死在 WeakHashMap.get 死循环中
 * （表现为玩家可移动但点击方块无响应、保存退出永久卡死）。
 */
@Pseudo
@Mixin(targets = "net.yirmiri.dungeonsdelight.common.util.misc.RottenHeartManager", remap = false)
public abstract class DungeonsDelightRottenHeartSyncMixin {
    @Unique
    private static final Object UNBOUND$LOCK = new Object();
    @Unique
    private static final AtomicBoolean UNBOUND$LOGGED = new AtomicBoolean(false);
    @Unique
    private static final Logger UNBOUND$LOGGER = LoggerFactory.getLogger("UnboundFix");

    @WrapMethod(method = "get", require = 0)
    private static RottenHeartData unbound$syncGet(LivingEntity entity, Operation<RottenHeartData> original) {
        if (UNBOUND$LOGGED.compareAndSet(false, true)) {
            UNBOUND$LOGGER.info("[UnboundFix] Thread-safe guard active for Dungeon's Delight RottenHeartManager.get/save");
        }
        synchronized (UNBOUND$LOCK) {
            return original.call(entity);
        }
    }

    @WrapMethod(method = "save", require = 0)
    private static void unbound$syncSave(LivingEntity entity, Operation<Void> original) {
        synchronized (UNBOUND$LOCK) {
            original.call(entity);
        }
    }
}
