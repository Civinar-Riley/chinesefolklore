package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

/** The same trophy can stand on a shelf or hang on any solid wall. */
final class KingHead extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty WALL=BooleanProperty.create("wall");
    KingHead() { super(Properties.of().strength(1).sound(SoundType.METAL).noOcclusion()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACE,WALL); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var face=ctx.getClickedFace();
        if (face==Direction.DOWN) return null;
        return defaultBlockState().setValue(WALL,face!=Direction.UP).setValue(FACE,face==Direction.UP?ctx.getHorizontalDirection().getOpposite():face);
    }
    @Override protected BlockState rotate(BlockState state,Rotation r) { return state.setValue(FACE,r.rotate(state.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return rotate(s,m.getRotation(s.getValue(FACE))); }
    static Direction support(BlockState s) { return s.getValue(WALL)?s.getValue(FACE).getOpposite():Direction.DOWN; }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos pos) {
        var side=support(s); var at=pos.relative(side);
        return w.getBlockState(at).isFaceSturdy(w,at,side.getOpposite());
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState other,LevelAccessor w,BlockPos pos,BlockPos from) {
        return side==support(state) && !canSurvive(state,w,pos)?Blocks.AIR.defaultBlockState():state;
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext c) {
        var face=support(state);
        return box(2+face.getStepX()*2,1+face.getStepY(),2+face.getStepZ()*2,14+face.getStepX()*2,15+face.getStepY(),14+face.getStepZ()*2);
    }
}
