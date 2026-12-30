package com.civinar.chinesefolklore;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Each section owns three display positions. Only the central section runs rituals. */
final class OfferingTable extends Block implements EntityBlock {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty PART=IntegerProperty.create("part",0,2);
    final boolean altar;
    static void register() {NeoForge.EVENT_BUS.addListener(OfferingTable::rotationClick);}
    private static void rotationClick(PlayerInteractEvent.RightClickBlock e) {
        var p=e.getEntity();var held=p.getItemInHand(e.getHand());var w=p.level();var pos=e.getPos();var s=w.getBlockState(pos);
        if(e.isCanceled() || e.getUseBlock().isFalse() || !p.isShiftKeyDown() || held.isEmpty()
                || held.getItem() instanceof Talisman || !(s.getBlock() instanceof OfferingTable table)
                || !table.permitted(w,pos,s,p) || !(w.getBlockEntity(pos) instanceof Offerings tray)
                || tray.items.get(slot(pos,s,e.getHitVec().getLocation())).isEmpty())return;
        if(e.getUseBlock().isDefault())e.setUseBlock(TriState.TRUE);
        if(e.getUseItem().isDefault())e.setUseItem(TriState.FALSE);
    }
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
    boolean complete(LevelReader w,BlockPos p,BlockState s) {
        if(!altar && s.getValue(PART)==0)return false;
        for(int i=altar?0:1;i<=2;i++) {
            var at=section(p,s,i);
            if(!w.hasChunkAt(at) || w.getBlockState(at)!=s.setValue(PART,i) || !(w.getBlockEntity(at) instanceof Offerings))return false;
        }return true;
    }
    boolean permitted(Level w,BlockPos p,BlockState s,Player player) {
        if(player.isSpectator() || !complete(w,p,s))return false;
        for(int i=altar?0:1;i<=2;i++)if(!w.mayInteract(player,section(p,s,i)))return false;
        return true;
    }
    static int slot(BlockPos p,BlockState s,Vec3 hit) {
        var r=s.getValue(FACE).getClockWise();var delta=hit.subtract(p.getCenter());
        return Math.clamp((int)((delta.x*r.getStepX()+delta.z*r.getStepZ()+.5)*3),0,2);
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) {
        var result=s.setValue(FACE,m.mirror(s.getValue(FACE)));
        int part=s.getValue(PART);
        return m==Mirror.NONE || !altar && part==0?result:result.setValue(PART,(altar?2:3)-part);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var state=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
        var world=ctx.getLevel();
        for (int i=altar?0:1;i<=2;i++) {
            var at=section(ctx.getClickedPos(),state,i);
            var part=state.setValue(PART,i);
            if (world.isOutsideBuildHeight(at) || !world.getWorldBorder().isWithinBounds(at) || !world.hasChunkAt(at)
                    || (i!=1 && !world.getBlockState(at).canBeReplaced(ctx))
                    || !world.isUnobstructed(part,at,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !world.mayInteract(ctx.getPlayer(),at)
                    || !altar && !part.canSurvive(world,at)) return null;
        }
        return state;
    }
    @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,LivingEntity user,ItemStack stack) {
        if (altar) world.setBlock(section(pos,state,0),state.setValue(PART,0),UPDATE_ALL);
        world.setBlock(section(pos,state,2),state.setValue(PART,2),UPDATE_ALL);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        return altar || w.hasChunkAt(p.below()) && w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState n,LevelAccessor w,BlockPos p,BlockPos q) {
        return !altar && side==Direction.DOWN && !s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder loot) {
        return PendingStorageRemoval.pending(loot.getLevel(),BlockPos.containing(loot.getParameter(LootContextParams.ORIGIN)),s)?List.of():super.getDrops(s,loot);
    }
    @Override protected void onRemove(BlockState state,Level world,BlockPos pos,BlockState next,boolean moving) {
        if (next.is(this)) return;
        if (!world.isClientSide && world.getBlockEntity(pos) instanceof Offerings tray) {
            Containers.dropContents(world,pos,tray.items);tray.items.clear();
        }
        super.onRemove(state,world,pos,next,moving);
        if (world.isClientSide) return;
        for (int i=altar?0:1;i<=2;i++) {
            if (i==state.getValue(PART)) continue;
            var at=section(pos,state,i);
            if(!world.hasChunkAt(at)) {PendingStorageRemoval.keep((ServerLevel)world,at,state.setValue(PART,i));continue;}
            if (world.getBlockState(at)==state.setValue(PART,i)) world.removeBlock(at,false);
        }
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held,BlockState state,Level world,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit) {
        if (!permitted(world,pos,state,p) || !altar && GardenDecor.coversTable(world, pos)) return ItemInteractionResult.FAIL;
        int slot=slot(pos,state,hit.getLocation());
        var current=(Offerings)world.getBlockEntity(pos);
        boolean rotate=p.isShiftKeyDown() && !held.isEmpty() && !(held.getItem() instanceof Talisman);
        if(rotate && current.items.get(slot).isEmpty() || !held.isEmpty() && !rotate && !current.items.get(slot).isEmpty())return ItemInteractionResult.FAIL;
        if (!world.isClientSide && world.getBlockEntity(pos) instanceof Offerings tray) {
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
            } else if (rotate) {
                tray.rotation[slot]=(byte)((tray.rotation[slot]+1)%8); tray.sync();
            } else if (tray.items.get(slot).isEmpty()) {
                tray.items.set(slot,held.copyWithCount(1));tray.donors[slot]=p.getUUID();held.consume(1,p);tray.sync();
            }
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }
}
