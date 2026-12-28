package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.block;
import net.minecraft.core.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The craftable figure has only block states, even at a haunted site. */
final class PaperFigure extends DoublePlantBlock {
    static final DeferredBlock<PaperFigure> FIGURE=block("paper_doll",PaperFigure::new);
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape LOWER=box(1,0,5,15,16,11), UPPER=box(1,0,5,15,14,11);
    private static final VoxelShape SIDE_LOWER=box(5,0,1,11,16,15), SIDE_UPPER=box(5,0,1,11,14,15);
    static void register() {}
    PaperFigure() { super(Properties.of().strength(.2f).sound(SoundType.BAMBOO).noOcclusion().pushReaction(PushReaction.DESTROY)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACE);
    }
    @Override protected boolean mayPlaceOn(BlockState floor,BlockGetter world,BlockPos pos) {
        return floor.isFaceSturdy(world,pos,Direction.UP);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var state=super.getStateForPlacement(ctx);
        return state==null ? null : state.setValue(FACE,ctx.getHorizontalDirection().getOpposite());
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack) {
        level.setBlock(pos.above(),state.setValue(HALF,DoubleBlockHalf.UPPER),Block.UPDATE_ALL);
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
        boolean upper=state.getValue(HALF)==DoubleBlockHalf.UPPER;
        if (state.getValue(FACE).getAxis()==Direction.Axis.Z) return upper ? UPPER : LOWER;
        return upper ? SIDE_UPPER : SIDE_LOWER;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) { return s.setValue(FACE,m.mirror(s.getValue(FACE))); }
}
