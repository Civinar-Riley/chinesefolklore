package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Each section owns three display positions. Only the central section runs rituals. */
final class OfferingTable extends Block implements EntityBlock {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty PART=IntegerProperty.create("part",0,2);
    final boolean altar;
    OfferingTable(boolean altar) {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.altar=altar;
        registerDefaultState(defaultBlockState().setValue(PART,1).setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(PART,FACE); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Offerings(pos,state); }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext c) {
        return box(0,0,0,16,14,16);
    }
    static BlockPos section(BlockPos pos,BlockState state,int part) {
        return pos.relative(state.getValue(FACE).getClockWise(),part-state.getValue(PART));
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var state=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
        var world=ctx.getLevel();
        for (int i=altar?0:1;i<=2;i++) {
            var at=section(ctx.getClickedPos(),state,i);
            if (!world.getWorldBorder().isWithinBounds(at) || !world.hasChunkAt(at)
                    || (i!=1 && !world.getBlockState(at).canBeReplaced())
                    || !world.isUnobstructed(state,at,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !world.mayInteract(ctx.getPlayer(),at)) return null;
        }
        return state;
    }
    @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,LivingEntity user,ItemStack stack) {
        if (altar) world.setBlock(section(pos,state,0),state.setValue(PART,0),UPDATE_ALL);
        world.setBlock(section(pos,state,2),state.setValue(PART,2),UPDATE_ALL);
    }
    @Override protected void onRemove(BlockState state,Level world,BlockPos pos,BlockState next,boolean moving) {
        if (next.is(this)) return;
        if (!world.isClientSide && world.getBlockEntity(pos) instanceof Offerings tray)
            Containers.dropContents(world,pos,tray.items);
        super.onRemove(state,world,pos,next,moving);
        if (world.isClientSide) return;
        for (int i=altar?0:1;i<=2;i++) {
            if (i==state.getValue(PART)) continue;
            var at=section(pos,state,i);
            if (world.getBlockState(at)==state.setValue(PART,i)) world.removeBlock(at,false);
        }
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held,BlockState state,Level world,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit) {
        if (p.isSpectator() || !world.mayInteract(p,pos)) return ItemInteractionResult.FAIL;
        if (!world.isClientSide && world.getBlockEntity(pos) instanceof Offerings tray) {
            var face=state.getValue(FACE).getClockWise();
            var delta=hit.getLocation().subtract(pos.getCenter());
            int slot=Math.clamp((int)((delta.x*face.getStepX()+delta.z*face.getStepZ()+.5)*3),0,2);
            if (p.isShiftKeyDown() && held.isEmpty() && altar && p instanceof ServerPlayer server) {
                var center=section(pos,state,1);
                var ghosts=GhostFestival.get(server.serverLevel());
                if(ghosts.active.containsKey(center) || ghosts.ticket(p,center,world.getGameTime())) {GhostMenu.open(server,center);return ItemInteractionResult.SUCCESS;}
                var festivals=SpringFestival.get(server.serverLevel());
                if(festivals.active.containsKey(center) || festivals.ticket(p,center,world.getGameTime())) {SpringMenu.open(server,center);return ItemInteractionResult.SUCCESS;}
                server.openMenu(new SimpleMenuProvider((id,inv,owner)->new RitualMenu(id,inv,center),getName()));
            } else if (held.isEmpty()) {
                var taken=tray.items.set(slot,ItemStack.EMPTY);
                tray.donors[slot]=null;
                if (!taken.isEmpty()) p.getInventory().placeItemBackInInventory(taken);
                tray.rotation[slot]=0;
                tray.sync();
            } else if (p.isShiftKeyDown() && !(held.getItem() instanceof Talisman)) {
                tray.rotation[slot]=(byte)((tray.rotation[slot]+1)%8); tray.sync();
            } else if (tray.items.get(slot).isEmpty()) {
                tray.items.set(slot,held.copyWithCount(1));tray.donors[slot]=p.getUUID();held.consume(1,p);tray.sync();
            }
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }
}
