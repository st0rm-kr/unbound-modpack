package dev.modmind.pocketbosses;

import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class RevivalAltarBlockEntity extends BlockEntity {
    public static final int DURATION=100;
    private ItemStack core=ItemStack.EMPTY;
    private int remaining;
    public RevivalAltarBlockEntity(BlockPos pos,BlockState state) { super(ModMindEntry.ALTAR_ENTITY.get(),pos,state); }
    public ItemStack core() { return core; }
    public int remaining() { return remaining; }
    public int color() {
        var data=core.get(ModMindEntry.SNAPSHOT.get());
        return data==null?0x72fff9:data.tint();
    }
    boolean use(Player player,ItemStack stack) {
        if (remaining>0) return true;
        if (core.isEmpty()) {
            if (!stack.is(ModMindEntry.CORE.get()) || !stack.has(ModMindEntry.SNAPSHOT.get())) return false;
            if (!level.isClientSide) { core=stack.split(1); update(); }
        } else if (stack.isEmpty()) {
            if (!level.isClientSide) { player.getInventory().placeItemBackInInventory(core); core=ItemStack.EMPTY; update(); }
        } else if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(ResourceLocation.tryParse(Config.CATALYST.get()))) {
            if (!level.isClientSide) {
                var data=core.get(ModMindEntry.SNAPSHOT.get());
                if (data==null || !BossRegistry.active().containsKey(data.bossId())) return false;
                stack.consume(1,player);
                remaining=DURATION;
                level.playSound(null,worldPosition,SoundEvents.BEACON_POWER_SELECT,SoundSource.BLOCKS,.7f,1.35f);
                update();
            }
        } else return false;
        return true;
    }
    void eject() {
        if (core.isEmpty()) return;
        var pos=Vec3.atCenterOf(worldPosition);
        var item=new ItemEntity(level,pos.x,pos.y+.5,pos.z,core);
        DormantBossCoreItem.protect(item);
        if (level.addFreshEntity(item)) core=ItemStack.EMPTY;
    }
    private void update() {
        setChanged();
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    public static void tick(Level l,BlockPos pos,BlockState state,RevivalAltarBlockEntity altar) {
        if (altar.remaining<=0 || altar.core.isEmpty()) return;
        int left=--altar.remaining;
        if (!(l instanceof ServerLevel level)) return;
        altar.setChanged();
        Vec3 center=Vec3.atBottomCenterOf(pos.above());
        var dust=new DustParticleOptions(new Vector3f(Vec3.fromRGB24(altar.color()).toVector3f()),1.1f);
        for (int side: new int[]{-1,1}) {
            double angle=left*.32;
            level.sendParticles(dust,center.x+side*.53*Math.cos(angle),center.y+(100-left)*.014,
                center.z+side*.53*Math.sin(angle),2,.025,.025,.025,0);
        }
        if (left>0) return;
        var snapshot=altar.core.get(ModMindEntry.SNAPSHOT.get());
        if (snapshot!=null && PocketBossEntity.spawn(level,center,snapshot,null)!=null) {
            altar.core=ItemStack.EMPTY;
            level.sendParticles(ParticleTypes.END_ROD,center.x,center.y+.5,center.z,54,.45,.55,.45,.15);
            level.playSound(null,pos,SoundEvents.BEACON_ACTIVATE,SoundSource.BLOCKS,1,1.2f);
        } else {
            // Keep the paid ritual pending while the spawn space is obstructed.
            altar.remaining=10;
        }
        altar.update();
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider regs) {
        super.saveAdditional(tag,regs);
        if (!core.isEmpty()) tag.put("Core",core.save(regs));
        tag.putInt("Remaining",remaining);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider regs) {
        super.loadAdditional(tag,regs);
        core=tag.contains("Core")?ItemStack.parseOptional(regs,tag.getCompound("Core")):ItemStack.EMPTY;
        remaining=tag.getInt("Remaining");
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider regs) { return saveWithoutMetadata(regs); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
