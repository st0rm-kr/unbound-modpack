package dev.modmind.unbound_equipment.client;

import dev.modmind.unbound_equipment.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import static dev.modmind.unbound_equipment.ModMindEntry.id;

public final class ArmorProvider implements GeoRenderProvider {
    private GeoArmorRenderer<PowerArmor> renderer;
    public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T wearer,ItemStack stack,EquipmentSlot slot,HumanoidModel<T> base){
        if(renderer==null){
            renderer=new GeoArmorRenderer<>(new GeoModel<PowerArmor>(){
                public ResourceLocation getModelResource(PowerArmor a){return id("geo/unbound.geo.json");}
                public ResourceLocation getTextureResource(PowerArmor a){return id("textures/armor/unbound.png");}
                public ResourceLocation getAnimationResource(PowerArmor a){return id("animations/unbound.animation.json");}
            });
            renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
        }
        renderer.prepForRender(wearer,stack,slot,base);
        return renderer;
    }
}
