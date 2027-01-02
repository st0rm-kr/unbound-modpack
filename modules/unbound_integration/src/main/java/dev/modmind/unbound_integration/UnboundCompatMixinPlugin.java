package dev.modmind.unbound_integration;

import java.util.List;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import static org.objectweb.asm.Opcodes.*;

/**
 * Surgical cross-mod compatibility plugin for UNBOUND culinary expansion:
 * 1. Restores legacy Farmer's Delight ModTags.CABBAGE_ROLL_INGREDIENTS for Youkai's Homecoming 3.0.8 on FD 1.3.4+.
 * 2. Guards Muffin's Thai's Delight's BlockEntityTypeMixin against Placebo's DeferredSet (Apotheosis & HNN).
 */
public final class UnboundCompatMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".MuffinsServerPayloadMixin")) {
            var mods = FMLLoader.getLoadingModList();
            return FMLLoader.getDist() == Dist.DEDICATED_SERVER && mods != null
                    && mods.getModFileById("muffins_ovenapi") != null;
        }
        if (mixinClassName.endsWith(".DysonRailEjectorSyncMixin")
                || mixinClassName.endsWith(".DysonRailEjectorRenderMixin")
                || mixinClassName.endsWith(".DysonSkyRenderMixin")) {
            var mods = FMLLoader.getLoadingModList();
            return mods != null && mods.getModFileById("dysoncubeproject") != null;
        }
        return !mixinClassName.endsWith(".ShippingBoxMenuMixin") || FMLLoader.getDist() == Dist.DEDICATED_SERVER;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() { return null; }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".ShippingBoxMenuMixin")) {
            useInventoryLevel(targetClass);
        }
        if ("dev.modmind.unbound_integration.mixin.FarmersDelightModTagsCompatMixin".equals(mixinClassName)
                && "vectorwing.farmersdelight.common.tag.ModTags".equals(targetClassName)) {
            restoreFarmersDelightCabbageRollTag(targetClass);
        }
    }

    // Shipping Box 1.3.2: the verifier resolves ClientLevel even when only the server
    // constructor is used. Resolve the level from the menu owner in the network overload.
    private static void useInventoryLevel(ClassNode node) {
        String level = "Lnet/minecraft/world/level/Level;";
        String player = "net/minecraft/world/entity/player/Player";
        for (var method : node.methods) {
            boolean network = method.name.equals("<init>") && method.desc.equals(
                    "(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/RegistryFriendlyByteBuf;)V");
            if (!network && !method.name.equals("findBlockEntity")) continue;
            var code = method.instructions;
            for (var insn : code.toArray()) {
                if (network && insn instanceof MethodInsnNode call && call.name.equals("<init>")
                        && call.owner.equals(node.superName)) {
                    var initialize = new InsnList();
                    initialize.add(new VarInsnNode(ALOAD, 0));
                    initialize.add(new VarInsnNode(ALOAD, 2));
                    initialize.add(new FieldInsnNode(GETFIELD, "net/minecraft/world/entity/player/Inventory",
                            "player", "L" + player + ";"));
                    initialize.add(new MethodInsnNode(INVOKEVIRTUAL, player, "level", "()" + level, false));
                    initialize.add(new FieldInsnNode(PUTFIELD, node.name, "menuLevel", level));
                    code.insert(insn, initialize);
                }
                if (insn instanceof FieldInsnNode field && field.owner.equals("net/minecraft/client/Minecraft")
                        && field.name.equals("level") && field.getPrevious() instanceof MethodInsnNode call
                        && call.name.equals("getInstance") && call.owner.equals(field.owner)) {
                    code.set(call, new VarInsnNode(ALOAD, 0));
                    code.set(field, new FieldInsnNode(GETFIELD, node.name, "menuLevel", level));
                }
            }
        }
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (!"dev.modmind.unbound_integration.mixin.BlockEntityTypeDeferredSetGuardMixin".equals(mixinClassName)) {
            return;
        }
        for (MethodNode m : targetClass.methods) {
            if (m.name != null && m.name.endsWith("$muffins$init")) {
                LabelNode continueLabel = new LabelNode();
                InsnList guard = new InsnList();
                guard.add(new VarInsnNode(ALOAD, 2));
                guard.add(new JumpInsnNode(IFNULL, continueLabel));
                guard.add(new VarInsnNode(ALOAD, 2));
                guard.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Object", "getClass", "()Ljava/lang/Class;", false));
                guard.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Class", "getName", "()Ljava/lang/String;", false));
                guard.add(new LdcInsnNode("DeferredSet"));
                guard.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/String", "endsWith", "(Ljava/lang/String;)Z", false));
                guard.add(new JumpInsnNode(IFEQ, continueLabel));
                guard.add(new InsnNode(RETURN));
                guard.add(continueLabel);
                m.instructions.insert(guard);
            }
        }
    }

    private static void restoreFarmersDelightCabbageRollTag(ClassNode node) {
        for (FieldNode f : node.fields) {
            if ("CABBAGE_ROLL_INGREDIENTS".equals(f.name)) {
                return;
            }
        }
        node.fields.add(new FieldNode(
                ACC_PUBLIC | ACC_STATIC | ACC_FINAL,
                "CABBAGE_ROLL_INGREDIENTS",
                "Lnet/minecraft/tags/TagKey;",
                "Lnet/minecraft/tags/TagKey<Lnet/minecraft/world/item/Item;>;",
                null
        ));
        for (MethodNode m : node.methods) {
            if ("<clinit>".equals(m.name) && "()V".equals(m.desc)) {
                for (var insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn.getOpcode() == RETURN) {
                        InsnList init = new InsnList();
                        init.add(new LdcInsnNode("cabbage_roll_ingredients"));
                        init.add(new MethodInsnNode(
                                INVOKESTATIC,
                                "vectorwing/farmersdelight/common/tag/ModTags",
                                "modItemTag",
                                "(Ljava/lang/String;)Lnet/minecraft/tags/TagKey;",
                                false
                        ));
                        init.add(new FieldInsnNode(
                                PUTSTATIC,
                                "vectorwing/farmersdelight/common/tag/ModTags",
                                "CABBAGE_ROLL_INGREDIENTS",
                                "Lnet/minecraft/tags/TagKey;"
                        ));
                        m.instructions.insertBefore(insn, init);
                        break;
                    }
                }
                return;
            }
        }
    }
}
