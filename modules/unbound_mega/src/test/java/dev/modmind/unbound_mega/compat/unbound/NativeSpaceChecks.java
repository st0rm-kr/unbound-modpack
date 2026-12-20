package dev.modmind.unbound_mega.compat.unbound;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

public final class NativeSpaceChecks {
    private static void require(String owner,String name,String desc,boolean isStatic) throws Exception {
        var node=new ClassNode();
        try(var in=NativeSpaceChecks.class.getResourceAsStream("/me/moltea/unbound/client/space/"+owner+".class")) {
            new ClassReader(in).accept(node,ClassReader.SKIP_CODE);
        }
        if(node.methods.stream().noneMatch(m->m.name.equals(name) && m.desc.equals(desc)
                && ((m.access&Opcodes.ACC_STATIC)!=0)==isStatic)) throw new AssertionError(owner+"."+name+desc);
    }
    public static void run() throws Exception {
        String body="Lme/moltea/unbound/space/SpaceMap$Body;", ship="Lme/moltea/unbound/space/ShipEntity;";
        String level="Lnet/minecraft/client/multiplayer/ClientLevel;", component="Lnet/minecraft/network/chat/Component;";
        String pos="Lnet/minecraft/world/phys/Vec3;";
        require("ShipTargets","candidates","("+level+")Ljava/util/List;",true);
        require("SpaceZoom","kind","("+body+ship+")"+component,true);
        require("SpaceZoom","verdict","("+ship+body+"D)[Ljava/lang/Object;",true);
        require("SystemMapScreen","gather","()Ljava/util/List;",false);
        require("SystemMapScreen","idOf","("+body+")Ljava/lang/String;",true);
        require("SystemMapScreen$Item","<init>","(Ljava/lang/String;Lme/moltea/unbound/client/space/SystemMapScreen$Kind;"
                +pos+"DI"+component+component+"Ljava/util/function/Supplier;IJ"+body+")V",false);
        require("SpaceEye","space","("+level+")Lnet/minecraft/resources/ResourceKey;",true);
        require("SpaceEye","position","()"+pos,true);
        require("SpaceEye","orient","(Lorg/joml/Matrix4f;)Lorg/joml/Matrix4f;",true);
        require("SpaceEye","toSpace","(Lorg/joml/Vector3f;)Lorg/joml/Vector3f;",true);
        System.out.println("ROUND6_NATIVE_OK 8 hooks, map ID and item constructor");
    }
}
