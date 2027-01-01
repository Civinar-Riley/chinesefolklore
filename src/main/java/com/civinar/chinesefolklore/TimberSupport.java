package com.civinar.chinesefolklore;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;

/** Short tenons close the inset between a round post or bracket and the end of a beam. */
final class TimberSupport extends Architecture {
    private static final Direction[] SIDES={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    private static final BooleanProperty[] LINKS={NORTH,EAST,SOUTH,WEST};
    private static final VoxelShape[] TENONS={
        box(4,5,0,12,11,8),box(8,5,4,16,11,12),box(4,5,8,12,11,16),box(0,5,4,8,11,12)
    };
    private final VoxelShape[][] joined=new VoxelShape[4][16];
    final String timber;

    TimberSupport(String part,String timber,Block prototype,int[][] boxes) {
        super(part,prototype,boxes);this.timber=timber;
        registerDefaultState(defaultBlockState().setValue(NORTH,false).setValue(EAST,false).setValue(SOUTH,false).setValue(WEST,false));
        for(Direction face:SIDES) for(int mask=0;mask<16;mask++) {
            var shape=shapes.get(face);
            for(int i=0;i<4;i++) if((mask & 1<<i)!=0) {
                shape=Shapes.or(shape,TENONS[i]);
                // The two wider collars continue the moulding of a carved beam.
                shape=Shapes.or(shape,collar(SIDES[i],3,5),collar(SIDES[i],11,13));
            }
            joined[face.get2DDataValue()][mask]=shape.optimize();
        }
    }
    private static VoxelShape collar(Direction side,int y,int top) {
        return switch(side) {
            case NORTH -> box(3,y,0,13,top,8);case EAST -> box(8,y,3,16,top,13);
            case SOUTH -> box(3,y,8,13,top,16);case WEST -> box(0,y,3,8,top,13);
            default -> throw new IllegalArgumentException(side.toString());
        };
    }
    private boolean connects(BlockState state) {
        return state.getBlock() instanceof TimberBeam beam && timber.equals(beam.timber);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);b.add(NORTH,EAST,SOUTH,WEST);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var s=super.getStateForPlacement(context);var w=context.getLevel();
        for(int i=0;i<4;i++) {var p=context.getClickedPos().relative(SIDES[i]);
            if(w.hasChunkAt(p)) s=s.setValue(LINKS[i],connects(w.getBlockState(p)));}
        return s;
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState other,LevelAccessor w,BlockPos pos,BlockPos adjacent) {
        for(int i=0;i<4;i++) if(SIDES[i]==side) return state.setValue(LINKS[i],connects(other));
        return state;
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation) {
        var s=super.rotate(state,rotation);
        for(int i=0;i<4;i++) for(int j=0;j<4;j++) if(SIDES[j]==rotation.rotate(SIDES[i])) s=s.setValue(LINKS[j],state.getValue(LINKS[i]));
        return s;
    }
    @Override protected BlockState mirror(BlockState state,Mirror mirror) {
        var s=state.setValue(HORIZONTAL_FACING,mirror.mirror(state.getValue(HORIZONTAL_FACING)));
        for(int i=0;i<4;i++) for(int j=0;j<4;j++) if(SIDES[j]==mirror.mirror(SIDES[i])) s=s.setValue(LINKS[j],state.getValue(LINKS[i]));
        return s;
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter w,BlockPos pos,CollisionContext context) {
        int mask=0;for(int i=0;i<4;i++) if(state.getValue(LINKS[i])) mask|=1<<i;
        return joined[state.getValue(HORIZONTAL_FACING).get2DDataValue()][mask];
    }
}
