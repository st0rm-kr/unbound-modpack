package dev.modmind.unbound_equipment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.*;
import static dev.modmind.unbound_equipment.ModMindEntry.*;

public final class StationMenu extends AbstractContainerMenu {
    public static final int WIDTH=310, HEIGHT=232, INVENTORY_X=(WIDTH-160)/2;
    private final Station.Entity station;
    private final SimpleContainer device;
    private final DataSlot low=DataSlot.standalone(),high=DataSlot.standalone();
    public int energy(){return (low.get()&65535)|(high.get()<<16);}
    public ItemStack device(){return device.getItem(0);}
    public StationMenu(int id,Inventory inv){this(id,inv,null);}
    public StationMenu(int id,Inventory inv,Station.Entity be){
        super(MENU.get(),id);
        station=be;
        device=be==null?new SimpleContainer(1):be.inventory;
        addDataSlot(low);
        addDataSlot(high);
        addSlot(new Slot(device,0,82,51){
            public boolean mayPlace(ItemStack s){return s.getItem() instanceof PowerArmor || s.is(SCANNER.get());}
        });
        for(int i=0;i<Modules.SLOTS;i++) addSlot(new Socket(i));
        for(int y=0;y<3;y++) for(int x=0;x<9;x++) addSlot(new Slot(inv,9+y*9+x,INVENTORY_X+x*18,148+y*18));
        for(int x=0;x<9;x++) addSlot(new Slot(inv,x,INVENTORY_X+x*18,206));
    }
    // Only the device is persisted. These slots edit copies held in its component.
    private final class Socket extends StackCopySlot {
        private final int index;
        Socket(int i){super(i,123+i%2*34,33+i/2*36);index=i;}
        private ComponentItemHandler bay(){return new ComponentItemHandler(device(),BAY.get(),Modules.SLOTS);}
        public boolean isActive(){return Modules.armor(device());}
        public int getMaxStackSize(){return 1;}
        public boolean mayPlace(ItemStack s){
            if(!isActive() || s.isEmpty()) return false;
            var key=BuiltInRegistries.ITEM.getKey(s.getItem());
            return key.getNamespace().equals(ID) && Modules.accepts(index,key.getPath(),Modules.installed(device(),key.getPath()));
        }
        protected ItemStack getStackCopy(){return isActive()?bay().getStackInSlot(index):ItemStack.EMPTY;}
        protected void setStackCopy(ItemStack s){
            if(isActive()){
                var contents=net.minecraft.core.NonNullList.withSize(Modules.SLOTS,ItemStack.EMPTY);
                device().getOrDefault(BAY.get(),net.minecraft.world.item.component.ItemContainerContents.EMPTY).copyInto(contents);
                Modules.replace(contents,index,s.copy(),v->{
                    if(v.isEmpty()) return null;
                    var key=BuiltInRegistries.ITEM.getKey(v.getItem());
                    return key.getNamespace().equals(ID)?key.getPath():key.toString();
                });
                device().set(BAY.get(),net.minecraft.world.item.component.ItemContainerContents.fromItems(contents));
                device.setChanged();
            }
        }
    }
    public void broadcastChanges(){
        if(station!=null){
            low.set(station.cell.getEnergyStored()&65535);
            high.set(station.cell.getEnergyStored()>>>16);
        }
        super.broadcastChanges();
    }
    public boolean stillValid(Player p){
        return station==null || !station.isRemoved() && station.getLevel()==p.level() && p.distanceToSqr(station.getBlockPos().getCenter())<=64;
    }
    public ItemStack quickMoveStack(Player p,int i){
        var slot=getSlot(i);
        var src=slot.getItem();
        if(src.isEmpty()) return ItemStack.EMPTY;
        var old=src.copy();
        if(!(i<7?moveItemStackTo(src,7,43,true):moveItemStackTo(src,0,7,false))) return ItemStack.EMPTY;
        if(src.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(p,src);
        return old;
    }
}
