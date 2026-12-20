package dev.modmind.unbound_mega.compat.jade;

import dev.modmind.unbound_mega.ModMindEntry;
import dev.modmind.unbound_mega.machine.MachineBlock;
import dev.modmind.unbound_mega.machine.MachineEntity;
import dev.modmind.unbound_mega.machine.MultiblockProxyBlock;
import dev.modmind.unbound_mega.machine.MultiblockProxyEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class MegaJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "machine_status");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Provider.INSTANCE, MachineBlock.class);
        registration.registerBlockDataProvider(Provider.INSTANCE, MultiblockProxyBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        var proxy = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ModMindEntry.MOD_ID, "multiblock_proxy"));
        if (proxy instanceof MultiblockProxyBlock) registration.usePickedResult(proxy);
        registration.registerBlockComponent(Provider.INSTANCE, MachineBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, MultiblockProxyBlock.class);
    }

    private enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override public ResourceLocation getUid() { return UID; }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            var entity = accessor.getBlockEntity();
            MachineEntity machine = entity instanceof MachineEntity m ? m
                    : entity instanceof MultiblockProxyEntity p ? p.controller() : null;
            if (machine != null) {
                data.putString("megaStatus", machine.describeStatus().getString());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var data = accessor.getServerData();
            if (data.contains("megaStatus")) {
                tooltip.add(Component.literal(data.getString("megaStatus")).withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
