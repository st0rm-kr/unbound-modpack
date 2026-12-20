package dev.modmind.unbound_mega;

import dev.modmind.unbound_mega.core.travel.*;
import dev.modmind.unbound_mega.client.render.PlanetAtlas;
import net.minecraft.world.phys.Vec3;

import com.google.gson.JsonParser;
import dev.modmind.unbound_mega.compat.unbound.UnboundAdapterImpl;
import dev.modmind.unbound_mega.compat.unbound.KeyChecks;
import dev.modmind.unbound_mega.core.UnlockRules;
import dev.modmind.unbound_mega.core.UnlockRules.Trigger;
import dev.modmind.unbound_mega.core.data.DefinitionReader;
import dev.modmind.unbound_mega.core.data.MegaDefinitions;
import dev.modmind.unbound_mega.core.data.ReloadChecks;
import dev.modmind.unbound_mega.core.journal.JournalPayload;
import dev.modmind.unbound_mega.core.journal.JournalSnapshots;
import dev.modmind.unbound_mega.core.journal.ProviderChecks;
import dev.modmind.unbound_mega.core.realm.OrbitalZones;
import dev.modmind.unbound_mega.core.state.GlobalMegaState;
import dev.modmind.unbound_mega.machine.RoundRobin;
import dev.modmind.unbound_mega.core.type.MegastructureType;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.Tag;
import dev.modmind.unbound_mega_api.definition.MegastructureDef;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Offline regression suite. No game, mock player, world or mod loader is launched. */
public final class PhaseZeroChecks {
    private static final ResourceLocation ID = ResourceLocation.parse("mega_test:observatory");
    private static int checks;

    public static void main(String[] args) throws Exception {
        wave4A();
        Wave4BChecks.run();
        WaveTwoChecks.main(args);
        Wave2AChecks.run();
        Wave2BChecks.run();
        Wave2CChecks.run();
        atlas();
        String json = resource("/phase0/data/mega_test/unbound_mega/megastructures/observatory.json");
        MegastructureDef def = read(json);
        check(def.stages().get(0).requirements().get(1).count() == 3_000_000_000L, "long count");
        check(MegaDefinitions.validate(List.of()).isEmpty(), "empty pack");
        check(MegaDefinitions.validate(List.of(def)).equals(List.of(def)), "valid fixture");
        check(ReloadChecks.run(def), "resource manager reload, rollback and removal");
        reject(() -> read(json.replace("3000000000", "0")), "zero count");
        reject(() -> read(json.replace("3000000000", "1.5")), "fraction");
        reject(() -> read(json.replace("3000000000", "9223372036854775808")), "long overflow");
        reject(() -> read(json.replace("3000000000", "\"8\"")), "numeric string");
        reject(() -> read(json.replace("3000000000", "-1")), "negative count");
        reject(() -> read(json.replace("minecraft:glass", "minecraft:iron_block")), "duplicate material");
        reject(() -> read(json.replace("minecraft:glass", "unknown:material")), "unknown item");
        reject(() -> read(json.replace("minecraft:glass", "missing_namespace")), "invalid id");
        reject(() -> read(json.replace("mega_test:observatory", "mega_test:wrong")), "misplaced definition");
        reject(() -> read(json.replace("server_any_player", "other")), "unlock mode");
        reject(() -> read(json.replace("landed_or_discovered", "other")), "unlock condition");
        reject(() -> read(json.replace("\"stage\": 2", "\"stage\": 3")), "stage gap");
        reject(() -> read(json.replace("#6CE5FF", "red")), "color");
        reject(() -> read(json.replace("\"gravity\": 0.35", "\"gravity\": 1e999")), "nonfinite number");
        reject(() -> read(json.replace("\"category\"", "\"not_category\"")), "missing field");
        reject(() -> read(json + "{}"), "trailing JSON");
        reject(() -> read("{"), "broken JSON");
        reject(() -> MegaDefinitions.validate(List.of(def, def)), "duplicate id");
        var parser = new DefinitionReader(item -> true);
        var conflict = parser.read(ResourceLocation.parse("mega_test:other"),
                new StringReader(json.replace("mega_test:observatory", "mega_test:other")));
        reject(() -> MegaDefinitions.validate(List.of(def, conflict)), "slot collision");
        check(new OrbitalZones().reserve(def).equals(new BlockPos(8192, 128, 0)), "origin");
        check(OrbitalZones.origin(0).equals(new BlockPos(0, 128, 0)), "slot zero");
        check(OrbitalZones.origin(7323).getX() == 7323 * 4096, "last legal cell");
        reject(() -> OrbitalZones.origin(7324), "world border");
        reject(() -> OrbitalZones.origin(-1), "negative slot");
        reject(() -> OrbitalZones.origin(Integer.MAX_VALUE), "overflow slot");
        reject(() -> validate(json.replace("[28, 26, 28]", "[2048, 26, 28]")), "cross cell");
        reject(() -> validate(json.replace("[28, 26, 28]", "[28, 192, 28]")), "height");
        reject(() -> validate(json.replace("[-28, 2, -28]", "[29, 2, -28]")), "inverted box");
        reject(() -> validate(json.replace("[-28, 2, -28]", "[0, 0]")), "point arity");
        reject(() -> validate(json.replace("48,", "2048,")), "pressure overlap");
        var settings = JsonParser.parseString(resource("/data/unbound_mega/dimension/orbital_space.json"))
                .getAsJsonObject().getAsJsonObject("generator").getAsJsonObject("settings");
        check(settings.get("biome").getAsString().equals("minecraft:the_void")
                && settings.getAsJsonArray("structure_overrides").isEmpty()
                && settings.getAsJsonArray("layers").get(0).getAsJsonObject().get("block").getAsString().equals("minecraft:air"),
                "empty dimension");
        var port = new UnboundAdapterImpl();
        check(!port.dockShipToZone(null, null, ID) && !port.undockShipToSpace(null, ID), "reject invalid dock context");
        travelChecks();
        check(KeyChecks.nativeKeys(), "native and qualified journal keys");
        check(UnlockRules.matches(def, Trigger.DISCOVERED, def.hostBody()), "discovery");
        check(UnlockRules.matches(def, Trigger.LANDED, def.hostDimension()), "landing");
        check(!UnlockRules.matches(def, Trigger.REACHED, def.hostBody()), "reach alone is not a landing");
        check(!UnlockRules.matches(def, Trigger.DISCOVERED, ID), "different body");
        var reach = read(json.replace("landed_or_discovered", "reached"));
        check(UnlockRules.matches(reach, Trigger.REACHED, def.hostBody()), "reach rule");
        check(!UnlockRules.matches(reach, Trigger.DISCOVERED, def.hostBody()), "observation is not reach");
        var sky = read(json.replace("landed_or_discovered", "constellation_completed"));
        check(UnlockRules.matches(sky, Trigger.CONSTELLATION, def.hostBody()), "constellation rule");
        stateAndNetwork(def);
        System.out.println("PHASE_ZERO_CHECKS_OK " + checks);
        int previous = checks;
        phaseOne();
        System.out.println("PHASE_ONE_CHECKS_OK " + (checks - previous));
    }

