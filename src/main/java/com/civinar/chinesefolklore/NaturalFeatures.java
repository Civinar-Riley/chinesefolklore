package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** One call per chunk. Saplings directly use the tree feature, independent of wild density. */
final class NaturalFeatures extends Feature<NoneFeatureConfiguration> {
    enum Kind { TREE, ORE, CLUSTER }
    private final Kind kind;

    static void register() {
        FEATURES.register("wild_peach", () -> new NaturalFeatures(Kind.TREE));
        FEATURES.register("cinnabar_veins", () -> new NaturalFeatures(Kind.ORE));
        FEATURES.register("cinnabar_outcrop", () -> new NaturalFeatures(Kind.CLUSTER));
    }

    private NaturalFeatures(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos origin = ctx.origin();
        if (kind == Kind.TREE) {
            if (random.nextDouble() >= (SPEC.isLoaded() ? PEACH_RATE.get() : 1.0) / 8.0) return false;
            var tree = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("peach_tree"));
            var wild = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(id("wild_peach"));
            for (int i = 0; tree != null && i < 8; i++) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        origin.offset(random.nextInt(16), 0, random.nextInt(16)));
                // A chunk can straddle a biome border. Check the planting site as well as the origin.
                var biome = level.getBiome(top);
                if (biome.value().coldEnoughToSnow(top) || !ctx.chunkGenerator().getBiomeGenerationSettings(biome).hasFeature(wild)
                        || !level.getBlockState(top.below()).is(BlockTags.DIRT)) continue;
                if (tree.place(level, ctx.chunkGenerator(), random, top)) return true;
            }
            return false;
        }
        double rate = SPEC.isLoaded() ? ORE_RATE.get() : 1.0;
        if (kind == Kind.CLUSTER) return random.nextDouble() < rate / 16.0 && placeCluster(level, origin, random);
        int attempts = (int) (3 * rate + random.nextDouble());
        boolean changed = false;
        for (int i = 0; i < attempts; i++) {
            BlockPos seed = underground(origin, random);
            int size = 4 + random.nextInt(5);
            if (!replaceable(level.getBlockState(seed))) continue;
            var vein = new java.util.ArrayList<BlockPos>(size);
            vein.add(seed);
            for (int j = 0; j < 48 && vein.size() < size; j++) {
                BlockPos next = vein.get(random.nextInt(vein.size())).relative(Direction.getRandom(random));
                if (next.getY() >= -16 && next.getY() <= 48 && !vein.contains(next) && replaceable(level.getBlockState(next))) vein.add(next);
            }
            if (vein.size() < 4) continue;
            for (BlockPos pos : vein) level.setBlock(pos, (pos.getY() < 0 ? DEEP_ORE : ChineseFolklore.ORE).get().defaultBlockState(), 2);
            changed = true;
        }
        return changed;
    }

    private static BlockPos underground(BlockPos origin, RandomSource random) {
        return new BlockPos(origin.getX() + random.nextInt(16), random.nextInt(65) - 16, origin.getZ() + random.nextInt(16));
    }
    private static boolean replaceable(BlockState state) {
        return state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
    }
    private static boolean placeCluster(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos start = underground(origin, random);
        for (int i = 0; i < 65; i++) {
            BlockPos pos = start.atY((start.getY() + 16 + i) % 65 - 16);
            if (!level.isEmptyBlock(pos) || level.canSeeSky(pos)) continue;
            for (Direction d : Direction.allShuffled(random)) {
                BlockState s = CLUSTER.get().defaultBlockState().setValue(AmethystClusterBlock.FACING, d);
                if (replaceable(level.getBlockState(pos.relative(d.getOpposite()))) && s.canSurvive(level, pos)) {
                    return level.setBlock(pos, s, 2);
                }
            }
        }
        return false;
    }
}
