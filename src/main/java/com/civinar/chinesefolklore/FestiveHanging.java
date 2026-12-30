package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.block;
import static com.civinar.chinesefolklore.GardenDecor.BEAMS;
import static com.civinar.chinesefolklore.GardenDecor.FACE;
import java.util.Locale;
import net.minecraft.core.*;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** A single anchor per piece. Wall and overhead mountings never transfer to one another. */
final class FestiveHanging extends Block {
    enum Mount implements StringRepresentable {
        WALL, CEILING, BEAM;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    static final EnumProperty<Mount> MOUNT = EnumProperty.create("mount", Mount.class);
    static final DeferredBlock<FestiveHanging> KNOT = block("chinese_knot", () -> new FestiveHanging(3, 0));
    static final DeferredBlock<FestiveHanging> SILK = block("red_silk", () -> new FestiveHanging(0, 2));
    static final DeferredBlock<FestiveHanging> STREAMERS = block("hanging_streamers", () -> new FestiveHanging(0, 3));
    static void register() {}

    private final VoxelShape north, south, west, east, acrossX, acrossZ;

    private FestiveHanging(int inset, int bottom) {
        super(Properties.of().strength(.15f).sound(SoundType.WOOL).noCollission().noOcclusion()
                .pushReaction(PushReaction.DESTROY));
        registerDefaultState(defaultBlockState().setValue(FACE, Direction.NORTH).setValue(MOUNT, Mount.WALL));
        int end = 16 - inset;
        north = box(inset,bottom,13,end,16,16);
        south = box(inset,bottom,0,end,16,3);
        west = box(13,bottom,inset,16,16,end);
        east = box(0,bottom,inset,3,16,end);
        acrossX = box(inset,bottom,6.5,end,16,9.5);
        acrossZ = box(6.5,bottom,inset,9.5,16,end);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(FACE, MOUNT);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        Direction face = state.getValue(FACE);
        if (state.getValue(MOUNT) != Mount.WALL) return face.getAxis() == Direction.Axis.Z ? acrossX : acrossZ;
        return switch (face) {
            case NORTH -> north;
            case SOUTH -> south;
            case WEST -> west;
            default -> east;
        };
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACE, rotation.rotate(state.getValue(FACE)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACE, mirror.mirror(state.getValue(FACE)));
    }

    private static Direction support(BlockState state) {
        return state.getValue(MOUNT) == Mount.WALL ? state.getValue(FACE).getOpposite() : Direction.UP;
    }
    private static Mount overhead(BlockState anchor) {
        return anchor.is(BEAMS) ? Mount.BEAM : Mount.CEILING;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var side = context.getClickedFace();
        if (side == Direction.UP) return null;
        if (side.getAxis().isHorizontal()) return defaultBlockState().setValue(FACE, side);
        var above = context.getLevel().getBlockState(context.getClickedPos().above());
        return defaultBlockState().setValue(FACE, context.getHorizontalDirection().getOpposite())
                .setValue(MOUNT, overhead(above));
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        var side = support(state);
        var anchor = pos.relative(side);
        if (!world.hasChunkAt(anchor)) return false;
        var base = world.getBlockState(anchor);
        if (side == Direction.UP) return base.is(BEAMS) || canSupportCenter(world, anchor, Direction.DOWN);
        return base.isFaceSturdy(world, anchor, side.getOpposite());
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other,
                                               LevelAccessor world, BlockPos pos, BlockPos neighbour) {
        if (side != support(state)) return state;
        if (!state.canSurvive(world, pos)) return Blocks.AIR.defaultBlockState();
        return side == Direction.UP ? state.setValue(MOUNT, overhead(other)) : state;
    }
}