    private static void travelChecks() {
        var pilot = java.util.UUID.randomUUID();
        var ledger = new DockingLedger(new CompoundTag());
        var record = new CompoundTag();
        record.putString("station", "unbound_mega:earth_orbital_hub");
        record.putString("space", "unbound:solar_system");
        record.putString("form", "unbound:test");
        record.putDouble("x", 1234567.987654321);
        record.putFloat("yaw", -17.75f);
        var ship = new CompoundTag();
        ship.putUUID("UUID", java.util.UUID.randomUUID());
        ship.putLong("fuel", 8000000000L);
        record.put("ship", ship);
        String first=record.getString("station"), second="unbound_mega:stellar_forge";
        var secondShip=record.copy();
        secondShip.putString("station",second);
        check(ledger.reserve(pilot,record) && !ledger.reserve(pilot,record) && ledger.reserve(pilot,secondShip),"independent stations");
        var restored=new DockingLedger(ledger.save(new CompoundTag(),null));
        check(restored.berth(pilot,first).equals(record) && restored.berth(java.util.UUID.randomUUID(),first).isEmpty(),"ownership");
        restored.release(pilot,first);
        restored=new DockingLedger(restored.save(new CompoundTag(),null));
        check(restored.berth(pilot,first).isEmpty() && restored.berth(pilot,second).equals(secondShip),"isolated undock");
        var legacy=new CompoundTag();
        var flat=new CompoundTag();
        flat.put(pilot.toString(),record);
        legacy.put("berths",flat);
        var old=new DockingLedger(legacy);
        check(old.berth(pilot,first).equals(record) && old.reserve(pilot,secondShip) && !old.reserve(pilot,record),"legacy berth");
        old.release(pilot,first);
        check(old.berth(pilot,second).equals(secondShip),"legacy release");
        var orbit = new dev.modmind.unbound_mega_api.definition.SpaceAnchor(ID, 40, Math.PI / 20, 5);
        var anchor = Orbit.anchor(new Vec3(5, 4, -8), orbit, 10);
        check(anchor.equals(Orbit.anchor(new Vec3(5,4,-8),orbit,100000)), "stationary orbit");
        check(Orbit.within(anchor.add(0, 3, 4), anchor, 5) && !Orbit.within(anchor.add(0, 3.01, 4), anchor, 5), "dock boundary");
        var ride = new LiftRide();
        var other = new LiftRide();
        for (int tick = 1; tick < LiftRide.DURATION; tick++) {
            check(ride.step(true) == LiftRide.State.MOVING, "early arrival");
            other.step(tick != 22);
        }
        check(ride.step(true) == LiftRide.State.ARRIVED && other.step(true) == LiftRide.State.CANCELLED, "independent cancellation");
        System.out.println("Part B: docking ledger, anchor boundary and lift state passed");
    }

