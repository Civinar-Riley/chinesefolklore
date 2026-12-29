package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;

final class CrocodileHead extends Block {
    static final DirectionProperty FACE = BlockStateProperties.HORIZONTAL_FACING;
    CrocodileHead() { super(Properties.of().strength(.8f).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY).noOcclusion()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        return face.getAxis().isHorizontal() ? defaultBlockState().setValue(FACE, face) : null;
    }
    @Override protected BlockState rotate(BlockState state, Rotation r) { return state.setValue(FACE, r.rotate(state.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState state, Mirror m) { return rotate(state, m.getRotation(state.getValue(FACE))); }
    @Override protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        Direction face = state.getValue(FACE);
        BlockPos wall = pos.relative(face.getOpposite());
        return world.getBlockState(wall).isFaceSturdy(world, wall, face);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor world, BlockPos pos, BlockPos from) {
        return side == state.getValue(FACE).getOpposite() && !canSurvive(state, world, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext c) {
        return switch (state.getValue(FACE)) {
            case NORTH -> box(2, 4, 2, 14, 13, 16);
            case SOUTH -> box(2, 4, 0, 14, 13, 14);
            case WEST -> box(2, 4, 2, 16, 13, 14);
            default -> box(0, 4, 2, 14, 13, 14);
        };
    }
}
