package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

final class OfferingPlate extends Block implements EntityBlock {
    static final DeferredBlock<OfferingPlate> PLATE=block("offering_plate",OfferingPlate::new);
    static final Supplier<BlockEntityType<Contents>> CONTENTS=ENTITIES.register("offering_plate",()->
            BlockEntityType.Builder.of(Contents::new,PLATE.get()).build(null));
    private static final BooleanProperty RICE_PRESENT=BooleanProperty.create("rice");
    private static final VoxelShape FULL=Shapes.or(box(2,0,2,14,3,14),box(3.5,3,3.5,12.5,9,12.5));
    private static final VoxelShape SHAPE=box(2,0,2,14,3,14);
    static void register() {}
    private OfferingPlate() {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).strength(.6f).noOcclusion().pushReaction(PushReaction.DESTROY));
        registerDefaultState(defaultBlockState().setValue(RICE_PRESENT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(RICE_PRESENT);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Contents(pos,state); }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext c) { return state.getValue(RICE_PRESENT) ? FULL : SHAPE; }
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos) {
        return canSupportCenter(level,pos.below(),Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other) {
        return side==Direction.DOWN && !canSurvive(state,level,pos) ? Blocks.AIR.defaultBlockState() : state;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit) {
        if (p.isSpectator() || !level.mayInteract(p,pos) || !(level.getBlockEntity(pos) instanceof Contents plate)) return ItemInteractionResult.FAIL;
        if (!level.isClientSide) {
            if (stack.isEmpty()) {
                if (plate.portions==0) return ItemInteractionResult.FAIL;
                p.getInventory().placeItemBackInInventory(plate.take());
            } else if (plate.add(stack,p.getUUID())) stack.consume(1,p);
            else {
                p.displayClientMessage(Fuzhou.msg("plate_limit"),true);
                return ItemInteractionResult.FAIL;
            }
            if (plate.portions>0) p.displayClientMessage(Fuzhou.msg("plate_count",plate.food.getHoverName(),plate.portions),true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state,Level world,BlockPos pos,BlockState next,boolean moving) {
        if (next.is(this)) return;
        if (!world.isClientSide && world.getBlockEntity(pos) instanceof Contents plate) {
            for (int i=0;i<plate.portions;i++) popResource(world,pos,plate.food.copy());
            plate.portions=0;
        }
        super.onRemove(state,world,pos,next,moving);
    }
    // Keep one sample with all components. Non-stackable bowls must remain individual items on removal.
    static final class Contents extends BlockEntity {
        private ItemStack food=ItemStack.EMPTY;
        private int portions;
        private final java.util.List<java.util.UUID> donors=new java.util.ArrayList<>();
        Contents(BlockPos pos,BlockState state) { super(CONTENTS.get(),pos,state); }
        ItemStack food() { return food; }
        int portions() { return portions; }
        java.util.UUID donor() {return donors.isEmpty()?null:donors.getFirst();}
        boolean add(ItemStack stack) {return add(stack,null);}
        boolean add(ItemStack stack,java.util.UUID donor) {
            if (stack.isEmpty() || !stack.has(DataComponents.FOOD) || portions>=16
                    || portions>0 && !ItemStack.isSameItemSameComponents(stack,food)) return false;
            if (portions++==0) food=stack.copyWithCount(1);
            donors.add(donor);
            sync();
            return true;
        }
        ItemStack take() {
            if (portions==0) return ItemStack.EMPTY;
            var result=food.copy();
            if(!donors.isEmpty())donors.removeFirst();
            if (--portions==0) food=ItemStack.EMPTY;
            sync();
            return result;
        }
        private void sync() {
            setChanged();
            if (level==null) return;
            var state=getBlockState();
            var next=state.setValue(RICE_PRESENT,food.is(Economy.RICE_BOWL.get()));
            if (state!=next) level.setBlock(worldPosition,next,UPDATE_CLIENTS);
            else level.sendBlockUpdated(worldPosition,state,state,UPDATE_CLIENTS);
        }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) {
            super.saveAdditional(tag,registries);
            if (portions>0) {
                tag.put("Food",food.save(registries));
                tag.putInt("Portions",portions);
                for(int i=0;i<donors.size();i++)if(donors.get(i)!=null)tag.putUUID("Donor"+i,donors.get(i));
            }
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) {
            super.loadAdditional(tag,registries);
            food=ItemStack.parseOptional(registries,tag.getCompound("Food")).copyWithCount(1);
            portions=food.has(DataComponents.FOOD) ? Math.clamp(tag.getInt("Portions"),0,16) : 0;
            if (portions==0) food=ItemStack.EMPTY;
            donors.clear();for(int i=0;i<portions;i++)donors.add(tag.hasUUID("Donor"+i)?tag.getUUID("Donor"+i):null);
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    }
}