    private static void phaseOne() throws IOException {
        int[] filled = {0, 2, 0, 0};
        var first = RoundRobin.distribute(0, 4, 5, index -> {
            if (filled[index] == 2) return false;
            filled[index]++;
            return true;
        });
        check(first.sent() == 5 && first.next() == 3 && java.util.Arrays.equals(filled, new int[]{2, 2, 2, 1}), "fair split skips full");
        check(RoundRobin.distribute(first.next(), 4, 1, index -> index == 3).next() == 0, "resume cursor");
        check(RoundRobin.distribute(1, 3, 64, index -> false).equals(new RoundRobin.Result(1, 0)), "all full");
        check(RoundRobin.distribute(3, 0, 20, index -> true).sent() == 0, "no receiver");
        var state = new GlobalMegaState();
        state.setSolarSails(5_000_000_000L);
        state.setNodeProgress(ID, 300);
        check(!state.stationSealed(4), "legacy station needs sealing");
        state.markStationSealed(4);
        state.markStationSealed(4);
        var saved = GlobalMegaState.load(state.save(new CompoundTag(), null), null);
        check(saved.stationSealed(4) && !saved.stationSealed(5), "seal migration persists per station");
        check(saved.solarSails() == 5_000_000_000L && saved.nodeProgress(ID) == 300, "Dyson fallback survives save");
        var registry = new MegastructureType.Registry();
        var defs = new java.util.ArrayList<MegastructureDef>();
        var assets = new java.util.HashSet<String>();
        try (var jar = new java.util.zip.ZipFile("../../mods/unbound-neoforge-1.21.1-0.18.2.jar");
             var nested = new java.util.zip.ZipInputStream(jar.getInputStream(jar.getEntry("META-INF/jarjar/unbound_pack.jar")))) {
            for (var file = nested.getNextEntry(); file != null; file = nested.getNextEntry()) assets.add(file.getName());
        }
        var vanilla = java.util.Set.of("minecraft:iron_block", "minecraft:copper_block",
                "minecraft:gold_block", "minecraft:redstone_block");
        var packItems = java.util.Set.of("create:brass_casing",
                "create:precision_mechanism",
                "powah:steel_energized",
                "create:sturdy_sheet",
                "ae2:engineering_processor",
                "powah:crystal_blazing",
                "fluxnetworks:flux_core",
                "powah:crystal_niotic",
                "fluxnetworks:flux_block",
                "ae2:fluix_block",
                "powah:crystal_spirited",
                "ae2:quantum_ring",
                "dysoncubeproject:beam",
                "dysoncubeproject:solar_sail",
                "powah:crystal_nitro",
                "ae2:singularity");
        var crafted = java.util.Set.of("rocket_hull", "glassplast", "station_lamp", "observatory_plating",
                "astral_lamp", "reactor_lead_glass", "orbital_heart");
        var machines = new java.util.HashSet<String>();
        for (var role : dev.modmind.unbound_mega.machine.Machines.Role.values())
            machines.add("unbound_mega:" + role.name().toLowerCase(java.util.Locale.ROOT));
        machines.add("unbound_mega:quantum_elevator");
        for (String name : List.of("earth_orbital_hub", "moon_harvester", "mercury_harvester",
                "mars_harvester", "jupiter_harvester", "sun_dyson_ring", "stellar_forge")) {
            String json = resource("/data/unbound_mega/unbound_mega/megastructures/" + name + ".json");
            var def = new DefinitionReader(item -> packItems.contains(item.toString()) || vanilla.contains(item.toString()) || machines.contains(item.toString()) ||
                    item.getNamespace().equals("unbound") && assets.contains("assets/unbound/models/item/" + item.getPath() + ".json"))
                    .read(ResourceLocation.parse("unbound_mega:" + name), new StringReader(json));
            check(def.zone().slotIndex() == defs.size(), "assigned slot " + name);
            defs.add(def);
            long[] totals=switch(name) {
                case "earth_orbital_hub" -> new long[]{3836,3068};
                case "sun_dyson_ring" -> new long[]{12596,17596,15168};
                case "stellar_forge" -> new long[]{12232,26192,21080};
                default -> new long[]{6548,5236};
            };
            check(def.stages().size()==totals.length,"stage count "+name);
            for(var st:def.stages()) check(st.requirements().size()==4 &&
                    st.requirements().stream().mapToLong(r->r.count()).sum()==totals[st.stage()-1],"cost "+name);
            debugStages(def);
            state.unlock(def.id());
            var builder = new UUID(20, 1);
            var partner = new UUID(20, 2);
            for (var stage : def.stages()) {
                for (var material : stage.requirements()) {
                    var item = material.item();
                    check(packItems.contains(item.toString()) || vanilla.contains(item.toString()) || item.getNamespace().equals("unbound")
                            && crafted.contains(item.getPath()) && assets.contains("data/unbound/recipe/" + item.getPath() + ".json"),
                            "survival recipe " + item);
                    long half = material.count() / 2;
                    check(state.recordDelivery(def, material.item(), half, builder, "Builder") == half, "first share");
                    check(!state.recordCompletedStage(def, stage.stage()), "partial construction");
                    check(state.recordDelivery(def, material.item(), material.count(), partner, "Partner") == material.count() - half,
                            "cap second share");
                }
                check(state.recordCompletedStage(def, stage.stage()), "shared completion");
                var snapshot = JournalSnapshots.create(List.of(def), state).entries().getFirst();
                check(snapshot.unlocked() && snapshot.currentStage() == stage.stage() && snapshot.contributors().size() == 2,
                        "stage visible to both contributors");
            }
            var type = registry.get(def);
            boolean solar = def.type().getPath().equals("dyson_ring") || def.type().getPath().equals("stellar_forge");
            check(!type.hasElevator(0) && type.hasElevator(1) == !solar, "lift activation");
            var center = OrbitalZones.center(def);
            check(OrbitalZones.buildable(def, center.offset(4, 1, -6)), "deck lower boundary");
            check(OrbitalZones.buildable(def, center.offset(-4, 7, 6)), "deck upper boundary");
            check(!OrbitalZones.buildable(def, center.offset(-4, 12, 6)), "roof protected");
            check(!OrbitalZones.buildable(def, center.offset(5, 1, 12)), "core protected");
            check(!OrbitalZones.contains(def, center.offset(2048, 0, 0)), "adjacent slot");
            var blocks = new java.util.HashMap<BlockPos, String>();
            for (var stage : def.stages()) {
                String path = "/data/unbound_mega/structure/" + stage.structure().getPath() + ".nbt";
                try (var input = PhaseZeroChecks.class.getResourceAsStream(path)) {
                    if (input == null) throw new AssertionError(path);
                    var nbt = NbtIo.readCompressed(input, NbtAccounter.create(32000000));
                    var palette = nbt.getList("palette", Tag.TAG_COMPOUND);
                    for (var stateTag : palette) {
                        String blockName = ((CompoundTag)stateTag).getString("Name");
                        check(blockName.equals("minecraft:structure_void") || machines.contains(blockName) || blockName.startsWith("unbound:") &&
                                assets.contains("assets/unbound/blockstates/" + blockName.substring(8) + ".json"),
                                "invalid block " + blockName);
                        if (def.tier() == 1) check(!blockName.equals("unbound_mega:orbital_harvester_core"), "no Hub well even in palette");
                    }
                    var entries = nbt.getList("blocks", Tag.TAG_COMPOUND);
                    check(nbt.getList("size", Tag.TAG_INT).getInt(1) >= 10, "template height");
                    check(entries.size() > 100, "nonempty template");
                    for (var entry : entries) {
                        var block = (CompoundTag) entry;
                        var pos = block.getList("pos", Tag.TAG_INT);
                        var size = nbt.getList("size", Tag.TAG_INT);
                        for (int axis = 0; axis < 3; axis++) {
                            check(pos.getInt(axis) >= 0 && pos.getInt(axis) < size.getInt(axis), "template bounds");
                        }
                        var absolute = center.offset(pos.getInt(0) - size.getInt(0)/2, pos.getInt(1) - 2, pos.getInt(2) - size.getInt(2)/2);
                        var id = palette.getCompound(block.getInt("state")).getString("Name");
                        if (id.equals("minecraft:structure_void")) {
                            check(OrbitalZones.buildable(def, absolute), "void must protect factory space");
                            continue;
                        }
                        check(id.startsWith("unbound:") || id.startsWith("unbound_mega:"), "palette");
                        check(!OrbitalZones.buildable(def, absolute), "clear player deck");
                        check(blocks.put(absolute, id) == null, "incremental templates " + absolute);
                    }
                }
                sealed(blocks, center, 20, 22);
                Wave3AChecks.wings(blocks,center);
                if (stage.stage()==3) sealed(blocks, center.offset(0,0,-33), 17, 10);
            }
            for (var box : def.zone().buildableBoxes()) {
                for (int x=box.min().getX(); x<=box.max().getX(); x++)
                    for (int z=box.min().getZ(); z<=box.max().getZ(); z++)
                        check(blocks.containsKey(center.offset(x,0,z)), "factory floor");
            }
            check(blocks.containsKey(center) && !blocks.containsKey(center.above()) && !blocks.containsKey(center.above(2)), "airlock");
            check("unbound_mega:space_elevator_terminal".equals(blocks.get(center.offset(0, 1, -6))), "terminal");
            check("unbound_mega:orbital_drop_sender".equals(blocks.get(center.offset(-5, 1, 12))), "sender");
            check(blocks.containsValue("unbound_mega:orbital_harvester_core") == (def.tier() == 2), "well confined to harvesters");
            for (int layer=-2;layer<=0;layer++)
                check((def.tier() == 3 ? "unbound:astral_glass" : "unbound:glassplast").equals(blocks.get(center.offset(0,layer,6))), "downward observation strip");
            System.out.println("Part B: checked palette and placement " + def.id() + " blocks=" + blocks.size());
            var random = net.minecraft.util.RandomSource.create(3);
            check(type.harvest(def, 1, random) == null, "no early mining");
            check((type.harvest(def, 2, random) != null) == (def.tier() == 2), "harvest by type");
        }
        check(MegaDefinitions.validate(defs).size() == 7, "built-in pack");
        check(dev.modmind.unbound_mega.compat.unbound.MegaAddon.builtIns().equals(
                defs.stream().map(def -> def.id().getPath()).sorted().toList()), "gravity index matches pack");
        PhaseTwoChecks.run();
        PhaseThreeChecks.run(defs, state, assets);
        Wave3AChecks.run();
        dev.modmind.unbound_mega.client.Wave3BChecks.run();
        Wave2AChecks.definition(defs);
    }

