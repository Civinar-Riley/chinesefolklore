package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

/** A weathered doorway charm in a generated mortuary. It cannot be harvested as a seal. */
final class OldPaper extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    OldPaper() { super(Properties.of().noCollission().noLootTable().instabreak().sound(SoundType.GRASS)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE); }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext ctx) {
        return switch(s.getValue(FACE)) {
            case NORTH -> box(5,1,15,11,15,16);
            case SOUTH -> box(5,1,0,11,15,1);
            case EAST -> box(0,1,5,1,15,11);
            default -> box(15,1,5,16,15,11);
        };
    }
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor w,BlockPos pos,BlockPos from) {
        return d==s.getValue(FACE).getOpposite() && !other.isFaceSturdy(w,from,d.getOpposite())?Blocks.AIR.defaultBlockState():s;
    }
}
