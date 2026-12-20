package dev.modmind.unbound_equipment;

import com.mojang.serialization.MapCodec;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import static dev.modmind.unbound_equipment.ModMindEntry.*;

public final class Station extends BaseEntityBlock {
    public Station(Properties properties){super(properties);}
    protected MapCodec<Station> codec(){return simpleCodec(Station::new);}
    protected RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
    public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Entity(pos,state);}
    protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player p,BlockHitResult hit){
        if(!level.isClientSide && level.getBlockEntity(pos) instanceof Entity be) p.openMenu(be);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState s,BlockEntityType<T> type){
        return level.isClientSide?null:createTickerHelper(type,ENTITY.get(),(l,pos,state,be)->be.charge());
    }
    protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moved){
        if(!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof Entity be)
            Containers.dropContents(level,pos,be.inventory);
        super.onRemove(state,level,pos,next,moved);
    }
    public static final class Entity extends BlockEntity implements MenuProvider, GeoBlockEntity {
        private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
        public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
            controllers.add(new AnimationController<>(this,"projection",4,state->
                state.setAndContinue(RawAnimation.begin().thenLoop("animation.station.projection"))));
        }
        private int stored;
        final Power cell=new Power(Power.BUFFER,()->stored,n->{stored=n;setChanged();});
        final SimpleContainer inventory=new SimpleContainer(1);
        Entity(BlockPos pos,BlockState state){
            super(ENTITY.get(),pos,state);
            inventory.addListener(c->setChanged());
        }
        void charge(){
            var stack=inventory.getItem(0);
            if(stored>0 && stack.is(SCANNER.get())) cell.supply(Power.of(stack),50000);
        }
        protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
            super.saveAdditional(tag,registries);
            tag.putInt("FE",stored);
            if(!inventory.isEmpty()) tag.put("Device",inventory.getItem(0).save(registries));
        }
        protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
            super.loadAdditional(tag,registries);
            stored=Math.clamp(tag.getInt("FE"),0,Power.BUFFER);
            inventory.setItem(0,ItemStack.parseOptional(registries,tag.getCompound("Device")));
        }
        public Component getDisplayName(){return STATION.get().getName();}
        public AbstractContainerMenu createMenu(int id,Inventory inv,Player p){return new StationMenu(id,inv,this);}
    }
}