    private static void sealed(java.util.Map<BlockPos,String> blocks, BlockPos origin, int a, int b) {
        var open = new java.util.ArrayDeque<BlockPos>();
        var visited = new java.util.HashSet<BlockPos>();
        open.add(origin.above(5));
        while (!open.isEmpty()) {
            var p = open.removeFirst();
            if (!visited.add(p) || blocks.containsKey(p)) continue;
            var q = p.subtract(origin);
            // A single closed controller seals the other five cells at runtime.
            if (Math.abs(q.getX())==20 && q.getY()>=1 && q.getY()<=3
                    && (q.getZ()==0 || q.getZ()==Integer.signum(q.getX()))
                    && "unbound:airlock_door".equals(blocks.get(origin.offset(q.getX(),1,0)))) continue;
            check(Math.abs(q.getX()) < a && Math.abs(q.getZ()) < b && q.getY() > 0 && q.getY() < 60,
                    "station leak at " + q);
            for (var direction : net.minecraft.core.Direction.values()) open.add(p.relative(direction));
        }
        check(visited.size() > (2*a-1)*(2*b-1)*9, "clear hall volume");
    }

    private static void wave4A() throws IOException {
        var src=java.nio.file.Path.of("src/main/java/dev/modmind/unbound_mega");
        var machine=java.nio.file.Files.readString(src.resolve("machine/MachineEntity.java"));
        var zone=java.nio.file.Files.readString(src.resolve("core/realm/OrbitalZoneBuilder.java"));
        var fill=java.nio.file.Files.readString(src.resolve("machine/MachineBlock.java")).replaceAll("\\s+","");
        var anchors=java.nio.file.Files.readString(src.resolve("machine/Anchors.java"));
        var adapter=java.nio.file.Files.readString(src.resolve("compat/unbound/UnboundAdapterImpl.java"));
        var ports=java.nio.file.Files.readString(src.resolve("machine/PortBuffers.java"));
        check(zone.contains("ElevatorCabinEntity || player.isPassenger()) return;"),"rescue skips lift passengers");
        check(fill.contains("old.setValue(MultiblockProxyBlock.OPEN,false)")
                && fill.contains("defaultBlockState().setValue(MultiblockProxyBlock.OPEN,false)"),"solid legacy and new lifts");
        check(machine.contains("worldPosition.above(Footprint.height(role))") && machine.contains("safeOutside(")
                && machine.contains("unbound_mega:departure/"),"lift headroom and fallback");
        check(!zone.contains("buildable(def, placed.pos())") && zone.contains("isAir() ? placed : null"),"hoops and player blocks");
        check(zone.contains("addRegionTicket(STATION") && zone.contains("removeRegionTicket(STATION"),"station ticket lifecycle");
        check(!anchors.contains("board(") && !anchors.contains("teleport") && !machine.contains("Anchors.board"),"no anchor transit");
        check(adapter.contains("DEPTHS.toLanguageKey(\"body\"), Optional.of(Level.OVERWORLD.location())")
                && adapter.contains("RIFT.toLanguageKey(\"body\"), Optional.of(Level.END.location())")
                && machine.contains("inDomain(level.dimension(),false)"),"domain access");
        for (String type : List.of("mantle_drill","wormhole_tap","orbital_hub","orbital_harvester","stellar_forge","dyson_ring")) {
            check(dev.modmind.unbound_mega.core.OrbitalRules.dropEligible(type)==!List.of("mantle_drill","wormhole_tap").contains(type),"drop "+type);
            for (double size : new double[]{1,24,640,5000}) {
                double r=Orbit.radius(type,12,size,false);
                check(r>size && Orbit.position(type,Vec3.ZERO,r,1.8).length()>size,"orbital clearance "+type);
            }
        }
        check(machine.contains("OrbitalRules.dropEligible(def.type().getPath())"),"receiver filter");
        check(Orbit.swarm(0,0)==0 && Orbit.swarm(1,0)==16 && Orbit.swarm(0,1)==16
                && Orbit.swarm(Long.MAX_VALUE,Long.MAX_VALUE)==512,"early sail and beam growth");
        var pole=Orbit.position("stellar_forge",Vec3.ZERO,Orbit.radius("stellar_forge",0,1500,false),2);
        check(Math.abs(pole.length()-3105)<1e-6 && pole.y==1150 && pole.horizontalDistance()>1500*1.9 && Orbit.radius("dyson_ring",0,1000,false)==2310,"solar geometry");
        var approach=Orbit.approach(pole,Vec3.ZERO);
        check(Math.abs(approach.distanceTo(pole)-160)<1e-6 && approach.y<=1350 && approach.length()>pole.length(),"safe inclined approach");
        check(Orbit.radius("orbital_hub",500,25,true)==552,"mid orbit");
        check(Orbit.position("wormhole_tap",Vec3.ZERO,560,100).equals(new Vec3(560,90,-180)),"fixed rift");
        for (var mode : dev.modmind.unbound_mega.machine.LogisticsMode.values()) {
            boolean supply=mode==dev.modmind.unbound_mega.machine.LogisticsMode.SUPPLY;
            check(mode.externalInsert()==supply && mode.externalExtract()!=supply,"port isolation "+mode);
        }
        check(ports.contains("!owner.mode().externalExtract()") && ports.contains("owner.mode().externalInsert()"),"external handlers");
        check(java.nio.file.Files.readString(src.resolve("machine/GlobalLogisticsNetwork.java")).contains("source.buffers.inventory.extractItem"),"internal supply");
        for (String locale : List.of("zh_cn","en_us")) {
            var lang=JsonParser.parseString(resource("/assets/unbound_mega/lang/"+locale+".json")).getAsJsonObject();
            for (String id : List.of("mantle_drill_anchor","rift_tap_anchor","orbital_harvester_core","stellar_forge_core","orbital_drop_receiver","orbital_drop_sender")) {
                var tip=lang.get("block.unbound_mega."+id+".tip").getAsString();
                check(tip.contains(locale.equals("zh_cn")?"任意侧面及底面":"any side or bottom face")
                        && !tip.contains("底层") && !tip.contains("登站") && !tip.contains("to board"),id+" "+locale);
            }
        }
        var root=java.nio.file.Path.of("src/main/resources/data/unbound_mega/structure");
        int halls=0, hardScifiStations=0;
        try (var paths=java.nio.file.Files.walk(root)) {
            for (var file : paths.filter(p -> p.toString().endsWith(".nbt")).toList()) {
                var template=NbtIo.readCompressed(file,NbtAccounter.create(64000000));
                var palette=template.getList("palette",Tag.TAG_COMPOUND);
                var tsize=template.getList("size",Tag.TAG_INT);
                if (file.getParent().getFileName().toString().equals("stations")) {
                    check(tsize.getInt(0) > 64 && tsize.getInt(1) > 40 && tsize.getInt(2) > 40, "station size " + file);
                    int elevators = 0;
                    for (var entry : template.getList("blocks",Tag.TAG_COMPOUND)) {
                        var block=(CompoundTag)entry;
                        if (palette.getCompound(block.getInt("state")).getString("Name").equals("unbound_mega:quantum_elevator")) {
                            check(block.contains("nbt") && !block.getCompound("nbt").getString("FloorName").isEmpty(), "elevator floor nbt " + file);
                            elevators++;
                        }
                    }
                    check(elevators >= 4, "quantum elevators " + file);
                    hardScifiStations++;
                    continue;
                }
                int halfX=tsize.getInt(0)/2, halfZ=tsize.getInt(2)/2;
                boolean direct=List.of("drill","wormhole").contains(file.getParent().getFileName().toString());
                int doors=0,terminals=0;
                for (var entry : template.getList("blocks",Tag.TAG_COMPOUND)) {
                    var block=(CompoundTag)entry;
                    var state=palette.getCompound(block.getInt("state"));
                    String id=state.getString("Name");
                    if (id.equals("unbound_mega:space_elevator_terminal")) terminals++;
                    if (id.equals("unbound_mega:orbital_drop_sender")) check(!direct,"direct extraction "+file);
                    var p=block.getList("pos",Tag.TAG_INT);
                    int x=p.getInt(0)-halfX,y=p.getInt(1)-2,z=p.getInt(2)-halfZ;
                    if (id.equals("unbound:airlock_door")) {
                        var properties=state.getCompound("Properties");
                        check(Math.abs(x)==20 && y==1 && z==0 && properties.getAllKeys().equals(java.util.Set.of("facing","open"))
                                && properties.getString("open").equals("false") && properties.getString("facing").equals(x>0?"east":"west"),"single controller "+file);
                        doors++;
                    } else check(Math.abs(x)!=20 || y<1 || y>3 || z!=0 && z!=Integer.signum(x),"door space "+file);
                }
                check(doors==2*terminals,"two doors per hall "+file);
                halls+=terminals;
            }
        }
        check(halls==9,"nine station halls");
        check(hardScifiStations==6,"six hard-scifi megastructure stations");
        System.out.println("Wave 4A checks passed");
    }

