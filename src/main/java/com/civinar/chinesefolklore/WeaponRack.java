package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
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

/** Racks have no ticker; only the foot of a tall rack owns inventory. */
class WeaponRack extends Block implements EntityBlock {
    enum Kind { HORIZONTAL(2), UPRIGHT(4), WALL(1); final int slots; Kind(int slots) {this.slots=slots;} }
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final TagKey<Item> WEAPONS=TagKey.create(Registries.ITEM,id("display_weapons"));
    static final List<DeferredBlock<WeaponRack>> ALL=new ArrayList<>();
    static {
        for(String wood:List.of("peach","dark_oak")) for(Kind kind:Kind.values())
            ALL.add(block(wood+"_"+kind.name().toLowerCase(Locale.ROOT)+"_weapon_rack",()->
                    kind==Kind.UPRIGHT?new Tall():new WeaponRack(kind)));
    }
    static final Supplier<BlockEntityType<Contents>> CONTENTS=ENTITIES.register("weapon_rack",()->
            BlockEntityType.Builder.of(Contents::new,ALL.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    final Kind kind;
    static void register() {}
    WeaponRack(Kind kind) {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).strength(1.5f).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.kind=kind;
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) {return new Contents(pos,state);}
    static BlockPos foot(BlockPos pos,BlockState state) {
        return state.getBlock() instanceof Tall && state.getValue(Tall.HALF)==DoubleBlockHalf.UPPER?pos.below():pos;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var face=kind==Kind.WALL?ctx.getClickedFace():ctx.getHorizontalDirection().getOpposite();
        if(!face.getAxis().isHorizontal()) return null;
        var state=defaultBlockState().setValue(FACE,face);
        return state.canSurvive(ctx.getLevel(),ctx.getClickedPos())?state:null;
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader world,BlockPos pos) {
        var side=kind==Kind.WALL?state.getValue(FACE).getOpposite():Direction.DOWN;
        var support=pos.relative(side);
        return world.hasChunkAt(support) && world.getBlockState(support).isFaceSturdy(world,support,side.getOpposite());
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor world,BlockPos pos,BlockPos other) {
        return !state.canSurvive(world,pos)?Blocks.AIR.defaultBlockState():state;
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
        var face=state.getValue(FACE);
        if(kind==Kind.WALL) return switch(face) {
            case NORTH->box(1,4,12,15,12,16);case SOUTH->box(1,4,0,15,12,4);
            case EAST->box(0,4,1,4,12,15);default->box(12,4,1,16,12,15);
        };
        return face.getAxis()==Direction.Axis.Z?box(0,0,3,16,14,13):box(3,0,0,13,14,16);
    }
    @Override protected BlockState rotate(BlockState state,Rotation r) {return state.setValue(FACE,r.rotate(state.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState state,Mirror m) {return state.setValue(FACE,m.mirror(state.getValue(FACE)));}
    int slot(BlockPos pos,BlockState state,Vec3 hit) {
        if(kind==Kind.WALL) return 0;
        if(kind==Kind.HORIZONTAL) return hit.y-pos.getY()<.52?0:1;
        var right=state.getValue(FACE).getClockWise();
        var delta=hit.subtract(pos.getCenter());
        return Math.clamp((int)((delta.x*right.getStepX()+delta.z*right.getStepZ()+.5)*4),0,3);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held,BlockState state,Level world,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit) {
        var root=foot(pos,state);
        if(p.isSpectator() || !world.mayInteract(p,pos) || !world.mayInteract(p,root)
                || !(world.getBlockEntity(root) instanceof Contents rack)) return ItemInteractionResult.FAIL;
        int slot=slot(pos,state,hit.getLocation());
        if(!held.isEmpty() && (!held.is(WEAPONS) || !rack.items.get(slot).isEmpty())) {
            if(!world.isClientSide) p.displayClientMessage(Fuzhou.msg(held.is(WEAPONS)?"rack_occupied":"rack_weapons_only"),true);
            return ItemInteractionResult.FAIL;
        }
        if(!world.isClientSide) {
            if(held.isEmpty()) {
                var taken=rack.items.set(slot,ItemStack.EMPTY);
                if(taken.isEmpty()) return ItemInteractionResult.SUCCESS;
                p.getInventory().placeItemBackInInventory(taken);
            } else {rack.items.set(slot,held.copyWithCount(1));held.consume(1,p);}
            rack.sync();
            world.playSound(null,root,net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM,net.minecraft.sounds.SoundSource.BLOCKS,.5f,1);
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }
    @Override protected void onRemove(BlockState state,Level world,BlockPos pos,BlockState next,boolean moving) {
        if(next.is(this)) return;
        if(!world.isClientSide && world.getBlockEntity(pos) instanceof Contents rack) {
            Containers.dropContents(world,pos,rack.items);rack.items.clear();
        }
        super.onRemove(state,world,pos,next,moving);
    }
    static final class Tall extends WeaponRack {
        static final EnumProperty<DoubleBlockHalf> HALF=BlockStateProperties.DOUBLE_BLOCK_HALF;
        Tall() {super(Kind.UPRIGHT);registerDefaultState(defaultBlockState().setValue(HALF,DoubleBlockHalf.LOWER));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {super.createBlockStateDefinition(b);b.add(HALF);}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) {
            return state.getValue(HALF)==DoubleBlockHalf.LOWER?super.newBlockEntity(pos,state):null;
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            var state=super.getStateForPlacement(ctx);var top=ctx.getClickedPos().above();var w=ctx.getLevel();
            return state!=null && top.getY()<w.getMaxBuildHeight() && w.getWorldBorder().isWithinBounds(top)
                    && w.hasChunkAt(top) && w.getBlockState(top).canBeReplaced(ctx)
                    && w.isUnobstructed(state.setValue(HALF,DoubleBlockHalf.UPPER),top,CollisionContext.empty())
                    && (ctx.getPlayer()==null || w.mayInteract(ctx.getPlayer(),top))?state:null;
        }
        @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,LivingEntity p,ItemStack stack) {
            world.setBlock(pos.above(),state.setValue(HALF,DoubleBlockHalf.UPPER),UPDATE_ALL);
        }
        @Override protected boolean canSurvive(BlockState state,LevelReader world,BlockPos pos) {
            if(state.getValue(HALF)==DoubleBlockHalf.LOWER) return super.canSurvive(state,world,pos);
            var lower=world.getBlockState(pos.below());
            return lower.is(this) && lower.getValue(HALF)==DoubleBlockHalf.LOWER && lower.getValue(FACE)==state.getValue(FACE);
        }
        @Override protected BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor world,BlockPos pos,BlockPos other) {
            // The companion is removed by onRemove so breaking either half yields one furniture item.
            return side==Direction.DOWN && state.getValue(HALF)==DoubleBlockHalf.LOWER
                    && !state.canSurvive(world,pos)?Blocks.AIR.defaultBlockState():state;
        }
        @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
            int top=state.getValue(HALF)==DoubleBlockHalf.LOWER?16:14;
            return state.getValue(FACE).getAxis()==Direction.Axis.Z?box(0,0,4,16,top,12):box(4,0,0,12,top,16);
        }
        @Override protected void onRemove(BlockState state,Level world,BlockPos pos,BlockState next,boolean moving) {
            if(next.is(this)) return;
            super.onRemove(state,world,pos,next,moving);
            if(world.isClientSide) return;
            var other=state.getValue(HALF)==DoubleBlockHalf.LOWER?pos.above():pos.below();
            var companion=world.getBlockState(other);
            if(companion.is(this) && companion.getValue(HALF)!=state.getValue(HALF) && companion.getValue(FACE)==state.getValue(FACE))
                world.removeBlock(other,false);
        }
    }
    static final class Contents extends BlockEntity {
        final NonNullList<ItemStack> items;
        Contents(BlockPos pos,BlockState state) {super(CONTENTS.get(),pos,state);items=NonNullList.withSize(((WeaponRack)state.getBlock()).kind.slots,ItemStack.EMPTY);}
        void sync() {setChanged();if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),UPDATE_CLIENTS);}
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r) {
            super.saveAdditional(tag,r);tag.putInt("Version",1);ContainerHelper.saveAllItems(tag,items,r);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r) {
            super.loadAdditional(tag,r);items.clear();ContainerHelper.loadAllItems(tag,items,r);
        }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {return ClientboundBlockEntityDataPacket.create(this);}
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) {return saveWithoutMetadata(r);}
    }
}
