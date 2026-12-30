package com.civinar.chinesefolklore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.*;

/** A stand-alone panel keeps its placement axis when its neighbours are removed. */
final class LatticeBlock extends IronBarsBlock {
    static final BooleanProperty ALONG_X = BooleanProperty.create("along_x");
    private static final VoxelShape X = box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape Z = box(7, 0, 0, 9, 16, 16);
    private final String wood;
    private final ResourceLocation planks;
    private final TagKey<Block> logs;

    LatticeBlock(String wood) {
        super(Properties.ofFullCopy(Blocks.GLASS_PANE).strength(1.5f).sound(SoundType.WOOD).noOcclusion());
        this.wood = wood;
        String namespace = wood.equals("peach") ? ChineseFolklore.ID : "minecraft";
        planks = ResourceLocation.fromNamespaceAndPath(namespace, wood + "_planks");
        logs = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(namespace,
                wood.equals("bamboo") ? "bamboo_blocks" : wood + "_logs"));
    }

    boolean connects(BlockState neighbour) {
        return neighbour.getBlock() instanceof LatticeBlock other ? wood.equals(other.wood)
                : neighbour.is(logs) || planks.equals(BuiltInRegistries.BLOCK.getKey(neighbour.getBlock()));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ALONG_X);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        BlockState state = defaultBlockState().setValue(ALONG_X, ctx.getHorizontalDirection().getAxis() == Direction.Axis.Z)
                .setValue(WATERLOGGED, ctx.getLevel().getFluidState(pos).is(Fluids.WATER));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), connects(ctx.getLevel().getBlockState(pos.relative(d))));
        }
        return state;
    }

    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return side.getAxis().isHorizontal() ? state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(other)) : state;
    }

    @Override protected BlockState rotate(BlockState state, Rotation rot) {
        BlockState turned = super.rotate(state, rot);
        return rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90 ? turned.cycle(ALONG_X) : turned;
    }

    // A corner uses individual short arms and must never borrow a flat panel's outer rail.
    static Direction.Axis panelAxis(BlockState state) {
        boolean x = state.getValue(EAST) || state.getValue(WEST);
        boolean z = state.getValue(NORTH) || state.getValue(SOUTH);
        if (x && z) return null;
        return x || !z && state.getValue(ALONG_X) ? Direction.Axis.X : Direction.Axis.Z;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        var axis = panelAxis(state);
        if (axis == null) return super.getShape(state, level, pos, ctx);
        return axis == Direction.Axis.X ? X : Z;
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return getShape(state, level, pos, ctx);
    }
    @Override protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) { return 0; }
    @Override protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }
}
