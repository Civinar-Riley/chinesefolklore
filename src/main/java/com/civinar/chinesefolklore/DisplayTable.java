package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Four independent tabletop positions. No ticker or display entities. */
final class DisplayTable extends Block implements EntityBlock {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final DeferredBlock<DisplayTable> PEACH=block("peach_square_table",()->new DisplayTable(Blocks.DARK_OAK_PLANKS));
    static final DeferredBlock<DisplayTable> DARK=block("dark_oak_square_table",()->new DisplayTable(Blocks.DARK_OAK_PLANKS));
    static final DeferredBlock<DisplayTable> STONE=block("stone_table",()->new DisplayTable(Blocks.STONE_BRICKS));
    static final Supplier<BlockEntityType<Contents>> CONTENTS=ENTITIES.register("square_table",()->
            BlockEntityType.Builder.of(Contents::new,PEACH.get(),DARK.get(),STONE.get()).build(null));
    static void register() {NeoForge.EVENT_BUS.addListener(DisplayTable::rotationClick);}
    private static void rotationClick(PlayerInteractEvent.RightClickBlock e) {
        var p=e.getEntity();var held=p.getItemInHand(e.getHand());var w=p.level();var pos=e.getPos();
        if(e.isCanceled() || e.getUseBlock().isFalse() || p.isSpectator() || !p.isShiftKeyDown()
                || held.isEmpty() || held.getItem() instanceof Talisman || !w.mayInteract(p,pos))return;
        var state=w.getBlockState(pos);
        if(state.getBlock() instanceof DisplayTable && w.getBlockEntity(pos) instanceof Contents table
                && !table.items.get(slot(pos,state,e.getHitVec().getLocation())).isEmpty()) {
            // Route sneak-use through the block on both sides; mutation still uses the normal permission/event path.
            if(e.getUseBlock().isDefault())e.setUseBlock(TriState.TRUE);
            if(e.getUseItem().isDefault())e.setUseItem(TriState.FALSE);
        }
    }
    DisplayTable(Block material) {
        super(Properties.ofFullCopy(material).noOcclusion().pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) {return new Contents(p,s);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var s=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());
        return s.canSurvive(ctx.getLevel(),ctx.getClickedPos())?s:null;
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        return w.hasChunkAt(p.below()) && w.getBlockState(p.below()).isFaceSturdy(w,p.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor w,BlockPos p,BlockPos q) {
        return !s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {return box(0,0,0,16,14,16);}
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {return s.setValue(FACE,m.mirror(s.getValue(FACE)));}
    static int slot(BlockPos p,BlockState s,Vec3 hit) {
        var delta=hit.subtract(p.getCenter());var front=s.getValue(FACE);var right=front.getClockWise();
        return (delta.x*right.getStepX()+delta.z*right.getStepZ()>=0?1:0)
                +(delta.x*front.getStepX()+delta.z*front.getStepZ()>=0?2:0);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held,BlockState s,Level w,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit) {
        if(p.isSpectator() || !w.mayInteract(p,pos) || !(w.getBlockEntity(pos) instanceof Contents table))return ItemInteractionResult.FAIL;
        if (GardenDecor.coversTable(w, pos)) return ItemInteractionResult.FAIL;
        int i=slot(pos,s,hit.getLocation());var old=table.items.get(i);
        if(!held.isEmpty() && !(p.isShiftKeyDown() && !(held.getItem() instanceof Talisman)) && !old.isEmpty())return ItemInteractionResult.FAIL;
        if(!w.isClientSide) {
            if(held.isEmpty()) {
                if(old.isEmpty())return ItemInteractionResult.SUCCESS;
                table.items.set(i,ItemStack.EMPTY);table.angles[i]=0;p.getInventory().placeItemBackInInventory(old);
            } else if(p.isShiftKeyDown()) {
                if(held.getItem() instanceof Talisman || old.isEmpty())return ItemInteractionResult.FAIL;
                table.angles[i]=(byte)((table.angles[i]+1)%8);
            } else {table.items.set(i,held.copyWithCount(1));table.angles[i]=0;held.consume(1,p);}
            table.sync();
        }
        return ItemInteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState n,boolean moving) {
        if(n.is(this))return;
        if(!w.isClientSide && w.getBlockEntity(p) instanceof Contents table) {Containers.dropContents(w,p,table.items);table.items.clear();}
        super.onRemove(s,w,p,n,moving);
    }
    static final class Contents extends BlockEntity {
        final NonNullList<ItemStack> items=NonNullList.withSize(4,ItemStack.EMPTY);
        final byte[] angles=new byte[4];
        Contents(BlockPos p,BlockState s) {super(CONTENTS.get(),p,s);}
        void sync() {setChanged();if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),UPDATE_CLIENTS);}
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r) {
            super.saveAdditional(tag,r);tag.putInt("Version",1);tag.putByteArray("Angles",angles);ContainerHelper.saveAllItems(tag,items,r);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r) {
            super.loadAdditional(tag,r);items.clear();ContainerHelper.loadAllItems(tag,items,r);
            var saved=tag.getByteArray("Angles");for(int i=0;i<4;i++)angles[i]=(byte)(i<saved.length?Math.floorMod(saved[i],8):0);
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {return ClientboundBlockEntityDataPacket.create(this);}
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) {return saveWithoutMetadata(r);}
    }
}
