package dev.modmind.unbound_mega.machine;

import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import static dev.modmind.unbound_mega.ModMindEntry.ENGINE;

final class Logistics {
    private Logistics() {}

    static void eject(ServerLevel world, MachineEntity machine) {
        var port = machine.buffers;
        int pushed = 0;
        for (int slot = 0; slot < port.getSlots(); slot++) {
            var stack = port.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            for (var side : Direction.values()) {
                var neighbor = machine.outside(side);
                if (!world.hasChunkAt(neighbor)) continue;
                var destination = world.getCapability(Capabilities.ItemHandler.BLOCK, neighbor, side.getOpposite());
                if (destination == null || destination == port) continue;
                int available = Math.min(stack.getCount(), 64);
                int refused = ItemHandlerHelper.insertItemStacked(destination, stack.copyWithCount(available), true).getCount();
                if (refused >= available) continue;
                var removed = port.extractItem(slot, available - refused, false);
                var remainder = ItemHandlerHelper.insertItemStacked(destination, removed, false);
                if (!remainder.isEmpty() && !port.offer(remainder)) {
                    net.minecraft.world.level.block.Block.popResource(world, machine.getBlockPos(), remainder);
                }
                if (++pushed == 4) return;
                break;
            }
        }
    }

    static void launch(ServerLevel world, MachineEntity machine, MegastructureDef def, UUID contributor, String name) {
        var port = machine.buffers;
        for (int slot = 0; slot < port.getSlots(); slot++) {
            var stack = port.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            int batch = (int) Math.min(Math.min(256, port.stored(stack)), Math.min(machine.deficit(stack),port.power.getEnergyStored()/50));
            if (batch <= 0) continue;
            var item = stack.getItem();
            int accepted = (int) ENGINE.state().recordDelivery(def, BuiltInRegistries.ITEM.getKey(item), batch, contributor, name);
            if (accepted == 0) continue;
            port.power.extractEnergy(accepted * 50, false);
            for (int source = slot; source < port.getSlots() && accepted > 0; source++) {
                if (port.getStackInSlot(source).is(item)) accepted -= port.extractItem(source, accepted, false).getCount();
            }
            machine.launch(world,def);
            return;
        }
    }

    static void harvest(ServerLevel world, MachineEntity machine, MegastructureDef def, RandomSource random) {
        int stage = ENGINE.state().view(def.id()).currentStage();
        if (stage < def.stages().size()) return;
        if (ENGINE.types.get(def) instanceof dev.modmind.unbound_mega.core.type.OrbitalHarvester
                && !mine(world,machine,def,random)) return;
        if (random.nextFloat() >= .15f) return;
        String food = switch (def.type().getPath()) {
            case "mantle_drill" -> "mantle_truffle";
            case "wormhole_tap" -> "void_frostberry";
            case "stellar_forge", "dyson_ring" -> "corona_pepper";
            default -> switch (def.hostBody().getPath()) {
                case "mercury", "mars" -> "corona_pepper";
                default -> "zero_g_starfruit";
            };
        };
        machine.buffers.offer(new ItemStack(Machines.ingredient(food),1+random.nextInt(3)));
    }

    // Split an anchored double yield between two pickups to fit the 27-slot buffer.
    static boolean mine(ServerLevel world, MachineEntity machine, MegastructureDef def, RandomSource random) {
        int stage = ENGINE.state().view(def.id()).currentStage();
        var outputs = dev.modmind.unbound_mega.core.type.PlanetYields.resolve(def.hostBody());
        if (outputs.isEmpty()) return false;
        int budget = dev.modmind.unbound_mega.core.type.PlanetYields.burst(stage, ENGINE.generation().power());
        int start = random.nextInt(outputs.size());
        boolean delivered = false;
        for (int index = 0; index < outputs.size(); index++) {
            int count = budget / outputs.size() + (index < budget % outputs.size() ? 1 : 0);
            var item = outputs.get((start+index)%outputs.size()).item();
            if (machine.buffers.offer(new ItemStack(BuiltInRegistries.ITEM.get(item), count))) {
                delivered = true;
                Throughput.mined(world, def.id(), count);
            }
        }
        if (delivered) {
            machine.buffers.power.extractEnergy((int) def.behaviorConfig().energyPerCycle(), false);
            machine.pulse();
        }
        return delivered;
    }

    static int send(ServerLevel world, MachineEntity sender, MegastructureDef def, int cursor) {
        var links = ENGINE.state().view(def.id()).linkedReceivers();
        if (links.isEmpty()) return cursor;
        var arrivals = new HashSet<GlobalPos>();
        var port = sender.buffers;
        int budget = 1728;
        for (int slot = 0; slot < port.getSlots() && budget > 0; slot++) {
            var stack = port.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            var result = RoundRobin.distribute(cursor, links.size(), Math.min(stack.getCount(), budget), index -> {
                var link = links.get(index);
                var ground = world.getServer().getLevel(link.dimension());
                if (ground == null || !ground.hasChunkAt(link.pos())
                        || !(ground.getBlockEntity(link.pos()) instanceof MachineEntity receiver)
                        || receiver.role != Machines.Role.ORBITAL_DROP_RECEIVER || receiver.project() == null || !receiver.project().id().equals(def.id())
                        || !receiver.buffers.offer(stack.copyWithCount(1))) return false;
                if (arrivals.add(link)) {
                    receiver.pulse();
                    sender.pulse();
                    beam(ground, link.pos());
                }
                return true;
            });
            if (result.sent() > 0) port.extractItem(slot, result.sent(), false);
            cursor = result.next();
            budget -= result.sent();
        }
        return cursor;
    }

    private static void beam(ServerLevel world, BlockPos pos) {
        for (int step = 0; step < 40; step++) {
            world.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    pos.getX() + .5, pos.getY() + 1 + step * .45, pos.getZ() + .5, 0, 0, -1, 0, .22);
        }
        world.sendParticles(ParticleTypes.CLOUD, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 12, .35, .1, .35, .04);
    }
}
