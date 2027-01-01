package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.TemplePanel.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The temple artwork as one recoverable 3 x 3 x 1 decorative wall. */
final class TaijiMural extends Block {
    static final DeferredBlock<TaijiMural> MURAL=BLOCKS.register("taiji_mural",TaijiMural::new);
    static {
        ITEMS.register("taiji_mural",()->new BlockItem(MURAL.get(),new Item.Properties()) {
            @Override public void appendHoverText(ItemStack stack,TooltipContext context,java.util.List<Component> lines,TooltipFlag flag) {
                super.appendHoverText(stack,context,lines,flag);
                lines.add(Component.translatable("mural."+ID+".placement").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("mural."+ID+".recovery").withStyle(ChatFormatting.GRAY));
            }
        });
    }
    static void register() {}
    TaijiMural() {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(TILE,7).setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {builder.add(TILE,FACE);}
    /** Bottom centre is the clicked placement cell; tiles run left-to-right, top-to-bottom. */
    static BlockPos part(BlockPos bottom,Direction face,int tile) {
        return bottom.relative(face.getCounterClockWise(),tile%3-1).above(2-tile/3);
    }
    static BlockPos origin(BlockPos at,BlockState state) {
        int tile=state.getValue(TILE);
        return at.relative(state.getValue(FACE).getCounterClockWise(),1-tile%3).below(2-tile/3);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var world=context.getLevel();var bottom=context.getClickedPos();var player=context.getPlayer();
        var state=defaultBlockState().setValue(FACE,context.getHorizontalDirection().getOpposite());
        // Validate the final facing too, including items carrying block-state components.
        state=context.getItemInHand().getOrDefault(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY).apply(state).setValue(TILE,7);
        for(int tile=0;tile<9;tile++) {
            var at=part(bottom,state.getValue(FACE),tile);
            if(world.isOutsideBuildHeight(at) || !world.getWorldBorder().isWithinBounds(at) || !world.hasChunkAt(at)
                    || !world.getBlockState(at).getFluidState().isEmpty()
                    || !world.getBlockState(at).canBeReplaced(BlockPlaceContext.at(context,at,context.getClickedFace()))
                    || !world.isUnobstructed(state.setValue(TILE,tile),at,CollisionContext.empty())
                    || player!=null && (!player.mayBuild() || !world.mayInteract(player,at)
                        || !player.mayUseItemAt(at,context.getClickedFace(),context.getItemInHand())))return null;
        }
        return state;
    }
    @Override public void setPlacedBy(Level world,BlockPos bottom,BlockState state,LivingEntity user,ItemStack stack) {
        for(int tile=0;tile<9;tile++)world.setBlock(part(bottom,state.getValue(FACE),tile),state.setValue(TILE,tile),UPDATE_ALL);
    }
    @Override protected void onRemove(BlockState state,Level world,BlockPos at,BlockState next,boolean moving) {
        if(next.is(this))return;
        super.onRemove(state,world,at,next,moving);
        if(world.isClientSide)return;
        var bottom=origin(at,state);var face=state.getValue(FACE);
        for(int tile=0;tile<9;tile++) {
            var other=part(bottom,face,tile);
            if(world.hasChunkAt(other) && world.getBlockState(other).is(this)
                    && world.getBlockState(other).getValue(FACE)==face && world.getBlockState(other).getValue(TILE)==tile)
                world.removeBlock(other,false);
        }
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation) {return state.setValue(FACE,rotation.rotate(state.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror) {
        int tile=state.getValue(TILE);
        return mirror==Mirror.NONE?state:state.setValue(FACE,mirror.mirror(state.getValue(FACE))).setValue(TILE,tile+2-2*(tile%3));
    }
}
