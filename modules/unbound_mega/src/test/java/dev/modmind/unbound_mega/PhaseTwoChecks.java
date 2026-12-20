package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.core.state.GlobalMegaState;
import dev.modmind.unbound_mega.core.type.DysonRing;
import dev.modmind.unbound_mega.machine.RayOutput;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.energy.EnergyStorage;

final class PhaseTwoChecks {
    static void run() {
        int[] base = {0, 500000, 2500000, 12000000};
        for (int i = 0; i < base.length; i++) check(DysonRing.read(i, null).power() == base[i]);
        var port = new GlobalMegaState();
        port.setNodeProgress(DysonRing.ID, 2);
        check(DysonRing.read(0, port).power() == 30000);
        port.setSolarSails(5);
        check(DysonRing.read(0, port).power() == 36000);
        var reading = DysonRing.read(3, port);
        check(reading.power() == 12036000 && reading.journalText().contains("12036000 FE/t"));
        port.setSolarSails(Long.MAX_VALUE);
        check(DysonRing.read(3, port).power() == Integer.MAX_VALUE);
        check(RayOutput.exposed(true, 70, 71) && !RayOutput.exposed(true, 70, 72)
                && !RayOutput.exposed(false, 70, 71));
        int[] time = {0}, power = {8192};
        int[] measured={0};
        var source = new RayOutput(() -> time[0], () -> power[0]).meter(fe -> measured[0]+=fe);
        check(!source.canReceive() && source.receiveEnergy(500, false) == 0 && source.canExtract());
        check(source.extractEnergy(512, true) == 512 && source.getEnergyStored() == 8192);
        var sinks = new java.util.EnumMap<Direction, EnergyStorage>(Direction.class);
        for (var side : Direction.values()) sinks.put(side, new EnergyStorage(1000));
        source.push(sinks::get);
        check(sinks.values().stream().allMatch(s -> s.getEnergyStored() == 1000));
        check(source.extractEnergy(8192, false) == 2192 && source.getEnergyStored() == 0);
        check(measured[0]==8192);
        time[0]++;
        source.push(sinks::get);
        check(source.getEnergyStored() == 8192);
        check(measured[0]==8192);
        power[0] = 0;
        check(source.extractEnergy(500, false) == 0);
        System.out.println("Phase 2: fallback, sails, nodes, telemetry, sky gate and six-face FE budget passed");
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Phase 2 power invariant");
    }
}
