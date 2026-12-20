package dev.modmind.unbound_mega.elevator;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Self-authored sci-fi interior vertical elevator ("量子磁悬浮电梯").
 * - Jump while standing on pad: instantly ascend to the next aligned elevator above (up to 128 blocks).
 * - Sneak while standing on pad: instantly descend to the next aligned elevator below (up to 128 blocks).
 * - Right-click pad: open sci-fi shaft directory UI for one-click floor jump, custom floor naming, and ring accent color.
 */
public final class QuantumElevator {
    public static final String MOD_ID = "unbound_mega";
    public static final int MAX_SHAFT_RANGE = 128;
    public static final int ACTION_TELEPORT = 1;
    public static final int ACTION_RENAME = 2;
    public static final int ACTION_COLOR = 3;

    public static final int[] ACCENT_COLORS = {
        0xFF38E8FF, // 0: 量子蓝
        0xFFFFB84D, // 1: 恒星金
        0xFF45F59A, // 2: 矩阵绿
        0xFFC074FF  // 3: 虚空紫
    };
    public static final String[] COLOR_NAMES = {
        "量子蓝", "恒星金", "矩阵绿", "虚空紫"
    };

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BE_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    public static final DeferredBlock<ElevatorBlock> BLOCK =
            BLOCKS.register("quantum_elevator", ElevatorBlock::new);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> ITEM =
            ITEMS.registerSimpleBlockItem("quantum_elevator", BLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElevatorBlockEntity>> BE_TYPE =
            BE_TYPES.register("quantum_elevator", () ->
                    BlockEntityType.Builder.of(ElevatorBlockEntity::new, BLOCK.get()).build(null));

    private static final Map<UUID, Long> LAST_USE_TICK = new HashMap<>();
    private static final Map<UUID, MaglevRide> ACTIVE_RIDES = new HashMap<>();
    public static Consumer<SyncPayload> clientScreenOpener = payload -> {};
    public static Consumer<RidePayload> clientRideStarter = payload -> {};

    private static final class MaglevRide {
        final ResourceLocation dimension;
        final BlockPos from;
        final BlockPos to;
        final double destX;
        final double fromY;
        final double toY;
        final double destZ;
        final int durationTicks;
        final int accentColor;
        final String label;
        int elapsed;

        MaglevRide(ResourceLocation dimension, BlockPos from, BlockPos to, double fromY, int durationTicks, int accentColor, String label) {
            this.dimension = dimension;
            this.from = from;
            this.to = to;
            this.destX = to.getX() + 0.5;
            this.fromY = fromY;
            this.toY = to.getY() + 1.02;
            this.destZ = to.getZ() + 0.5;
            this.durationTicks = durationTicks;
            this.accentColor = accentColor;
            this.label = label;
        }
    }

    public static double easeInOutCubic(double t) {
        double c = Math.max(0.0, Math.min(1.0, t));
        return c < 0.5 ? 4.0 * c * c * c : 1.0 - Math.pow(-2.0 * c + 2.0, 3.0) / 2.0;
    }

    private QuantumElevator() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BE_TYPES.register(modBus);
        modBus.addListener(QuantumElevator::registerPayloads);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(ITEM.get());
            }
        });
        NeoForge.EVENT_BUS.addListener(QuantumElevator::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(QuantumElevator::onPlayerLogout);
        NeoForge.EVENT_BUS.addListener(QuantumElevator::onPlayerDamage);
    }

    // ---- Network Payloads ----

    public record MovePayload(BlockPos padPos, int direction) implements CustomPacketPayload {
        public static final Type<MovePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "quantum_elevator_move"));
        public static final StreamCodec<FriendlyByteBuf, MovePayload> CODEC = StreamCodec.of(
                (buf, msg) -> { buf.writeBlockPos(msg.padPos); buf.writeByte(msg.direction); },
                buf -> new MovePayload(buf.readBlockPos(), buf.readByte()));
        @Override public Type<MovePayload> type() { return TYPE; }
    }

    public record SyncPayload(BlockPos padPos, CompoundTag data) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "quantum_elevator_sync"));
        public static final StreamCodec<FriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of(
                (buf, msg) -> { buf.writeBlockPos(msg.padPos); buf.writeNbt(msg.data); },
                buf -> new SyncPayload(buf.readBlockPos(), buf.readNbt()));
        @Override public Type<SyncPayload> type() { return TYPE; }
    }

    public record ActionPayload(BlockPos padPos, int action, int targetY, String text) implements CustomPacketPayload {
        public static final Type<ActionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "quantum_elevator_action"));
        public static final StreamCodec<FriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
                (buf, msg) -> {
                    buf.writeBlockPos(msg.padPos);
                    buf.writeByte(msg.action);
                    buf.writeVarInt(msg.targetY);
                    buf.writeUtf(msg.text, 32);
                },
                buf -> new ActionPayload(buf.readBlockPos(), buf.readByte(), buf.readVarInt(), buf.readUtf(32)));
        @Override public Type<ActionPayload> type() { return TYPE; }
    }

    public record RidePayload(double x, double z, double fromY, double toY, int durationTicks, int accentColor, String label)
            implements CustomPacketPayload {
        public static final Type<RidePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "quantum_elevator_ride"));
        public static final StreamCodec<FriendlyByteBuf, RidePayload> CODEC = StreamCodec.of(
                (buf, msg) -> {
                    buf.writeDouble(msg.x);
                    buf.writeDouble(msg.z);
                    buf.writeDouble(msg.fromY);
                    buf.writeDouble(msg.toY);
                    buf.writeVarInt(msg.durationTicks);
                    buf.writeInt(msg.accentColor);
                    buf.writeUtf(msg.label, 48);
                },
                buf -> new RidePayload(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readVarInt(), buf.readInt(), buf.readUtf(48)));
        @Override public Type<RidePayload> type() { return TYPE; }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(MovePayload.TYPE, MovePayload.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                ctx.enqueueWork(() -> handleDirectionalMove(sp, msg.padPos, msg.direction));
            }
        });
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.CODEC, (msg, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                ctx.enqueueWork(() -> handleScreenAction(sp, msg));
            }
        });
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, (msg, ctx) ->
                ctx.enqueueWork(() -> clientScreenOpener.accept(msg)));
        registrar.playToClient(RidePayload.TYPE, RidePayload.CODEC, (msg, ctx) ->
                ctx.enqueueWork(() -> clientRideStarter.accept(msg)));
    }

    // ---- Server Shaft Logic ----

    private static boolean isPad(Level level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(BLOCK.get());
    }

    private static boolean hasSafeHeadspace(Level level, BlockPos padPos) {
        BlockPos feet = padPos.above();
        BlockPos head = padPos.above(2);
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }

    private static List<BlockPos> scanShaft(ServerLevel level, BlockPos origin) {
        int minY = Math.max(level.getMinBuildHeight(), origin.getY() - MAX_SHAFT_RANGE);
        int maxY = Math.min(level.getMaxBuildHeight() - 3, origin.getY() + MAX_SHAFT_RANGE);
        List<BlockPos> pads = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(origin.getX(), minY, origin.getZ());
        for (int y = maxY; y >= minY; y--) {
            cursor.setY(y);
            if (level.getBlockState(cursor).is(BLOCK.get())) {
                pads.add(cursor.immutable());
            }
        }
        return pads; // Sorted top-to-bottom
    }

    private static void handleDirectionalMove(ServerPlayer player, BlockPos padPos, int direction) {
        if (!player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        if (!isPad(level, padPos)) return;
        if (player.position().distanceToSqr(padPos.getX() + 0.5, padPos.getY() + 1.0, padPos.getZ() + 0.5) > 9.0) return;

        long now = level.getGameTime();
        long prev = LAST_USE_TICK.getOrDefault(player.getUUID(), -100L);
        if (now - prev < 6L) return;

        int step = direction >= 0 ? 1 : -1;
        int minY = Math.max(level.getMinBuildHeight(), padPos.getY() - MAX_SHAFT_RANGE);
        int maxY = Math.min(level.getMaxBuildHeight() - 3, padPos.getY() + MAX_SHAFT_RANGE);

        BlockPos target = null;
        boolean foundBlocked = false;
        for (int y = padPos.getY() + step; y >= minY && y <= maxY; y += step) {
            BlockPos probe = new BlockPos(padPos.getX(), y, padPos.getZ());
            if (level.getBlockState(probe).is(BLOCK.get())) {
                if (hasSafeHeadspace(level, probe)) {
                    target = probe;
                    break;
                } else {
                    foundBlocked = true;
                }
            }
        }

        if (target == null) {
            if (foundBlocked) {
                player.displayClientMessage(Component.translatable("elevator.unbound_mega.blocked")
                        .withStyle(ChatFormatting.RED), true);
            } else {
                player.displayClientMessage(Component.translatable(
                        step > 0 ? "elevator.unbound_mega.none_above" : "elevator.unbound_mega.none_below")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }

        LAST_USE_TICK.put(player.getUUID(), now);
        teleportToPad(player, level, padPos, target);
    }

    private static void handleScreenAction(ServerPlayer player, ActionPayload msg) {
        if (!player.isAlive() || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        if (!isPad(level, msg.padPos) || !player.canInteractWithBlock(msg.padPos, 5.0)) return;

        switch (msg.action) {
            case ACTION_TELEPORT -> {
                if (Math.abs(msg.targetY - msg.padPos.getY()) > MAX_SHAFT_RANGE) return;
                BlockPos target = new BlockPos(msg.padPos.getX(), msg.targetY, msg.padPos.getZ());
                if (!isPad(level, target)) return;
                if (!hasSafeHeadspace(level, target)) {
                    player.displayClientMessage(Component.translatable("elevator.unbound_mega.blocked")
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
                LAST_USE_TICK.put(player.getUUID(), level.getGameTime());
                teleportToPad(player, level, msg.padPos, target);
            }
            case ACTION_RENAME -> {
                if (level.getBlockEntity(msg.padPos) instanceof ElevatorBlockEntity be) {
                    String clean = msg.text.replaceAll("[\\p{Cntrl}]", "").trim();
                    if (clean.length() > 24) clean = clean.substring(0, 24);
                    be.setFloorName(clean);
                    sendShaftSync(player, level, msg.padPos, true);
                }
            }
            case ACTION_COLOR -> {
                if (level.getBlockEntity(msg.padPos) instanceof ElevatorBlockEntity be) {
                    be.cycleColor();
                    sendShaftSync(player, level, msg.padPos, true);
                }
            }
            default -> {}
        }
    }

    private static void teleportToPad(ServerPlayer player, ServerLevel level, BlockPos from, BlockPos to) {
        if (ACTIVE_RIDES.containsKey(player.getUUID())) return;
        boolean ascending = to.getY() > from.getY();
        int dy = Math.abs(to.getY() - from.getY());
        int durationTicks = Math.max(12, Math.min(32, 10 + dy / 2));
        int accent = ACCENT_COLORS[0];
        if (level.getBlockEntity(to) instanceof ElevatorBlockEntity be) {
            accent = ACCENT_COLORS[Math.floorMod(be.colorIndex, ACCENT_COLORS.length)];
        }
        String label = floorLabel(level, to);
        double fromY = Math.max(from.getY() + 1.0, player.getY());
        double destX = to.getX() + 0.5;
        double destZ = to.getZ() + 0.5;
        double destY = to.getY() + 1.02;

        spawnQuantumBurst(level, from, ascending);
        level.playSound(null, from, dev.modmind.unbound_mega.core.sound.MegaSounds.ELEVATOR_HUM.get(),
                SoundSource.BLOCKS, 0.55f, ascending ? 1.18f : 0.86f);
        level.playSound(null, from, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.45f, ascending ? 1.45f : 0.95f);

        player.fallDistance = 0.0f;
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.setNoGravity(true);
        player.noPhysics = true;

        var ride = new MaglevRide(level.dimension().location(), from, to, fromY, durationTicks, accent, label);
        ACTIVE_RIDES.put(player.getUUID(), ride);
        PacketDistributor.sendToPlayer(player, new RidePayload(destX, destZ, fromY, destY, durationTicks, accent, label));
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var ride = ACTIVE_RIDES.get(player.getUUID());
        if (ride == null) return;
        var level = player.serverLevel();
        if (!player.isAlive() || !level.dimension().location().equals(ride.dimension)) {
            finishRide(player, null, false);
            return;
        }
        ride.elapsed++;
        double progress = Math.min(1.0, ride.elapsed / (double) ride.durationTicks);
        double eased = easeInOutCubic(progress);
        double curY = ride.fromY + (ride.toY - ride.fromY) * eased;
        boolean ascending = ride.toY > ride.fromY;

        player.fallDistance = 0.0f;
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.setNoGravity(true);
        player.noPhysics = true;
        player.setPos(ride.destX, curY, ride.destZ);

        if (ride.elapsed % 2 == 0 && progress < 1.0) {
            spawnTransitRing(level, ride.destX, curY, ride.destZ, ascending);
        }

        if (ride.elapsed >= ride.durationTicks) {
            finishRide(player, ride, true);
        }
    }

    private static void finishRide(ServerPlayer player, MaglevRide ride, boolean completed) {
        ACTIVE_RIDES.remove(player.getUUID());
        player.noPhysics = false;
        player.setNoGravity(false);
        player.fallDistance = 0.0f;
        player.setDeltaMovement(0.0, 0.0, 0.0);
        if (!completed || ride == null) return;

        var level = player.serverLevel();
        boolean ascending = ride.toY > ride.fromY;
        player.teleportTo(level, ride.destX, ride.toY, ride.destZ, player.getYRot(), player.getXRot());
        player.hurtMarked = true;

        spawnQuantumBurst(level, ride.to, ascending);
        float pitch = ascending ? 1.48f : 1.02f;
        level.playSound(null, ride.to, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.50f, pitch);
        level.playSound(null, ride.to, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.72f, ascending ? 1.65f : 1.15f);
    }

    private static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE_RIDES.containsKey(player.getUUID())) {
            finishRide(player, null, false);
        }
    }

    private static void onPlayerDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ACTIVE_RIDES.containsKey(player.getUUID())) {
            if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)
                    || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)
                    || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
                event.setCanceled(true);
            }
        }
    }

    private static void spawnTransitRing(ServerLevel level, double cx, double cy, double cz, boolean ascending) {
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2.0 * i) / 8.0 + (cy * 0.45);
            level.sendParticles(ParticleTypes.END_ROD,
                    cx + Math.cos(ang) * 0.52, cy + 0.15, cz + Math.sin(ang) * 0.52,
                    1, 0.0, ascending ? -0.10 : 0.10, 0.0, 0.01);
        }
    }

    private static void spawnQuantumBurst(ServerLevel level, BlockPos pad, boolean ascending) {
        double cx = pad.getX() + 0.5;
        double cy = pad.getY() + 1.05;
        double cz = pad.getZ() + 0.5;
        for (int i = 0; i < 16; i++) {
            double ang = (Math.PI * 2.0 * i) / 16.0;
            double r = 0.42;
            double yOff = (i / 16.0) * 1.4;
            level.sendParticles(ParticleTypes.END_ROD,
                    cx + Math.cos(ang) * r, cy + yOff, cz + Math.sin(ang) * r,
                    1, 0.0, ascending ? 0.08 : -0.08, 0.0, 0.02);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy + 0.6, cz, 12, 0.35, 0.45, 0.35, 0.05);
    }

    private static String floorLabel(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ElevatorBlockEntity be && !be.floorName.isEmpty()) {
            return be.floorName;
        }
        return "甲板层";
    }

    public static void sendShaftSync(ServerPlayer player, ServerLevel level, BlockPos currentPos, boolean configMode) {
        List<BlockPos> pads = scanShaft(level, currentPos);
        CompoundTag root = new CompoundTag();
        root.putInt("x", currentPos.getX());
        root.putInt("y", currentPos.getY());
        root.putInt("z", currentPos.getZ());
        root.putBoolean("configMode", configMode);

        String curName = "";
        int curColor = 0;
        if (level.getBlockEntity(currentPos) instanceof ElevatorBlockEntity curBe) {
            curName = curBe.floorName;
            curColor = curBe.colorIndex;
        }
        root.putString("currentName", curName);
        root.putInt("currentColor", curColor);

        ListTag floors = new ListTag();
        int total = pads.size();
        for (int idx = 0; idx < total; idx++) {
            BlockPos p = pads.get(idx);
            int floorNum = total - idx; // Bottom-most is 1F
            CompoundTag entry = new CompoundTag();
            entry.putInt("y", p.getY());
            entry.putInt("num", floorNum);
            entry.putBoolean("current", p.equals(currentPos));
            entry.putBoolean("safe", hasSafeHeadspace(level, p));
            String name = "";
            int color = 0;
            if (level.getBlockEntity(p) instanceof ElevatorBlockEntity be) {
                name = be.floorName;
                color = be.colorIndex;
            }
            entry.putString("name", name);
            entry.putInt("color", color);
            floors.add(entry);
        }
        root.put("floors", floors);
        PacketDistributor.sendToPlayer(player, new SyncPayload(currentPos, root));
    }

    // ---- Block & BlockEntity ----

    public static final class ElevatorBlock extends Block implements EntityBlock {
        public ElevatorBlock() {
            super(BlockBehaviour.Properties.of()
                    .strength(4.0f, 12.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 9));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new ElevatorBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                sendShaftSync(sp, sl, pos, player.isShiftKeyDown());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                    List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("block.unbound_mega.quantum_elevator.tip1")
                    .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("block.unbound_mega.quantum_elevator.tip2")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class ElevatorBlockEntity extends BlockEntity {
        String floorName = "";
        int colorIndex = 0;

        public ElevatorBlockEntity(BlockPos pos, BlockState state) {
            super(BE_TYPE.get(), pos, state);
        }

        public String floorName() { return floorName; }
        public int colorIndex() { return colorIndex; }

        public void setFloorName(String name) {
            this.floorName = name == null ? "" : name;
            setChanged();
            syncBlock();
        }

        public void cycleColor() {
            this.colorIndex = (this.colorIndex + 1) % ACCENT_COLORS.length;
            setChanged();
            syncBlock();
        }

        private void syncBlock() {
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putString("FloorName", floorName);
            tag.putInt("ColorIndex", colorIndex);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            floorName = tag.getString("FloorName");
            colorIndex = Math.floorMod(tag.getInt("ColorIndex"), ACCENT_COLORS.length);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            saveAdditional(tag, registries);
            return tag;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
