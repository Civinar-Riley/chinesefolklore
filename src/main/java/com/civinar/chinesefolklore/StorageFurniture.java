package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Four static sections, one inventory at the lower left, and no idle tickers. */
final class StorageFurniture extends Block implements EntityBlock {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty PART=IntegerProperty.create("part",0,3);
    static final List<DeferredBlock<StorageFurniture>> ALL=new ArrayList<>();
    static {
        for(String wood:List.of("peach","dark_oak")) for(boolean medicine:new boolean[]{false,true})
            ALL.add(block(wood+(medicine?"_medicine_cabinet":"_cabinet"),()->new StorageFurniture(medicine)));
    }
    static final Supplier<BlockEntityType<Contents>> CONTENTS=ENTITIES.register("storage_furniture",()->
            BlockEntityType.Builder.of(Contents::new,ALL.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    static final Supplier<MenuType<MedicineMenu>> MEDICINE_MENU=Fuzhou.MENUS.register("medicine_cabinet",()->
            new MenuType<>(MedicineMenu::new,net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    final boolean medicine;
    static Component text(String key,Object... args) {return Component.translatable("storage."+ID+"."+key,args);}
    static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent e)->e.registerBlockEntity(Capabilities.ItemHandler.BLOCK,CONTENTS.get(),(c,side)->new InvWrapper(c)));
        EmptyStorageRecipe.register();
    }
    StorageFurniture(boolean medicine) {
        super(Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.medicine=medicine;registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH).setValue(PART,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(FACE,PART);}
    static BlockPos section(BlockPos p,BlockState s,int part) {
        int old=s.getValue(PART);return p.relative(s.getValue(FACE).getClockWise(),part%2-old%2).above(part/2-old/2);
    }
    static boolean complete(LevelReader w,BlockPos p,BlockState s) {
        for(int i=0;i<4;i++) {var at=section(p,s,i);if(!w.hasChunkAt(at) || w.getBlockState(at)!=s.setValue(PART,i))return false;}
        return true;
    }
    static boolean permitted(Level w,BlockPos p,BlockState s,Player player) {
        if(player.isSpectator() || !complete(w,p,s))return false;
        for(int i=0;i<4;i++)if(!w.mayInteract(player,section(p,s,i)))return false;
        return true;
    }
    static Contents contents(Level w,BlockPos p,BlockState s) {
        var root=section(p,s,0);return w.hasChunkAt(root) && w.getBlockEntity(root) instanceof Contents c?c:null;
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) {return s.getValue(PART)==0?new Contents(p,s):null;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var s=defaultBlockState().setValue(FACE,ctx.getHorizontalDirection().getOpposite());var w=ctx.getLevel();
        for(int i=0;i<4;i++) {
            var at=section(ctx.getClickedPos(),s,i);var part=s.setValue(PART,i);
            if(w.isOutsideBuildHeight(at) || !w.getWorldBorder().isWithinBounds(at) || !w.hasChunkAt(at)
                    || i!=0 && !w.getBlockState(at).canBeReplaced(ctx) || !w.isUnobstructed(part,at,CollisionContext.empty())
                    || ctx.getPlayer()!=null && !w.mayInteract(ctx.getPlayer(),at)
                    || i<2 && !part.canSurvive(w,at))return null;
        }
        return s;
    }
    @Override public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity user,ItemStack stack) {
        for(int i=1;i<4;i++)w.setBlock(section(p,s,i),s.setValue(PART,i),UPDATE_ALL);
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        var at=s.getValue(PART)<2?p.below():p.below(2);
        return w.hasChunkAt(at) && w.getBlockState(at).isFaceSturdy(w,at,Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState n,LevelAccessor w,BlockPos p,BlockPos q) {
        return side==Direction.DOWN && s.getValue(PART)<2 && !s.canSurvive(w,p)?Blocks.AIR.defaultBlockState():s;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) {return s.setValue(FACE,r.rotate(s.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState s,Mirror m) {
        var result=s.setValue(FACE,m.mirror(s.getValue(FACE)));
        return m==Mirror.NONE?result:result.setValue(PART,s.getValue(PART)^1);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player player,BlockHitResult hit) {
        if(!permitted(w,pos,s,player))return InteractionResult.FAIL;
        if(!w.isClientSide) {var c=contents(w,pos,s);if(c==null)return InteractionResult.FAIL;player.openMenu(c);}
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s) {return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level w,BlockPos p) {
        var c=contents(w,p,s);return c==null?0:AbstractContainerMenu.getRedstoneSignalFromContainer(c);
    }
    @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder loot) {
        return PendingStorageRemoval.pending(loot.getLevel(),BlockPos.containing(loot.getParameter(LootContextParams.ORIGIN)),s)?List.of():super.getDrops(s,loot);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving) {
        if(next.is(this))return;
        if(!w.isClientSide) {
            if(s.getValue(PART)==0 && w.getBlockEntity(p) instanceof Contents c) {
                Containers.dropContents(w,p,c);c.clearContent();w.updateNeighbourForOutputSignal(p,this);
            }
            // Remove companions without loot. The original broken section supplies the single furniture drop.
            for(int i=0;i<4;i++) {
                var at=section(p,s,i);if(at.equals(p))continue;
                if(!w.hasChunkAt(at)) {PendingStorageRemoval.keep((ServerLevel)w,at,s.setValue(PART,i));continue;}
                if(w.getBlockState(at)==s.setValue(PART,i))w.removeBlock(at,false);
            }
        }
        super.onRemove(s,w,p,next,moving);
    }
    static final class Contents extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items;
        final SimpleContainer filters;
        final boolean medicine;
        Contents(BlockPos p,BlockState s) {
            super(CONTENTS.get(),p,s);medicine=((StorageFurniture)s.getBlock()).medicine;
            items=NonNullList.withSize(medicine?36:54,ItemStack.EMPTY);filters=new SimpleContainer(medicine?36:0);filters.addListener(c->setChanged());
        }
        @Override public int getContainerSize() {return items.size();}
        @Override protected NonNullList<ItemStack> getItems() {return items;}
        @Override protected void setItems(NonNullList<ItemStack> list) {items=list;}
        @Override protected Component getDefaultName() {return getBlockState().getBlock().getName();}
        @Override protected AbstractContainerMenu createMenu(int id,Inventory inv) {return medicine?new MedicineMenu(id,inv,this,filters):ChestMenu.sixRows(id,inv,this);}
        @Override public boolean stillValid(Player player) {
            return level!=null && !isRemoved() && super.stillValid(player) && permitted(level,worldPosition,getBlockState(),player);
        }
        @Override public boolean canPlaceItem(int slot,ItemStack stack) {return !medicine || accepts(filters.getItem(slot),stack);}
        static boolean accepts(ItemStack filter,ItemStack stack) {return filter.isEmpty() || ItemStack.isSameItemSameComponents(filter,stack);}
        boolean filter(int slot,ItemStack sample) {
            if(!medicine || slot<0 || slot>=36 || !sample.isEmpty() && !getItem(slot).isEmpty() && !ItemStack.isSameItemSameComponents(sample,getItem(slot)))return false;
            filters.setItem(slot,sample.copyWithCount(1));return true;
        }
        @Override public void clearContent() {super.clearContent();setChanged();}
        @Override public void setChanged() {
            super.setChanged();if(level!=null && !level.isClientSide)for(int i=0;i<4;i++) {var at=section(worldPosition,getBlockState(),i);if(level.hasChunkAt(at))level.updateNeighbourForOutputSignal(at,getBlockState().getBlock());}
        }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider r) {
            super.saveAdditional(tag,r);tag.putInt("Version",1);ContainerHelper.saveAllItems(tag,items,r);
            if(medicine) {var list=NonNullList.withSize(36,ItemStack.EMPTY);for(int i=0;i<36;i++)list.set(i,filters.getItem(i));var data=new CompoundTag();ContainerHelper.saveAllItems(data,list,r);tag.put("Filters",data);}
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r) {
            super.loadAdditional(tag,r);items.clear();ContainerHelper.loadAllItems(tag,items,r);
            if(medicine) {var list=NonNullList.withSize(36,ItemStack.EMPTY);ContainerHelper.loadAllItems(tag.getCompound("Filters"),list,r);for(int i=0;i<36;i++)filters.setItem(i,list.get(i).copyWithCount(1));}
        }
    }
}