    private static void atlas() {
        check(PlanetAtlas.WIDTH >= 512 && PlanetAtlas.HEIGHT >= 256, "atlas resolution");
        check(PlanetAtlas.abgr(0x123456,1,255) == 0xff563412, "native RGBA byte order");
        double period = PlanetAtlas.PERIOD;
        check(PlanetAtlas.orbitalAngle(period) == 0 && PlanetAtlas.orbitalAngle(1) > 0, "orbit wrap");
        check(PlanetAtlas.sunlight(0,0,-1,0) < -.99 &&
                PlanetAtlas.sunlight(0,0,-1,PlanetAtlas.orbitalAngle(period/2)) > .99 &&
                Math.abs(PlanetAtlas.sunlight(0,0,-1,PlanetAtlas.orbitalAngle(period/4))) < 1e-6, "terminator");
        for (var preset : List.of("earth","moon","mars","mercury","jupiter","sun_dyson","black_hole")) {
            var colors = new java.util.HashSet<Integer>();
            boolean cloud=false, night=false;
            for (int x=0;x<PlanetAtlas.WIDTH;x+=11) for (int y=0;y<PlanetAtlas.HEIGHT;y+=7) {
                var pixel = PlanetAtlas.sample(preset,x,y);
                colors.add(pixel.surface());
                cloud |= pixel.cloud() != 0;
                night |= pixel.night() != 0;
            }
            check(colors.size()>32 || preset.equals("black_hole"), "planet detail " + preset);
            check((cloud && night) == preset.equals("earth"), "cloud and night maps " + preset);
        }
    }

