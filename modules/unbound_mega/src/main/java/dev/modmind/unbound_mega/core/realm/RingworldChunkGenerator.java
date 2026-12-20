package dev.modmind.unbound_mega.core.realm;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * Phase 5 v3: Kardashev-II Hard-Sci-Fi Metallic Ringworld ChunkGenerator.
 * - 100% Unbound metallic superstructure decks, conduits, plasma canals, elevated maglev skyways,
 *   and towering 42-block Orbital Relay Monolith Spires at every 192x192 sector node.
 * - Sterile void biome (zero villages, zero villagers, zero hostile spawns, zero dirt outside domes).
 * - Mathematically airtight sealed glassplast ecological biodomes with illuminated lagoons,
 *   multi-species botanical canopies, central solar growth beacons, and pressurized glass airlock portals.
 */
public final class RingworldChunkGenerator extends ChunkGenerator {
    public static final MapCodec<RingworldChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
    ).apply(inst, RingworldChunkGenerator::new));

    private static final int SURFACE_Y = 64;
    private static final double DOME_R = 22.0;

    private static final class Palette {
        final BlockState bedrock      = Blocks.BEDROCK.defaultBlockState();
        final BlockState hullBase     = resolve("unbound:deck_hull", Blocks.DEEPSLATE_TILES);
        final BlockState darkPlate    = resolve("unbound:dark_plating", Blocks.POLISHED_DEEPSLATE);
        final BlockState deckFloor    = resolve("unbound:deck_floor", Blocks.POLISHED_BASALT);
        final BlockState orbitalPlate = resolve("unbound:orbital_plate", Blocks.IRON_BLOCK);
        final BlockState obsPlate     = resolve("unbound:observatory_plating", Blocks.SMOOTH_QUARTZ);
        final BlockState hullRib      = resolve("unbound:hull_rib", Blocks.DEEPSLATE_BRICKS);
        final BlockState gildedBrick  = resolve("unbound:gilded_furnace_bricks", Blocks.NETHER_BRICKS);
        final BlockState lampCyan     = resolve("unbound:station_lamp", Blocks.SEA_LANTERN);
        final BlockState lampGold     = resolve("unbound:astral_lamp", Blocks.SHROOMLIGHT);
        final BlockState glassClear   = resolve("unbound:glassplast", Blocks.GLASS);
        final BlockState glassAstral  = resolve("unbound:astral_glass", Blocks.LIGHT_BLUE_STAINED_GLASS);
        final BlockState glassCyan    = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        final BlockState glassGold    = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
        final BlockState grass        = Blocks.GRASS_BLOCK.defaultBlockState();
        final BlockState moss         = Blocks.MOSS_BLOCK.defaultBlockState();
        final BlockState dirt         = Blocks.DIRT.defaultBlockState();
        final BlockState water        = Blocks.WATER.defaultBlockState();
        final BlockState oakLog       = Blocks.OAK_LOG.defaultBlockState();
        final BlockState cherryLog    = Blocks.CHERRY_LOG.defaultBlockState();
        final BlockState azaleaLeaves = Blocks.AZALEA_LEAVES.defaultBlockState();
        final BlockState blossom      = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState();
        final BlockState cherryLeaves = Blocks.CHERRY_LEAVES.defaultBlockState();

        private static BlockState resolve(String id, Block fallback) {
            return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(fallback).defaultBlockState();
        }
    }

    private volatile Palette cachedPalette;

    private Palette pal() {
        Palette p = cachedPalette;
        if (p == null) {
            p = new Palette();
            cachedPalette = p;
        }
        return p;
    }

    public RingworldChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getGenDepth() { return 384; }

    @Override
    public int getSeaLevel() { return 63; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        var p = pal();
        var pos = new BlockPos.MutableBlockPos();
        int chunkX = chunk.getPos().getMinBlockX();
        int chunkZ = chunk.getPos().getMinBlockZ();
        var oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);

        for (int lx = 0; lx < 16; lx++) {
            int wx = chunkX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = chunkZ + lz;
                buildColumn(p, chunk, pos, lx, lz, wx, wz, oceanFloor, worldSurface);
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    private static void put(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int lx, int y, int lz,
                            BlockState state, Heightmap oceanFloor, Heightmap worldSurface) {
        pos.set(lx, y, lz);
        chunk.setBlockState(pos, state, false);
        oceanFloor.update(lx, y, lz, state);
        worldSurface.update(lx, y, lz, state);
    }

    private static int domeHeight(int dx, int dz) {
        double r2 = dx * (double) dx + dz * (double) dz;
        if (r2 > DOME_R * DOME_R) return SURFACE_Y;
        return SURFACE_Y + (int) Math.round(Math.sqrt(Math.max(0.0, DOME_R * DOME_R - r2)) * 0.92);
    }

    private void buildColumn(Palette p, ChunkAccess chunk, BlockPos.MutableBlockPos pos, int lx, int lz, int wx, int wz,
                             Heightmap oceanFloor, Heightmap worldSurface) {
        // 1. Solid titanium keel substructure (y = 0..47)
        put(chunk, pos, lx, 0, lz, p.bedrock, oceanFloor, worldSurface);
        for (int y = 1; y <= 47; y++) {
            put(chunk, pos, lx, y, lz, y < 12 ? p.hullBase : p.darkPlate, oceanFloor, worldSurface);
        }

        // 2. Monumental Octagonal Arrival Citadel Starport Plaza at (0, 64, 0)
        int ax = Math.abs(wx), az = Math.abs(wz);
        if (ax <= 24 && az <= 24 && ax + az <= 36) {
            for (int y = 48; y <= 61; y++) put(chunk, pos, lx, y, lz, p.hullBase, oceanFloor, worldSurface);
            boolean edge = ax == 24 || az == 24 || ax + az == 36;
            boolean hPad = (ax == 4 && az <= 5) || (az == 0 && ax <= 3);
            boolean innerRing = Math.max(ax, az) == 10;
            boolean conduitGlass = (Math.max(ax, az) >= 12 && Math.max(ax, az) <= 14) && ax > 2 && az > 2;
            boolean outerRing = Math.max(ax, az) == 18;
            if (conduitGlass) {
                put(chunk, pos, lx, 62, lz, ((ax + az) % 2 == 0) ? p.lampCyan : p.darkPlate, oceanFloor, worldSurface);
                put(chunk, pos, lx, 63, lz, p.glassCyan, oceanFloor, worldSurface);
                put(chunk, pos, lx, SURFACE_Y, lz, p.glassClear, oceanFloor, worldSurface);
            } else {
                put(chunk, pos, lx, 62, lz, p.hullBase, oceanFloor, worldSurface);
                put(chunk, pos, lx, 63, lz, p.darkPlate, oceanFloor, worldSurface);
                BlockState top = hPad ? p.lampGold
                        : (innerRing && ((ax + az) % 2 == 0)) ? p.lampCyan
                        : (outerRing && ((ax + az) % 3 == 0)) ? p.lampGold
                        : edge ? p.hullRib
                        : (ax % 6 == 0 || az % 6 == 0) ? p.orbitalPlate : p.deckFloor;
                put(chunk, pos, lx, SURFACE_Y, lz, top, oceanFloor, worldSurface);
            }
            if (edge && ((ax + az) % 3 == 0)) {
                put(chunk, pos, lx, SURFACE_Y + 1, lz, p.lampCyan, oceanFloor, worldSurface);
            }
            // 4 Soaring 26-block Sci-Fi Telemetry Monolith Towers framing the Arrival Starport
            if (ax >= 17 && ax <= 20 && az >= 17 && az <= 20) {
                int h = (ax >= 18 && ax <= 19 && az >= 18 && az <= 19) ? 26 : 8;
                for (int y = 65; y <= 64 + h; y++) {
                    BlockState spire = (y == 64 + h || y % 6 == 0) ? p.lampCyan
                            : (y % 6 == 3 && h == 26) ? p.glassAstral
                            : (y <= 68 ? p.hullRib : p.orbitalPlate);
                    put(chunk, pos, lx, y, lz, spire, oceanFloor, worldSurface);
                }
            }
            return;
        }

        // 3. Towering 42-Block Sci-Fi Sector Relay Monolith Spires at every (0, 0) mod 192 intersection (excluding spawn!)
        int secX = Math.floorDiv(wx + 96, 192) * 192;
        int secZ = Math.floorDiv(wz + 96, 192) * 192;
        if (secX != 0 || secZ != 0) {
            int sx = Math.abs(wx - secX), sz = Math.abs(wz - secZ);
            if (sx <= 11 && sz <= 11 && sx + sz <= 17) {
                for (int y = 48; y <= 63; y++) put(chunk, pos, lx, y, lz, p.hullBase, oceanFloor, worldSurface);
                put(chunk, pos, lx, SURFACE_Y, lz, (sx == 11 || sz == 11) ? p.hullRib : p.orbitalPlate, oceanFloor, worldSurface);
                int tierH = (sx <= 2 && sz <= 2) ? 42
                        : (sx <= 4 && sz <= 4) ? 28
                        : (sx <= 7 && sz <= 7 && sx + sz <= 11) ? 16
                        : (sx == 9 && sz == 9) ? 10 : 0;
                for (int y = 65; y <= 64 + tierH; y++) {
                    boolean isCorner = (tierH == 42 && sx == 2 && sz == 2)
                            || (tierH == 28 && sx == 4 && sz == 4)
                            || (tierH == 16 && (sx == 7 || sz == 7));
                    boolean isBand = (y % 7 == 0) || y == 64 + tierH;
                    boolean isWindow = !isCorner && !isBand && ((y % 7 == 2) || (y % 7 == 4));
                    BlockState tower = isBand ? ((tierH == 42) ? p.lampGold : p.lampCyan)
                            : isCorner ? p.hullRib
                            : isWindow ? p.glassAstral
                            : (tierH >= 28 ? p.darkPlate : p.orbitalPlate);
                    put(chunk, pos, lx, y, lz, tower, oceanFloor, worldSurface);
                }
                return;
            }
        }

        // 4. Mathematically Airtight Sealed Glassplast Ecological Biodomes (every 192x192 grid, centered at (96, 96) mod 192)
        int cellX = Math.floorDiv(wx, 192) * 192 + 96;
        int cellZ = Math.floorDiv(wz, 192) * 192 + 96;
        int dx = wx - cellX, dz = wz - cellZ;
        int r2 = dx * dx + dz * dz;
        if (r2 <= 24 * 24) {
            boolean cherryBiome = ((Math.floorDiv(wx, 192) + Math.floorDiv(wz, 192)) & 1) != 0;
            for (int y = 48; y <= 61; y++) put(chunk, pos, lx, y, lz, p.hullBase, oceanFloor, worldSurface);
            double dist = Math.sqrt(r2);
            if (dist <= 20.5) {
                if (dist <= 6.2) {
                    // Illuminated biosphere lagoon + central glowing solar growth spire
                    put(chunk, pos, lx, 62, lz, (dx == 0 || dz == 0) ? p.lampCyan : p.darkPlate, oceanFloor, worldSurface);
                    put(chunk, pos, lx, 63, lz, p.water, oceanFloor, worldSurface);
                    put(chunk, pos, lx, 64, lz, p.water, oceanFloor, worldSurface);
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                        int beaconH = (dx == 0 && dz == 0) ? 14 : 3;
                        for (int y = 63; y <= 64 + beaconH; y++) {
                            BlockState col = (y == 64 + beaconH || y % 4 == 0) ? p.lampGold
                                    : (dx == 0 && dz == 0) ? p.glassAstral : p.orbitalPlate;
                            put(chunk, pos, lx, y, lz, col, oceanFloor, worldSurface);
                        }
                    }
                } else {
                    put(chunk, pos, lx, 62, lz, p.dirt, oceanFloor, worldSurface);
                    put(chunk, pos, lx, 63, lz, p.dirt, oceanFloor, worldSurface);
                    boolean walkway = (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && dist > 6.2;
                    put(chunk, pos, lx, 64, lz, walkway ? p.obsPlate : (((wx ^ wz) & 3) == 0 ? p.moss : p.grass), oceanFloor, worldSurface);
                    if ((Math.abs(dx) == 10 && Math.abs(dz) == 10) || (Math.abs(dx) == 12 && dz == 0) || (dx == 0 && Math.abs(dz) == 12)) {
                        for (int ty = 65; ty <= 70; ty++) put(chunk, pos, lx, ty, lz, cherryBiome ? p.cherryLog : p.oakLog, oceanFloor, worldSurface);
                        put(chunk, pos, lx, 71, lz, cherryBiome ? p.cherryLeaves : p.blossom, oceanFloor, worldSurface);
                    } else if (nearTreeCanopy(dx, dz)) {
                        put(chunk, pos, lx, 69, lz, cherryBiome ? p.cherryLeaves : p.azaleaLeaves, oceanFloor, worldSurface);
                        put(chunk, pos, lx, 70, lz, cherryBiome ? p.cherryLeaves : (((wx + wz) & 1) == 0 ? p.azaleaLeaves : p.blossom), oceanFloor, worldSurface);
                    }
                }
            } else {
                // Heavy armored Unbound foundation collar ring
                put(chunk, pos, lx, 62, lz, p.hullBase, oceanFloor, worldSurface);
                put(chunk, pos, lx, 63, lz, p.hullRib, oceanFloor, worldSurface);
                put(chunk, pos, lx, 64, lz, ((dx + dz) % 4 == 0) ? p.lampCyan : p.orbitalPlate, oceanFloor, worldSurface);
            }

            // 100% AIRTIGHT SEALED Dome Shell: every single block [minNeighborY .. domeY] sealed with zero open holes!
            int topY = domeHeight(dx, dz);
            if (topY > SURFACE_Y) {
                int minNeighbor = Math.min(
                        Math.min(domeHeight(dx - 1, dz), domeHeight(dx + 1, dz)),
                        Math.min(domeHeight(dx, dz - 1), domeHeight(dx, dz + 1))
                );
                int lowY = Math.max(SURFACE_Y + 1, minNeighbor);
                boolean meridian = Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1;
                for (int y = lowY; y <= topY; y++) {
                    // Pressurized illuminated glass airlock bulkhead frames on the 4 cardinal axes (100% sealed!)
                    boolean portalGlass = ((Math.abs(dx) <= 1 && Math.abs(dz) >= 19) || (Math.abs(dz) <= 1 && Math.abs(dx) >= 19)) && y <= 68;
                    boolean portalFrame = ((Math.abs(dx) == 2 && Math.abs(dz) >= 19) || (Math.abs(dz) == 2 && Math.abs(dx) >= 19)) && y <= 69
                            || (((Math.abs(dx) <= 2 && Math.abs(dz) >= 19) || (Math.abs(dz) <= 2 && Math.abs(dx) >= 19)) && y == 69);
                    BlockState shell = portalGlass ? p.glassCyan
                            : portalFrame ? (y == 69 ? p.lampCyan : p.hullRib)
                            : meridian ? p.hullRib
                            : (y == 74 || y == 80) ? p.orbitalPlate
                            : (y % 5 == 0 ? p.glassAstral : p.glassClear);
                    put(chunk, pos, lx, y, lz, shell, oceanFloor, worldSurface);
                }
            }
            return;
        }

        // 5. Recessed Cyan & Gold Plasma Conduit Canals (every 64 blocks along Z) with sleek Maglev Viaduct Bridges
        int mz = Math.floorMod(wz, 64);
        int canalBand = Math.floorDiv(wz, 64);
        boolean goldCanal = (canalBand & 1) != 0;
        boolean bridge = Math.floorMod(wx, 48) >= 21 && Math.floorMod(wx, 48) <= 27;
        if (mz <= 6) {
            for (int y = 48; y <= 59; y++) put(chunk, pos, lx, y, lz, p.hullBase, oceanFloor, worldSurface);
            if (mz == 0 || mz == 6) {
                for (int y = 60; y <= 64; y++) put(chunk, pos, lx, y, lz, y == 64 ? p.hullRib : p.darkPlate, oceanFloor, worldSurface);
            } else {
                put(chunk, pos, lx, 60, lz, (mz == 3 || (wx % 4 == 0)) ? (goldCanal ? p.lampGold : p.lampCyan) : p.darkPlate, oceanFloor, worldSurface);
                put(chunk, pos, lx, 61, lz, goldCanal ? p.glassGold : p.glassCyan, oceanFloor, worldSurface);
                put(chunk, pos, lx, 62, lz, p.glassClear, oceanFloor, worldSurface);
                if (bridge) {
                    put(chunk, pos, lx, 64, lz, (mz == 3) ? (goldCanal ? p.lampGold : p.lampCyan) : p.orbitalPlate, oceanFloor, worldSurface);
                }
            }
            return;
        }

        // 6. Deep Terraced Titanium Thermal Radiator Trenches running North-South (every 96 blocks along X)
        int mx = Math.floorMod(wx, 96);
        if (mx <= 8) {
            int edgeDist = Math.min(mx, 8 - mx);
            int floorY = 64 - edgeDist * 3;
            for (int y = 48; y < floorY; y++) put(chunk, pos, lx, y, lz, p.hullBase, oceanFloor, worldSurface);
            if (mx == 4) {
                put(chunk, pos, lx, floorY, lz, (wz % 4 == 0) ? p.lampGold : p.gildedBrick, oceanFloor, worldSurface);
            } else {
                put(chunk, pos, lx, floorY, lz, edgeDist == 0 ? p.hullRib : (edgeDist == 2 ? p.orbitalPlate : p.darkPlate), oceanFloor, worldSurface);
            }
            if (Math.floorMod(wz, 48) >= 22 && Math.floorMod(wz, 48) <= 26) {
                put(chunk, pos, lx, 64, lz, mx == 4 ? p.lampCyan : p.orbitalPlate, oceanFloor, worldSurface);
            }
            return;
        }

        // 7. Sleek Multi-Tier High-Tech Unbound Metallic Deck Plains (y = 48..64)
        for (int y = 48; y <= 63; y++) put(chunk, pos, lx, y, lz, y < 56 ? p.hullBase : p.darkPlate, oceanFloor, worldSurface);
        int gx = Math.floorMod(wx, 32), gz = Math.floorMod(wz, 32);
        boolean macroBorder = gx == 0 || gz == 0;
        boolean subRib = gx == 16 || gz == 16;
        boolean powerLine = (gx == 1 && gz % 4 == 0) || (gz == 1 && gx % 4 == 0);
        boolean hubNode = (gx == 0 && gz == 0) || (gx == 16 && gz == 16);
        boolean panelInset = gx >= 4 && gx <= 12 && gz >= 4 && gz <= 12 || gx >= 20 && gx <= 28 && gz >= 20 && gz <= 28;
        BlockState surface = hubNode ? p.lampCyan
                : powerLine ? p.lampGold
                : macroBorder ? p.hullRib
                : subRib ? p.orbitalPlate
                : panelInset ? p.darkPlate : p.deckFloor;
        put(chunk, pos, lx, SURFACE_Y, lz, surface, oceanFloor, worldSurface);

        // 8. Elevated Maglev Skyway Viaducts & Transverse Megastructure Rib Buttresses (every 128 blocks along Z)
        int ribZ = Math.floorMod(wz, 128);
        if (ribZ >= 62 && ribZ <= 66) {
            if (Math.floorMod(wx, 24) <= 1 && (ribZ == 63 || ribZ == 65)) {
                for (int y = 65; y <= 70; y++) put(chunk, pos, lx, y, lz, p.hullRib, oceanFloor, worldSurface);
            }
            BlockState deck = (ribZ == 64) ? (wx % 4 == 0 ? p.lampCyan : p.obsPlate)
                    : (ribZ == 62 || ribZ == 66) ? p.hullRib : p.deckFloor;
            put(chunk, pos, lx, 71, lz, deck, oceanFloor, worldSurface);
            if ((ribZ == 62 || ribZ == 66) && wx % 6 == 0) {
                put(chunk, pos, lx, 72, lz, p.glassAstral, oceanFloor, worldSurface);
            }
        }
    }

    private static boolean nearTreeCanopy(int dx, int dz) {
        int[][] centers = {{10,10},{-10,10},{10,-10},{-10,-10},{12,0},{-12,0},{0,12},{0,-12}};
        for (int[] c : centers) {
            int rx = dx - c[0], rz = dz - c[1];
            if (rx * rx + rz * rz <= 5 && (rx != 0 || rz != 0)) return true;
        }
        return false;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return SURFACE_Y + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        var p = pal();
        BlockState[] states = new BlockState[SURFACE_Y + 1];
        states[0] = p.bedrock;
        for (int y = 1; y < SURFACE_Y; y++) states[y] = p.hullBase;
        states[SURFACE_Y] = p.deckFloor;
        return new NoiseColumn(0, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Ringworld Megastructure Grid v3");
    }
}
