package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Counts generated blocks in a fresh normal world, without invoking individual features by hand. */
@EventBusSubscriber(modid = ID)
public final class WorldSurvey {
    private static final int SIDE = 40;
    private static WorldSurvey active;
    static volatile boolean complete;
    private final ChunkPos center;
    private int scanned, eligible, trees, ore, deep, clusters, invalid;
    private int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;

    private WorldSurvey(ChunkPos center) { this.center = center; }
    static void start(ServerPlayer player) {
        player.setGameMode(GameType.SPECTATOR);
        active = new WorldSurvey(player.chunkPosition());
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        if (active == null) return;
        var world = event.getServer().overworld();
        for (int i = 0; i < 4; i++) active.sample(world);
        if (active.scanned % 400 == 0) {
            System.out.printf("FOLKLORE_SURVEY seed=%d center=%s chunks=%d eligible=%d trees=%d ore=%d deep=%d clusters=%d y=%d..%d invalid=%d%n",
                    world.getSeed(), active.center, active.scanned, active.eligible, active.trees, active.ore,
                    active.deep, active.clusters, active.minY, active.maxY, active.invalid);
        }
        if (active.scanned == SIDE * SIDE) {
            active = null;
            complete = true;
        }
    }
    private void sample(ServerLevel world) {
        var chunk = world.getChunk(center.x - SIDE/2 + scanned % SIDE, center.z - SIDE/2 + scanned / SIDE);
        scanned++;
        var base = chunk.getPos().getWorldPosition();
        var surface = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
        var wild = world.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(id("wild_peach"));
        var generator = world.getChunkSource().getGenerator();
        if (generator.getBiomeGenerationSettings(world.getBiome(surface)).hasFeature(wild)) eligible++;
        for (int i = 0; i < chunk.getSections().length; i++) {
            var section = chunk.getSection(i);
            if (!section.maybeHas(s -> s.is(LOG.get()) || s.is(ORE.get()) || s.is(DEEP_ORE.get()) || s.is(CLUSTER.get()))) continue;
            int y0 = chunk.getSectionYFromSectionIndex(i) * 16;
            for (int index = 0; index < 4096; index++) {
                int x = index & 15, z = (index >> 4) & 15, y = index >> 8;
                var state = section.getBlockState(x,y,z);
                int height = y0+y;
                if (state.is(LOG.get()) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y) {
                    var root = base.offset(x,height,z);
                    if (chunk.getBlockState(root.below()).is(BlockTags.DIRT)) {
                        trees++;
                        var biome = world.getBiome(root);
                        if (!generator.getBiomeGenerationSettings(biome).hasFeature(wild) || biome.value().coldEnoughToSnow(root)) invalid++;
                    }
                    continue;
                }
                if (state.is(ORE.get())) ore++;
                else if (state.is(DEEP_ORE.get())) deep++;
                else if (state.is(CLUSTER.get())) clusters++;
                else continue;
                minY = Math.min(minY, height);
                maxY = Math.max(maxY, height);
                if (height < -16 || height > 48 || (!state.is(CLUSTER.get()) && state.is(DEEP_ORE.get()) != (height < 0))) invalid++;
            }
        }
    }
}
