package dev.modmind.unbound_mega_api;

import dev.modmind.unbound_mega_api.compat.DysonPort;
import dev.modmind.unbound_mega_api.compat.NoopUnboundPort;
import dev.modmind.unbound_mega_api.compat.NoticeLevel;
import dev.modmind.unbound_mega_api.compat.UnboundPort;
import dev.modmind.unbound_mega_api.compat.UnlockCondition;
import dev.modmind.unbound_mega_api.definition.*;
import dev.modmind.unbound_mega_api.journal.MegaJournalProvider;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.Contributor;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.Entry;
import dev.modmind.unbound_mega_api.journal.MegaJournalSnapshot.Material;
import dev.modmind.unbound_mega_api.registry.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Consumer test running in a fresh JVM with the built JAR and the platform classpath. */
public final class ContractCheck {
    private static final ResourceLocation ID = ResourceLocation.parse("test:orbit");
    private static final UnlockCondition UNLOCK = new UnlockCondition("server_any_player", "landed_or_discovered", ID);
    private static final long LARGE = 4_294_967_297L;
    private static final List<String> report = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Path jar = Path.of(UnboundPort.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        check(Files.isRegularFile(jar) && jar.toString().endsWith(".jar"), "API must load from binary JAR");
        String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar)));
        report.add("Java " + Runtime.version() + " | " + jar.getFileName() + " | SHA-256 " + sha);
        checkJournal();
        checkPorts();
        MegastructureDef definition = checkDefinition();
        checkHooks(definition);
        Path file = Path.of("reports", "contract-check.txt");
        Files.createDirectories(file.getParent());
        Files.write(file, report);
        report.forEach(System.out::println);
    }

    private static void checkJournal() {
        check(!MegaJournalProvider.isPresent() && MegaJournalProvider.current().isEmpty(), "absent provider");
        check(MegaJournalSnapshot.empty().entries().isEmpty(), "empty snapshot");
        var missing = new ArrayList<>(List.of(new Material(ID, LARGE)));
        var contributors = new ArrayList<>(List.of(new Contributor("A", LARGE)));
        var entry = new Entry(ID, "orbit", 20, ID, "title", "summary", "mechanics", "access",
                true, 1, 2, missing, contributors);
        var entries = new ArrayList<>(List.of(entry));
        var snapshot = new MegaJournalSnapshot(entries);
        frozen(entries, snapshot.entries());
        frozen(missing, entry.missing());
        frozen(contributors, entry.contributors());
        MegaJournalProvider.register(() -> snapshot);
        check(MegaJournalProvider.isPresent(), "registered provider");
        var result = MegaJournalProvider.current().orElseThrow().snapshot().entries().getFirst();
        check(result.missing().getFirst().count() == LARGE && result.contributors().getFirst().score() == LARGE,
                "journal counters must remain long");
        reject(NullPointerException.class, () -> MegaJournalProvider.register(null));
        check(MegaJournalProvider.current().orElseThrow().snapshot() == snapshot, "failed registration kept provider");
        MegaJournalProvider.register(MegaJournalSnapshot::empty);
        check(MegaJournalProvider.current().orElseThrow().snapshot().entries().isEmpty(), "provider replacement");
        reject(IllegalArgumentException.class, () -> new Material(ID, -1));
        reject(IllegalArgumentException.class, () -> new Entry(ID, "x", 0, ID, "t", "s", "m", "a",
                true, 3, 2, List.of(), List.of()));
        report.add("PASS journal | absence, registration, replacement, snapshot, 64-bit counts, bounds");
    }

    private static void checkPorts() {
        var defaults = new ArrayList<String>();
        int abstractMethods = 0;
        for (var method : UnboundPort.class.getDeclaredMethods()) {
            if (method.isDefault()) defaults.add(method.getName());
            if (java.lang.reflect.Modifier.isAbstract(method.getModifiers())) abstractMethods++;
        }
        check(abstractMethods == 14, "UnboundPort legacy abstract method count");
        check(defaults.stream().sorted().toList().equals(List.of("isTargetDiscovered", "listAllTargets",
                "listStarSystems", "onAnyPlayerTargetDiscovered")), "UnboundPort discovery defaults");
        UnboundPort noop = new NoopUnboundPort();
        check(noop.listStarSystems().isEmpty() && noop.listAllTargets().isEmpty()
                && !noop.isTargetDiscovered(null, ID), "no-op discovery");
        noop.onAnyPlayerTargetDiscovered((p, id) -> { throw new AssertionError("unexpected discovery"); });
        check(noop.findBody(ID).isEmpty() && noop.findBodyByDimension(null).isEmpty()
                && noop.allBodies().isEmpty() && !noop.isSpaceDimension(null), "no-op bodies");
        check(!noop.hasPlayerUnlocked(null, UNLOCK) && noop.getPilotedShipInSpace(null).isEmpty()
                && !noop.dockShipToZone(null, null, ID) && !noop.undockShipToSpace(null, ID), "no-op travel");
        noop.onAnyPlayerBodyReached((p, body) -> { throw new AssertionError("unexpected body event"); });
        noop.onAnyPlayerLanded((p, dim) -> { throw new AssertionError("unexpected landing"); });
        noop.registerGravityZone(null, null, 1, 0.35f);
        noop.maintainPressurizedSphere(null, null, null, 1);
        noop.releasePressurizedSphere(null, null);
        noop.showClientNotice(null, NoticeLevel.INFO);
        UnboundPort mock = new NoopUnboundPort() {
            @Override public boolean hasPlayerUnlocked(ServerPlayer player, UnlockCondition condition) {
                return UNLOCK.equals(condition);
            }
        };
        check(mock.hasPlayerUnlocked(null, UNLOCK) && !noop.hasPlayerUnlocked(null, UNLOCK), "independent adapters");
        DysonPort dyson = new MockDyson();
        dyson.setSolarSails(LARGE);
        dyson.setNodeProgress(ID, 7);
        check(dyson.solarSails() == LARGE && dyson.nodeProgress(ID) == 7
                && dyson.nodeProgress(ResourceLocation.parse("test:other")) == 0, "separate shell nodes");
        report.add("PASS ports | 14 legacy methods, 4 discovery defaults, substitutable mock, solar sails and independent nodes");
    }

    private static MegastructureDef checkDefinition() {
        var corner = new BlockPos.MutableBlockPos(-28, 2, -28);
        var box = new BuildableBox(corner, new BlockPos(28, 26, 28));
        corner.set(99, 99, 99);
        check(box.min().equals(new BlockPos(-28, 2, -28)), "mutable position leaked");
        var boxes = new ArrayList<>(List.of(box));
        var zone = new OrbitalZone(2, 0.35f, 48, boxes);
        var materials = new ArrayList<>(List.of(new MaterialRequirement(ID, LARGE)));
        var stage = new StageSpec(1, "stage", ID, materials);
        var stages = new ArrayList<>(List.of(stage));
        var outputs = new ArrayList<>(List.of(new WeightedOutput(ID, 4, 60)));
        var config = new BehaviorConfig(2000, 40, outputs);
        var def = new MegastructureDef(ID, ID, 2, "orbit", ID, ID,
                new SpaceAnchor(ID, 18.0, 0.002, 24), UNLOCK, zone,
                new SkyboxProfile(ID, ID, 1.35, 0.15, true, "#6CE5FF"), stages, config,
                new JournalSpec(20, ID, "summary", "mechanics", "access"));
        frozen(boxes, zone.buildableBoxes());
        frozen(materials, stage.requirements());
        frozen(stages, def.stages());
        frozen(outputs, config.outputs());
        check(def.stages().getFirst().requirements().getFirst().count() == LARGE, "material count");
        reject(IllegalArgumentException.class, () -> new BuildableBox(box.max(), box.min()));
        reject(IllegalArgumentException.class, () -> new OrbitalZone(0, Float.NaN, 48, List.of()));
        reject(IllegalArgumentException.class, () -> new StageSpec(0, "stage", ID, List.of()));
        reject(IllegalArgumentException.class, () -> new MaterialRequirement(ID, 0));
        reject(IllegalArgumentException.class, () -> new BehaviorConfig(10, 0, config.outputs()));
        report.add("PASS definitions | templates, requirements, outputs, boxes, mutable position isolation, bounds");
        return def;
    }

    private static void frozen(List<?> source, List<?> exposed) {
        source.clear();
        check(exposed.size() == 1, "list aliased its caller");
        reject(UnsupportedOperationException.class, exposed::clear);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static void reject(Class<? extends RuntimeException> expected, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (expected.isInstance(ex)) return;
            throw ex;
        }
        throw new AssertionError("expected " + expected.getName());
    }

    private static final class MockDyson implements DysonPort {
        private long sails;
        private final Map<ResourceLocation, Long> nodes = new HashMap<>();
        @Override public long solarSails() { return sails; }
        @Override public void setSolarSails(long count) { sails = count; }
        @Override public long nodeProgress(ResourceLocation nodeId) { return nodes.getOrDefault(nodeId, 0L); }
        @Override public void setNodeProgress(ResourceLocation nodeId, long units) { nodes.put(nodeId, units); }
    }

    private record TestContext(MegastructureDef definition, UnboundPort unbound, DysonPort dyson) implements MegaContext {
        @Override public boolean unlocked() { return true; }
        @Override public int currentStage() { return 1; }
        @Override public Map<ResourceLocation, Long> deliveredMaterials() { return Map.of(); }
    }

    private static void checkHooks(MegastructureDef def) {
        MegaContext ctx = new TestContext(def, new NoopUnboundPort(), new MockDyson());
        var completed = new AtomicInteger();
        MegastructureType type = new MegastructureType() {
            @Override public ResourceLocation typeId() { return ID; }
            @Override public void onStageCompleted(MegaContext context, int stage) { completed.set(stage); }
            @Override public List<TelemetryLine> describeTelemetry(MegaReadView view) {
                return List.of(new TelemetryLine("stage", Integer.toString(view.currentStage())));
            }
        };
        MegastructureTypeRegistry types = new MegastructureTypeRegistry() {
            private final Map<ResourceLocation, MegastructureType> byId = new HashMap<>();
            @Override public void register(MegastructureType value) {
                if (byId.putIfAbsent(value.typeId(), value) != null) throw new IllegalArgumentException();
            }
            @Override public Optional<MegastructureType> find(ResourceLocation id) { return Optional.ofNullable(byId.get(id)); }
        };
        BehaviorRegistry behaviors = new BehaviorRegistry() {
            private final Map<ResourceLocation, MegaBehavior> byId = new HashMap<>();
            @Override public void register(ResourceLocation id, MegaBehavior value) {
                if (byId.putIfAbsent(id, value) != null) throw new IllegalArgumentException();
            }
            @Override public Optional<MegaBehavior> find(ResourceLocation id) { return Optional.ofNullable(byId.get(id)); }
        };
        check(types.find(ID).isEmpty() && behaviors.find(ID).isEmpty(), "empty registries");
        types.register(type);
        behaviors.register(ID, c -> types.find(c.definition().type()).orElseThrow().onStageCompleted(c, c.currentStage()));
        reject(IllegalArgumentException.class, () -> types.register(type));
        reject(IllegalArgumentException.class, () -> behaviors.register(ID, c -> {}));
        behaviors.find(ID).orElseThrow().tick(ctx);
        type.tick(ctx);
        check(completed.get() == 1 && type.describeTelemetry(ctx).equals(List.of(new TelemetryLine("stage", "1"))),
                "lifecycle and telemetry");
        report.add("PASS extension hooks | mock registries, duplicate detection, dispatch, default tick, telemetry");
    }
}
