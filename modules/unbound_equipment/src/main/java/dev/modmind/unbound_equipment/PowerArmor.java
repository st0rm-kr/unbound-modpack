package dev.modmind.unbound_equipment;

import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import java.util.List;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;

public final class PowerArmor extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    public PowerArmor(Type type) {
        super(ModMindEntry.ARMOR,type,new Item.Properties().fireResistant().durability(type.getDurability(80))
            .component(DataComponents.UNBREAKABLE,new Unbreakable(true)));
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag){
        super.appendHoverText(stack,context,lines,flag);
        lines.add(Component.translatable("ue.refit.core").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("ue.suit.full").withStyle(ChatFormatting.GOLD));
        for(String key:List.of("defense","utility","strike","wave"))
            lines.add(Component.translatable("ue.suit."+key).withStyle(ChatFormatting.GRAY));
    }
    public AnimatableInstanceCache getAnimatableInstanceCache(){ return cache; }
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer){
        consumer.accept(new dev.modmind.unbound_equipment.client.ArmorProvider());
    }
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<>(this,"orbit",5,state->
            state.setAndContinue(RawAnimation.begin().thenLoop("animation.unbound.orbit"))));
    }
}