    private static void debugStages(MegastructureDef def) {
        var debug = new GlobalMegaState();
        check(dev.modmind.unbound_mega.core.MegaCommands.resolve(ResourceLocation.parse(def.id().getPath()))
                .equals(def.id()), "short command id");
        check(debug.unlock(def.id()) && !debug.unlock(def.id()), "idempotent unlock");
        check(!debug.completeDebugStage(def, 0, i -> false) && debug.view(def.id()).currentStage() == 0
                && debug.view(def.id()).deliveredMaterials().isEmpty(), "failed placement leaves no supplies");
        for (int i = 0; i < def.stages().size(); i++) {
            int expected = i;
            check(debug.completeDebugStage(def, i, index -> index == expected), "ordered assembly");
        }
        check(!debug.completeDebugStage(def, def.stages().size(), i -> true)
                && debug.view(def.id()).contributors().isEmpty(), "no repeated stage or artificial credit");
    }

    private static void stateAndNetwork(MegastructureDef def) throws Exception {
        var state = new GlobalMegaState();
        var iron = ResourceLocation.parse("minecraft:iron_block");
        var glass = ResourceLocation.parse("minecraft:glass");
        var gold = ResourceLocation.parse("minecraft:gold_block");
        var a = new UUID(0, 1);
        var b = new UUID(0, 2);
        var empty = JournalSnapshots.create(List.of(), state);
        check(empty.entries().isEmpty() && !state.isDirty(), "true empty state");
        roundTrip(empty);
        var initial = JournalSnapshots.create(List.of(def), state).entries().getFirst();
        check(!initial.unlocked() && initial.currentStage() == 0 && initial.totalStages() == 2, "locked");
        check(initial.missing().getLast().count() == 3_000_000_000L, "initial deficit");
        check(state.recordDelivery(def, iron, 64, a, "A") == 0, "no locked delivery");
        check(state.unlock(ID) && state.isDirty() && state.revision() == 1, "permanent unlock");
        check(!state.unlock(ID) && state.revision() == 1, "idempotence");
        check(!state.recordCompletedStage(def, 1), "no phantom stage");
        check(state.recordDelivery(def, gold, 8, a, "A") == 0, "reject wrong material");
        check(state.recordDelivery(def, glass, 2_500_000_000L, a, "A") == 2_500_000_000L, "long delivery");
        check(state.recordDelivery(def, iron, Long.MAX_VALUE, b, "B") == 64, "cap accepted amount");
        check(state.recordDelivery(def, iron, 1, b, "B") == 0, "no overfill");
        var pos = GlobalPos.of(OrbitalZones.DIMENSION, new BlockPos(-123, 8, 456));
        check(state.setLinked(ID, GlobalMegaState.Link.RECEIVER, pos, true), "receiver");
        check(state.setLinked(ID, GlobalMegaState.Link.ELEVATOR, pos, true), "elevator");
        check(!state.setLinked(ID, GlobalMegaState.Link.ELEVATOR, pos, true), "no duplicate link");
        var loaded = GlobalMegaState.load(state.save(new CompoundTag(), null), null);
        check(loaded.view(ID).equals(state.view(ID)) && !loaded.isDirty(), "NBT round trip");
        check(loaded.setLinked(ID, GlobalMegaState.Link.RECEIVER, pos, false)
                && loaded.view(ID).linkedElevators().size() == 1, "independent links");
        check(new GlobalMegaState().view(ID).currentStage() == 0 && !new GlobalMegaState().view(ID).unlocked(), "separate save");
        check(JournalSnapshots.create(List.of(), loaded).entries().isEmpty(), "removed definition hidden");
        var snapshot = JournalSnapshots.create(List.of(def), loaded);
        var entry = snapshot.entries().getFirst();
        check(entry.unlocked() && entry.missing().size() == 1 && entry.missing().getFirst().count() == 500_000_000L, "deficit");
        check(entry.contributors().getFirst().score() == 2_500_000_000L, "long score and ranking");
        immutable(() -> snapshot.entries().clear(), "read-only entries");
        immutable(() -> entry.missing().clear(), "read-only deficit");
        immutable(() -> entry.contributors().clear(), "read-only contributors");
        immutable(() -> loaded.view(ID).deliveredMaterials().clear(), "read-only state");
        roundTrip(snapshot);
        roundTrip(new MegaJournalSnapshot(List.of(initial)));
        check(ProviderChecks.session(snapshot), "provider cache and disconnect");
        check(loaded.recordDelivery(def, glass, Long.MAX_VALUE, a, "A") == 500_000_000L, "remaining commitment");
        check(!loaded.recordCompletedStage(def, 2) && loaded.recordCompletedStage(def, 1), "ordered stage");
        check(entry.currentStage() == 0 && entry.missing().size() == 1, "snapshot independent of changes");
        var stage1 = GlobalMegaState.load(loaded.save(new CompoundTag(), null), null);
        check(stage1.view(ID).currentStage() == 1 && stage1.view(ID).deliveredMaterials().isEmpty(), "stage persisted");
        check(JournalSnapshots.create(List.of(def), stage1).entries().getFirst().missing().getFirst().item().equals(gold), "next stage");
        check(stage1.recordDelivery(def, gold, 8, b, "B") == 8 && stage1.recordCompletedStage(def, 2), "stage two");
        check(JournalSnapshots.create(List.of(def), stage1).entries().getFirst().missing().isEmpty(), "complete project");
        check(stage1.recordDelivery(def, gold, 1, b, "B") == 0, "no post-completion credit");
        var bad = new FriendlyByteBuf(Unpooled.buffer());
        try {
            bad.writeVarInt(Integer.MAX_VALUE);
            reject(() -> JournalPayload.CODEC.decode(bad), "unbounded client list");
        } finally {
            bad.release();
        }
    }

