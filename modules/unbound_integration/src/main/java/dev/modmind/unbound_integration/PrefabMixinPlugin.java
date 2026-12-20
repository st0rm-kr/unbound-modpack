package dev.modmind.unbound_integration;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.objectweb.asm.Opcodes.*;

/** 只动态追加已核实的专服补丁，保持配置中原有的 Mixin 不变。 */
public final class PrefabMixinPlugin implements IMixinConfigPlugin {
    // 发行文件 3.0.0 的 NeoForge 元数据仍为 2.7.1，不能仅按版本号匹配。
    private static final String SHA256 = "6fd777f166642d7faeeaa80dbc149ae1c3fdf07d1d2bb36c617413a5315eaf34";
    private static final String MIXIN = "PrefabPreferencesMixin";
    private static final String TARGET = "com.prefab.addon.config.PlayerPreferences";
    private static final String PATHS = "net/neoforged/fml/loading/FMLPaths";
    private boolean selected;

    @Override
    public List<String> getMixins() {
        var mods = FMLLoader.getLoadingModList();
        return select(FMLLoader.getDist(), mods == null ? id -> null : mods::getModFileById);
    }

    List<String> select(Dist side, Function<String, IModFileInfo> lookup) {
        selected = matches(side, lookup);
        return selected ? List.of(MIXIN) : List.of();
    }

    private static boolean matches(Dist side, Function<String, IModFileInfo> lookup) {
        if (side != Dist.DEDICATED_SERVER) return false;
        var addon = lookup.apply("prefab_custom_addon");
        if (addon == null || !"2.7.1".equals(addon.versionString())) return false;

        // 只在 Mixin 选取阶段读取一次原始 JAR，不在玩家登录时做磁盘校验。
        var path = addon.getFile().getFilePath();
        try (var input = new DigestInputStream(Files.newInputStream(path), MessageDigest.getInstance("SHA-256"))) {
            input.transferTo(OutputStream.nullOutputStream());
            return SHA256.equals(HexFormat.of().formatHex(input.getMessageDigest().digest()));
        } catch (IOException | SecurityException | NoSuchAlgorithmException unavailable) {
            // 无法核对的文件不启用兼容，保留附属的原行为。
            return false;
        }
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if (!selected || !("dev.modmind.unbound_integration.mixin." + MIXIN).equals(mixin)
                || !TARGET.equals(target) || !TARGET.replace('.', '/').equals(node.name)) return;
        for (var method : node.methods) {
            if (method.access != (ACC_PRIVATE | ACC_STATIC) || !"resolveGameDir".equals(method.name)
                    || !"()Ljava/nio/file/Path;".equals(method.desc)) continue;

            // HEAD 取消仍会让 ModLauncher 在计算帧时解析客户端类型。只留下原回退路径。
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            method.visibleLocalVariableAnnotations = null;
            method.invisibleLocalVariableAnnotations = null;
            method.visitFieldInsn(GETSTATIC, PATHS, "GAMEDIR", "L" + PATHS + ";");
            method.visitMethodInsn(INVOKEVIRTUAL, PATHS, "get", "()Ljava/nio/file/Path;", false);
            method.visitInsn(ARETURN);
            method.visitMaxs(1, 0);
            return;
        }
    }

    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> others) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
