package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.*;

/** Freestanding carvings. No block entity, ticking light source or permanent seat. */
final class Courtyard extends Block {
    private static final VoxelShape LION_SHAPE=Shapes.or(box(1,0,1,15,3,15),box(2,3,2,14,16,14));
    private static final VoxelShape LAMP_SHAPE=Shapes.or(box(2,0,2,14,2,14),box(4,2,4,12,11,12),
            box(1,11,1,15,13,15),box(5,13,5,11,16,11));
    private static final VoxelShape STOOL_SHAPE=box(2,0,2,14,8,14);
    static final DeferredBlock<Courtyard> LEFT=block("stone_lion_left",()->new Courtyard(LION_SHAPE,0));
    static final DeferredBlock<Courtyard> RIGHT=block("stone_lion_right",()->new Courtyard(LION_SHAPE,0));
    static final DeferredBlock<Courtyard> LAMP=block("stone_lantern",()->new Courtyard(LAMP_SHAPE,14));
    static final DeferredBlock<Courtyard> STOOL=block("stone_stool",()->new Courtyard(STOOL_SHAPE,0));
    static final DeferredItem<Item> SET=ITEMS.register("stone_lion_set",()->new Item(new Item.Properties()) {
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            if(w.isClientSide)return InteractionResultHolder.success(p.getItemInHand(hand));
            if(DecorationKit.unpack(p,hand,this,LEFT.get(),RIGHT.get()))return InteractionResultHolder.success(p.getItemInHand(hand));
            p.displayClientMessage(Component.translatable("courtyard."+ID+".kit_full"),true);
            return InteractionResultHolder.fail(p.getItemInHand(hand));
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag f) {
            lines.add(Component.translatable("courtyard."+ID+".kit_contents"));
        }
    });
    private final VoxelShape shape;
    static void register() {}
    private Courtyard(VoxelShape shape,int light) {
        super(Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s->light));
        this.shape=shape;
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(HORIZONTAL_FACING);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext c) {return shape;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var s=defaultBlockState().setValue(HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
        return s.canSurvive(ctx.getLevel(),ctx.getClickedPos())?s:null;
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos pos) {
        return w.hasChunkAt(pos.below()) && w.getBlockState(pos.below()).isFaceSturdy(w,pos.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState neighbor,LevelAccessor w,BlockPos p,BlockPos q) {
        return side==Direction.DOWN && !s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {return s.setValue(HORIZONTAL_FACING,m.mirror(s.getValue(HORIZONTAL_FACING)));}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player p,BlockHitResult hit) {
        if(!s.is(STOOL.get()))return InteractionResult.PASS;
        if(!w.mayInteract(p,pos) || !s.canSurvive(w,pos))return InteractionResult.FAIL;
        return Seating.sit(s,w,pos,p,false);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving) {
        if(!w.isClientSide && s.is(STOOL.get()) && !next.is(this))Seating.clearSeats(w,p,p);
        super.onRemove(s,w,p,next,moving);
    }
}
