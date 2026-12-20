package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.core.data.MegaDefinitions;
import dev.modmind.unbound_mega.core.journal.JournalSnapshots;
import dev.modmind.unbound_mega.core.journal.ProviderChecks;
import dev.modmind.unbound_mega.core.state.GlobalMegaState;
import dev.modmind.unbound_mega.core.type.DysonRing;
import dev.modmind.unbound_mega.core.type.StellarForge;
import dev.modmind.unbound_mega.machine.ForgeProcess;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

final class PhaseThreeChecks {
    private static void require(boolean valid, String label) {
        if (!valid) throw new AssertionError(label);
    }

    static void run(List<MegastructureDef> defs, GlobalMegaState state, Set<String> assets) throws java.io.IOException {
        var slots = new HashSet<Integer>();
        var allowed = Set.of("gilded_furnace_bricks", "gilded_furnace_pillar", "gilded_furnace_tiles",
                "gilded_furnace_lattice", "gilded_furnace_lamp", "glassplast", "astral_glass", "orbital_heart", "dark_plating",
                "airlock_door", "deck_bunk", "hydroponics", "crucible_forge_bricks", "crucible_forge_pillar",
                "crucible_forge_tiles", "crucible_forge_lamp", "crucible_forge_lattice", "copper_shingles", "copper_railing",
                "blade_bench", "drafting_table", "dressing_table", "deck_console", "deck_screen", "deck_seat",
                "deck_helm", "deck_chart", "deck_rack", "deck_crate", "deck_floor", "hauler_plating", "hull_rib",
                "thick_magma", "featherwood_planks");
        int templates = 0;
        for (var def : MegaDefinitions.validate(defs)) {
            require(slots.add(def.zone().slotIndex()), "duplicate slot");
            for (var stage : def.stages()) {
                var path = "/data/unbound_mega/structure/" + stage.structure().getPath() + ".nbt";
                try (var in = Objects.requireNonNull(PhaseThreeChecks.class.getResourceAsStream(path))) {
                    var nbt = NbtIo.readCompressed(in, NbtAccounter.create(32000000));
                    var palette = nbt.getList("palette", Tag.TAG_COMPOUND);
                    Set<String> names = new HashSet<>();
                    for (var entry : palette) {
                        var id = ResourceLocation.parse(((CompoundTag) entry).getString("Name"));
                        names.add(id.toString());
                        require(switch (id.getNamespace()) {
                            case "minecraft" -> id.getPath().equals("structure_void") && stage.stage() > 1;
                            case "unbound" -> assets.contains("assets/unbound/blockstates/" + id.getPath() + ".json")
                                    && (def.tier() != 4 || allowed.contains(id.getPath()));
                            case "unbound_mega" -> PhaseThreeChecks.class.getResource("/assets/unbound_mega/blockstates/" + id.getPath() + ".json") != null;
                            default -> false;
                        }, path + " " + id);
                    }
                    if (def.tier() == 4 && stage.stage() == 1)
                        require(names.containsAll(List.of("unbound_mega:stellar_forge_core", "unbound_mega:space_elevator_terminal",
                                "unbound_mega:orbital_drop_sender")), "stage one equipment");
                    templates++;
                }
            }
        }
        require(templates == 16, "all station stages");
        require(slots.equals(Set.of(0,1,2,3,4,5,6)), "slot coverage");
        var forge = defs.get(6);
        require(forge.id().equals(StellarForge.ID) && forge.tier() == 4 && forge.stages().size() == 3
                && forge.hostBody().toString().equals("unbound:sun") && forge.spaceAnchor().orbitRadius() == 11
                && forge.spaceAnchor().spaceDimension().toString().equals("unbound:solar_system")
                && forge.unlock().condition().equals("discovered"), "solar orbit");
        var snapshot = JournalSnapshots.create(defs, state, DysonRing.read(3, state), new StellarForge.Reading(true, 5));
        require(snapshot.entries().stream().map(e -> e.id()).toList().equals(defs.stream().map(MegastructureDef::id).toList())
                && snapshot.entries().get(6).mechanicsKey().contains("Forging")
                && snapshot.entries().get(6).mechanicsKey().contains("Recipes 5") && ProviderChecks.session(snapshot), "provider");
        require(ForgeProcess.RECIPES.size() == 9, "recipe count");
        String[] outputs = {"stellar_alloy","coronal_crystal","stellar_core_matter","singularity_crystal","unbound_alloy"};
        int[] costs = {120000,160000,320000,480000,960000};
        String[] materials = {"titanium_ingot:2 iridium_ingot:1", "peridot:2 red_phosphorus:2",
                "+stellar_alloy:1 perchlorate_salt:2 ammonia_crystal:2", "+coronal_crystal:1 quicksilver:2 iridium_ingot:2",
                "+stellar_alloy:1 +stellar_core_matter:1 +singularity_crystal:1"};
        for (int slot = 0; slot <= 26; slot++) {
            require(ForgeProcess.input(slot) == (slot < 26) && ForgeProcess.output(slot) == (slot == 26), "slot policy");
        }
        for (int index = 0; index < 5; index++) {
            for (int stage = 1; stage <= 3; stage++) {
                var port = new Bench();
                for (String ingredient : materials[index].split(" ")) {
                    String[] pair = ingredient.split(":");
                    String id = pair[0].startsWith("+") ? "unbound_equipment:" + pair[0].substring(1) : "unbound:" + pair[0];
                    if (id.startsWith("unbound:")) require(assets.contains("assets/unbound/models/item/" + pair[0] + ".json"), id);
                    for (int n = 0; n < Integer.parseInt(pair[1]); n++) port.inputs[port.next++] = ResourceLocation.parse(id);
                }
                int rate = 2000 << (stage - 1);
                port.energy = rate;
                var work = new ForgeProcess();
                require(!work.tick(0, port) && !work.tick(stage, port) && port.energy == rate, "stage zero / missing mod");
                port.installed = true;
                require(work.tick(stage, port) && port.energy == 0 && !work.tick(stage, port), "power loss");
                var tag = new CompoundTag();
                work.save(tag);
                work = new ForgeProcess();
                work.load(tag);
                port.energy = costs[index] - rate;
                port.blocked = true;
                require(!work.tick(stage, port) && port.energy == costs[index] - rate, "output blocked");
                port.blocked = false;
                for (int tick = 1; tick < costs[index] / rate; tick++)
                    require(port.output == null && work.tick(stage, port), "duration");
                require(port.energy == 0 && Arrays.stream(port.inputs).allMatch(Objects::isNull)
                        && ("unbound_equipment:" + outputs[index]).equals(String.valueOf(port.output)), "exact cost and yield");
            }
        }
        System.out.println("PHASE_THREE_CHECKS_OK 7 slots, " + templates + " templates, provider, 5 recipes x 3 speeds, pause/resume");
    }

    private static final class Bench implements ForgeProcess.Port {
        final ResourceLocation[] inputs = new ResourceLocation[ForgeProcess.OUTPUT];
        int next;
        ResourceLocation output;
        int energy;
        boolean blocked, installed;
        public boolean exists(ResourceLocation id) { return installed || id.getNamespace().equals("unbound"); }
        public int matching(int slot, ResourceLocation id) { return id.equals(inputs[slot]) ? 1 : 0; }
        public void consume(int slot, int amount) {
            require(ForgeProcess.input(slot) && inputs[slot] != null && amount == 1, "split stack consumption");
            inputs[slot] = null;
        }
        public boolean fits(ResourceLocation id) { return !blocked && output == null; }
        public boolean pay(int amount) {
            if (energy < amount) return false;
            energy -= amount;
            return true;
        }
        public void produce(ResourceLocation result) { output = result; }
    }
}

