package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;

/** A thin, non-colliding cut-paper panel attached to a wall or window. */
final class PaperCut extends Block {
    static final DirectionProperty FACE = BlockStateProperties.HORIZONTAL_FACING;
    PaperCut() { super(Properties.of().strength(0).sound(SoundType.GRASS).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var side=ctx.getClickedFace();
        return side.getAxis().isHorizontal() ? defaultBlockState().setValue(FACE,side) : null;
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        var face=s.getValue(FACE);var wall=p.relative(face.getOpposite());var block=w.getBlockState(wall);
        return block.isFaceSturdy(w,wall,face)
                || block.getBlock() instanceof IronBarsBlock || block.getBlock() instanceof LatticeBlock;
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState other,LevelAccessor w,BlockPos p,BlockPos from) {
        return side==s.getValue(FACE).getOpposite() && !canSurvive(s,w,p) ? Blocks.AIR.defaultBlockState() : s;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return s.setValue(FACE,m.mirror(s.getValue(FACE))); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
        return switch(s.getValue(FACE)) {
            case NORTH -> box(1,1,15,15,15,16);
            case SOUTH -> box(1,1,0,15,15,1);
            case WEST -> box(15,1,1,16,15,15);
            default -> box(0,1,1,1,15,15);
        };
    }
}
