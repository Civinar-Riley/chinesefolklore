package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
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

/** One two-block panel; adjacent panels remain independently recoverable. */
final class FoldingScreen extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final EnumProperty<DoubleBlockHalf> HALF=BlockStateProperties.DOUBLE_BLOCK_HALF;
    static final BooleanProperty LEFT=BooleanProperty.create("left"),RIGHT=BooleanProperty.create("right");
    static final DeferredBlock<FoldingScreen> PEACH=block("peach_folding_screen",FoldingScreen::new);
    static final DeferredBlock<FoldingScreen> DARK=block("dark_oak_folding_screen",FoldingScreen::new);
    private static final VoxelShape LOWER_X=Shapes.or(box(0,4,7,16,16,9),box(2,0,4,4,4,12),box(12,0,4,14,4,12));
    private static final VoxelShape LOWER_Z=Shapes.or(box(7,4,0,9,16,16),box(4,0,2,12,4,4),box(4,0,12,12,4,14));
    private static final VoxelShape UPPER_X=box(0,0,7,16,15,9),UPPER_Z=box(7,0,0,9,15,16);
    static void register() {}
    FoldingScreen() {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion().pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH).setValue(HALF,DoubleBlockHalf.LOWER).setValue(LEFT,false).setValue(RIGHT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE,HALF,LEFT,RIGHT);}
    static BlockPos companion(BlockPos p,BlockState s) {return s.getValue(HALF)==DoubleBlockHalf.LOWER?p.above():p.below();}
    private boolean samePanel(BlockState a,BlockState b) {return b.is(this) && a.getValue(FACE)==b.getValue(FACE) && a.getValue(HALF)!=b.getValue(HALF);}
    private boolean joins(BlockState s,BlockState n) {return n.is(this) && n.getValue(FACE)==s.getValue(FACE) && n.getValue(HALF)==s.getValue(HALF);}
    private BlockState connected(BlockState s,LevelReader w,BlockPos p) {
        var left=p.relative(s.getValue(FACE).getCounterClockWise());var right=p.relative(s.getValue(FACE).getClockWise());
        return s.setValue(LEFT,w.hasChunkAt(left) && joins(s,w.getBlockState(left))).setValue(RIGHT,w.hasChunkAt(right) && joins(s,w.getBlockState(right)));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var w=ctx.getLevel();var p=ctx.getClickedPos();var s=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
        for(int y=0;y<2;y++) {
            var at=p.above(y);var part=s.setValue(HALF,y==0?DoubleBlockHalf.LOWER:DoubleBlockHalf.UPPER);
            if(w.isOutsideBuildHeight(at) || !w.getWorldBorder().isWithinBounds(at) || !w.hasChunkAt(at)
                    || y==1 && !w.getBlockState(at).canBeReplaced(ctx) || !w.isUnobstructed(part,at,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !w.mayInteract(ctx.getPlayer(),at))return null;
        }
        return s.canSurvive(w,p)?connected(s,w,p):null;
    }
    @Override public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity user,ItemStack item) {
        var upper=s.setValue(HALF,DoubleBlockHalf.UPPER);w.setBlock(p.above(),connected(upper,w,p.above()),UPDATE_ALL);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        if(!w.hasChunkAt(p.below()))return false;
        return s.getValue(HALF)==DoubleBlockHalf.UPPER?samePanel(s,w.getBlockState(p.below())):w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState n,LevelAccessor w,BlockPos p,BlockPos q) {
        if(side==Direction.DOWN && !s.canSurvive(w,p))return Blocks.AIR.defaultBlockState();
        if(side.getAxis().isHorizontal())return connected(s,w,p);
        return s;
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving) {
        if(next.is(this))return;super.onRemove(s,w,p,next,moving);if(w.isClientSide)return;
        var other=companion(p,s);if(w.hasChunkAt(other) && samePanel(s,w.getBlockState(other)))w.removeBlock(other,false);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
        boolean x=s.getValue(FACE).getAxis()==Direction.Axis.Z;return s.getValue(HALF)==DoubleBlockHalf.LOWER?(x?LOWER_X:LOWER_Z):(x?UPPER_X:UPPER_Z);
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {
        var result=s.setValue(FACE,m.mirror(s.getValue(FACE)));return m==Mirror.NONE?result:result.setValue(LEFT,s.getValue(RIGHT)).setValue(RIGHT,s.getValue(LEFT));
    }
}
