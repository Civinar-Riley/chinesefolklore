package com.civinar.chinesefolklore;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

/** Vertical seats join the beam's recessed body to columns and brackets above or below. */
final class TimberBeam extends JoinedRun {
    private final VoxelShape[] seated=new VoxelShape[64];
    TimberBeam(String part,String timber,Block prototype,int[][] profile) {
        super(part,timber,prototype,profile);
        registerDefaultState(defaultBlockState().setValue(UP,false).setValue(DOWN,false));
        for(int mask=1;mask<16;mask++) for(int seats=0;seats<4;seats++) {
            var shape=shapes[mask];
            if((seats&1)!=0) shape=Shapes.or(shape,box(4,12,4,12,16,12));
            if((seats&2)!=0) shape=Shapes.or(shape,box(4,0,4,12,4,12));
            seated[mask+16*seats]=shape.optimize();
        }
    }
    private boolean connects(BlockState other) {
        return other.getBlock() instanceof TimberSupport post && timber.equals(post.timber);
    }
    private boolean above(BlockState other) {
        if(connects(other)) return true;
        if(other.getBlock() instanceof Architecture piece) return switch(piece.part) {
            case "sloping_tile","eave_tile","upturned_eave","sloping_ridge" -> true;default -> false;
        };
        var name=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(other.getBlock());
        return name.equals(ChineseFolklore.id("roof_tile_stairs")) || name.equals(ChineseFolklore.id("roof_tiles"));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);b.add(UP,DOWN);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        var state=super.getStateForPlacement(c);var w=c.getLevel();var p=c.getClickedPos();
        if(w.hasChunkAt(p.above())) state=state.setValue(UP,above(w.getBlockState(p.above())));
        if(w.hasChunkAt(p.below())) state=state.setValue(DOWN,connects(w.getBlockState(p.below())));
        return state;
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState other,LevelAccessor w,BlockPos pos,BlockPos adjacent) {
        if(side==Direction.UP) return state.setValue(UP,above(other));
        if(side==Direction.DOWN) return state.setValue(DOWN,connects(other));
        return super.updateShape(state,side,other,w,pos,adjacent);
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter w,BlockPos pos,CollisionContext context) {
        return seated[arms(state)+(state.getValue(UP)?16:0)+(state.getValue(DOWN)?32:0)];
    }
}