    private static void roundTrip(MegaJournalSnapshot snapshot) {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            JournalPayload.CODEC.encode(buf, new JournalPayload(snapshot));
            check(JournalPayload.CODEC.decode(buf).snapshot().equals(snapshot) && buf.readableBytes() == 0, "wire round trip");
        } finally {
            buf.release();
        }
    }

    private static void immutable(Runnable change, String name) {
        try {
            change.run();
        } catch (UnsupportedOperationException expected) {
            checks++;
            return;
        }
        throw new AssertionError(name);
    }

    private static String resource(String path) throws IOException {
        try (var input = PhaseZeroChecks.class.getResourceAsStream(path)) {
            if (input == null) throw new AssertionError("missing " + path);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static MegastructureDef read(String json) throws IOException {
        return new DefinitionReader(item -> item.getNamespace().equals("minecraft")).read(ID, new StringReader(json));
    }

    private static void validate(String json) throws IOException {
        MegaDefinitions.validate(List.of(read(json)));
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        checks++;
    }

    @FunctionalInterface private interface Checked { void run() throws Exception; }
    private static void reject(Checked code, String name) throws Exception {
        try {
            code.run();
        } catch (IllegalArgumentException | IllegalStateException | ArithmeticException | IOException expected) {
            checks++;
            return;
        }
        throw new AssertionError("accepted " + name);
    }
}
