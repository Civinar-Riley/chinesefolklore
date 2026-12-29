package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

/** Two-block paper strips. Only the first half stores writing; no ticker or moving entity. */
class SpringCouplet extends Block implements EntityBlock {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty SECOND=BooleanProperty.create("second");
    static final BooleanProperty REVERSED=BooleanProperty.create("reversed");
    static final String DATA="SpringWriting";
    static final String[][] PRESETS={{"春风送暖千家乐","瑞气盈门万事兴","阖家平安"},
            {"岁岁平安添百福","年年如意纳千祥","福满人间"},{"桃符护宅迎新岁","灯火盈庭报好春","迎春纳福"}};
    static final DeferredBlock<SpringCouplet> UPPER=paper("spring_couplet_upper",0);
    static final DeferredBlock<SpringCouplet> LOWER=paper("spring_couplet_lower",1);
    static final DeferredBlock<SpringCouplet> HEADER=paper("spring_couplet_header",2);
    static final Supplier<BlockEntityType<Writing>> TYPE=ENTITIES.register("spring_writing",()->
            BlockEntityType.Builder.of(Writing::new,UPPER.get(),LOWER.get(),HEADER.get()).build(null));
    static final Supplier<MenuType<Editor>> MENU=Fuzhou.MENUS.register("spring_writing",()->IMenuTypeExtension.create(Editor::new));
    static final DeferredItem<Item> SET=ITEMS.register("spring_couplet_set",()->new Item(new Item.Properties()) {
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            if(w.isClientSide)return InteractionResultHolder.success(p.getItemInHand(hand));
            boolean ok=unpack(p,hand);
            if(!ok)p.displayClientMessage(label("kit_full"),true);
            return ok?InteractionResultHolder.success(p.getItemInHand(hand)):InteractionResultHolder.fail(p.getItemInHand(hand));
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
            lines.add(label("kit_contents"));lines.add(label("kit_use"));
        }
    });
    final int kind;
    private static DeferredBlock<SpringCouplet> paper(String name,int kind) {
        var b=BLOCKS.register(name,()->kind==2?new Header():new SpringCouplet(kind));
        ITEMS.register(name,()->new BlockItem(b.get(),new Item.Properties()) {
            @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
                var n=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA);
                String text=n.contains("Text")?n.getString("Text"):PRESETS[0][kind];
                lines.add(Component.literal(text).withStyle(!n.contains("Gold") || n.getBoolean("Gold")?net.minecraft.ChatFormatting.GOLD:net.minecraft.ChatFormatting.GRAY));
                lines.add(label(n.getBoolean("Waxed")?"waxed":"editable"));
            }
        });
        return b;
    }
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToServer(Edit.TYPE,Edit.CODEC,(data,ctx)->
                ctx.enqueueWork(()->{
                    if(ctx.player() instanceof ServerPlayer p && p.containerMenu instanceof Editor menu && menu.containerId==data.menuId()) {
                        if(!menu.save(p,data.text(),data.gold()))p.displayClientMessage(label("changed"),true);
                        p.closeContainer();
                    }
                })));
    }
    static Component label(String key,Object... args) { return Component.translatable("spring."+ID+"."+key,args); }
    SpringCouplet(int kind) {
        super(Properties.of().strength(0).sound(SoundType.GRASS).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY));
        this.kind=kind;
        var initial=defaultBlockState().setValue(FACE,Direction.NORTH).setValue(SECOND,false);
        registerDefaultState(kind==2?initial.setValue(REVERSED,false):initial);
    }
    boolean horizontal() { return kind==2; }
    int limit() { return horizontal()?6:11; }
    static Direction step(BlockState s) {
        if(!((SpringCouplet)s.getBlock()).horizontal())return Direction.UP;
        var direction=s.getValue(FACE).getCounterClockWise();return s.getValue(REVERSED)?direction.getOpposite():direction;
    }
    private static final class Header extends SpringCouplet {
        Header() {super(2);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {super.createBlockStateDefinition(b);b.add(REVERSED);}
    }
    static BlockPos first(BlockState s,BlockPos p) { return s.getValue(SECOND)?p.relative(step(s).getOpposite()):p; }
    static boolean partner(BlockState a,BlockState b) {
        return a.getBlock()==b.getBlock() && a.getValue(FACE)==b.getValue(FACE) && a.getValue(SECOND)!=b.getValue(SECOND);
    }
    private static boolean supported(BlockState s,LevelReader w,BlockPos p) {
        var f=s.getValue(FACE);var at=p.relative(f.getOpposite());
        return w.getBlockState(at).isFaceSturdy(w,at,f);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACE,SECOND); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var f=ctx.getClickedFace();if(!f.getAxis().isHorizontal())return null;
        var s=defaultBlockState().setValue(FACE,f);var p=ctx.getClickedPos();var other=p.relative(step(s));var w=ctx.getLevel();
        return w.isInWorldBounds(other) && w.getWorldBorder().isWithinBounds(other) && w.getBlockState(other).canBeReplaced(ctx)
                && supported(s,w,p) && supported(s,w,other)?s:null;
    }
    @Override public void setPlacedBy(Level w,BlockPos p,BlockState s,LivingEntity who,ItemStack stack) {
        w.setBlock(p.relative(step(s)),s.setValue(SECOND,true),UPDATE_ALL);
        if(w.getBlockEntity(p) instanceof Writing text) {
            text.read(stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA));text.sync();
        }
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader w,BlockPos p) {
        // BlockItem asks before the second half exists, as with vanilla double plants.
        return supported(s,w,p) && (!s.getValue(SECOND) || partner(s,w.getBlockState(p.relative(step(s).getOpposite()))));
    }
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState next,LevelAccessor w,BlockPos p,BlockPos from) {
        if(side==s.getValue(FACE).getOpposite() && !supported(s,w,p))return Blocks.AIR.defaultBlockState();
        if(side==(s.getValue(SECOND)?step(s).getOpposite():step(s)) && !partner(s,next))return Blocks.AIR.defaultBlockState();
        return s;
    }
    @Override protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACE,r.rotate(s.getValue(FACE))); }
    @Override protected BlockState mirror(BlockState s,Mirror m) {
        var result=s.setValue(FACE,m.mirror(s.getValue(FACE)));
        // Keep the block entity on its original half when mirroring a saved structure.
        if(horizontal() && m.mirror(step(s))!=step(result))result=result.cycle(REVERSED);
        return result;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c) {
        double lo=horizontal()?0:4,hi=horizontal()?16:12,y0=horizontal()?5:0,y1=horizontal()?11:16;
        return switch(s.getValue(FACE)) {
            case SOUTH->box(lo,y0,0,hi,y1,.5);case EAST->box(0,y0,lo,.5,y1,hi);
            case WEST->box(15.5,y0,lo,16,y1,hi);default->box(lo,y0,15.5,hi,y1,16);
        };
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return s.getValue(SECOND)?null:new Writing(p,s); }
    static boolean mayEdit(Player p,Writing text) {
        if(text==null || text.isRemoved() || p.isSpectator() || !p.isAlive() || !p.mayBuild() || p.level()!=text.getLevel())return false;
        var w=p.level();var at=text.getBlockPos();
        if(!w.hasChunkAt(at) || !at.closerToCenterThan(p.position(),8) || !w.mayInteract(p,at))return false;
        var state=w.getBlockState(at);
        return state.getBlock() instanceof SpringCouplet && !state.getValue(SECOND) && w.getBlockEntity(at)==text
                && w.hasChunkAt(at.relative(step(state))) && w.hasChunkAt(at.relative(state.getValue(FACE).getOpposite()))
                && w.hasChunkAt(at.relative(step(state)).relative(state.getValue(FACE).getOpposite()))
                && w.mayInteract(p,at.relative(step(state))) && partner(state,w.getBlockState(at.relative(step(state))))
                && supported(state,w,at.relative(step(state))) && state.canSurvive(w,at);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level w,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit) {
        if(!stack.is(Items.HONEYCOMB))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!(w.getBlockEntity(first(s,p)) instanceof Writing text) || !mayEdit(player,text))return ItemInteractionResult.FAIL;
        if(!text.waxed && !w.isClientSide) { text.waxed=true;text.revision++;text.sync();stack.consume(1,player); }
        player.displayClientMessage(label("waxed"),true);
        return ItemInteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos p,Player player,BlockHitResult hit) {
        if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
        if(!(w.getBlockEntity(first(s,p)) instanceof Writing text) || !mayEdit(player,text))return InteractionResult.FAIL;
        if(text.waxed) { player.displayClientMessage(label("waxed"),true);return InteractionResult.sidedSuccess(w.isClientSide); }
        if(player instanceof ServerPlayer server)server.openMenu(new SimpleMenuProvider((id,inv,who)->new Editor(id,inv,text),label("title")),
                buf->{buf.writeBlockPos(text.getBlockPos());buf.writeUtf(text.text,64);buf.writeBoolean(text.gold);buf.writeVarInt(kind);});
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    @Override public BlockState playerWillDestroy(Level w,BlockPos p,BlockState s,Player player) {
        if(player.isCreative() && w.getBlockEntity(first(s,p)) instanceof Writing text)text.drop=false;
        return super.playerWillDestroy(w,p,s,player);
    }
    @Override protected void onRemove(BlockState s,Level w,BlockPos p,BlockState next,boolean moving) {
        if(next.is(this))return;
        if(!w.isClientSide) {
            if(s.getValue(SECOND)) {
                var root=first(s,p);
                if(w.getBlockState(root).is(this))w.removeBlock(root,false);
            } else {
                var text=w.getBlockEntity(p) instanceof Writing writing?writing:null;
                ItemStack item=text!=null && text.drop?text.item():ItemStack.EMPTY;
                if(text!=null)text.drop=false;
                var other=p.relative(step(s));if(partner(s,w.getBlockState(other)))w.removeBlock(other,false);
                if(!item.isEmpty())popResource(w,p,item);
            }
        }
        super.onRemove(s,w,p,next,moving);
    }
    static boolean valid(String text,int max) {
        return text!=null && !text.isBlank() && text.codePointCount(0,text.length())<=max && text.codePoints().noneMatch(c->
                Character.isISOControl(c) || Character.getType(c)==Character.FORMAT || c=='§' || c>=0xd800 && c<=0xdfff);
    }
    /** Simulate consumption and insertion before changing any real slot. Results go to the main 36 slots. */
    static boolean unpack(Player p,InteractionHand hand) {
        var kit=p.getItemInHand(hand);if(!kit.is(SET.get()) || p.isSpectator())return false;
        var inv=p.getInventory();var next=new ArrayList<ItemStack>();int source=-1;
        for(int i=0;i<36;i++) { next.add(inv.getItem(i).copy());if(inv.getItem(i)==kit)source=i; }
        if(source>=0 && !p.isCreative())next.get(source).shrink(1);
        for(var b:List.of(UPPER.get(),LOWER.get(),HEADER.get())) {
            var item=new ItemStack(b);boolean added=false;
            for(int i=0;i<36;i++) {
                var slot=next.get(i);
                if(!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot,item) && slot.getCount()<slot.getMaxStackSize()) {slot.grow(1);added=true;break;}
            }
            if(!added)for(int i=0;i<36;i++)if(next.get(i).isEmpty()) {next.set(i,item);added=true;break;}
            if(!added)return false;
        }
        if(source<0)kit.consume(1,p);
        for(int i=0;i<36;i++)inv.setItem(i,next.get(i));
        inv.setChanged();return true;
    }
    static final class Writing extends BlockEntity {
        String text;boolean gold=true,waxed,drop=true;int revision;
        Writing(BlockPos p,BlockState s) { super(TYPE.get(),p,s);text=PRESETS[0][((SpringCouplet)s.getBlock()).kind]; }
        void read(CompoundTag n) {
            int kind=((SpringCouplet)getBlockState().getBlock()).kind;String value=n.getString("Text");
            text=valid(value,kind==2?6:11)?value:PRESETS[0][kind];
            gold=!n.contains("Gold") || n.getBoolean("Gold");waxed=n.getBoolean("Waxed");
        }
        CompoundTag data() { var n=new CompoundTag();n.putString("Text",text);n.putBoolean("Gold",gold);n.putBoolean("Waxed",waxed);return n; }
        ItemStack item() {
            var item=new ItemStack(getBlockState().getBlock());
            CustomData.update(DataComponents.CUSTOM_DATA,item,n->n.put(DATA,data()));return item;
        }
        void sync() {
            setChanged();if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),UPDATE_CLIENTS);
        }
        @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider p) {super.saveAdditional(n,p);n.put(DATA,data());}
        @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider p) {super.loadAdditional(n,p);read(n.getCompound(DATA));}
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider p) {return saveWithoutMetadata(p);}
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {return ClientboundBlockEntityDataPacket.create(this);}
    }
    static final class Editor extends AbstractContainerMenu {
        final Player viewer;final BlockPos pos;final String initialText;final boolean initialGold;final int kind;
        final Writing original;final int revision;
        Editor(int id,Inventory inv,RegistryFriendlyByteBuf buf) {this(id,inv,buf.readBlockPos(),buf.readUtf(64),buf.readBoolean(),buf.readVarInt(),null);}
        Editor(int id,Inventory inv,Writing text) {this(id,inv,text.getBlockPos(),text.text,text.gold,((SpringCouplet)text.getBlockState().getBlock()).kind,text);}
        private Editor(int id,Inventory inv,BlockPos p,String text,boolean gold,int kind,Writing original) {
            super(MENU.get(),id);viewer=inv.player;pos=p;initialText=text;initialGold=gold;this.kind=Math.clamp(kind,0,2);
            this.original=original;revision=original==null?-1:original.revision;
        }
        @Override public boolean stillValid(Player p) {return p==viewer && (p.level().isClientSide || mayEdit(p,original) && !original.waxed);}
        @Override public ItemStack quickMoveStack(Player p,int i) {return ItemStack.EMPTY;}
        boolean save(Player p,String text,boolean gold) {
            if(!stillValid(p) || original==null || original.revision!=revision || !original.text.equals(initialText) || original.gold!=initialGold || !valid(text,kind==2?6:11))return false;
            original.text=text;original.gold=gold;original.revision++;original.sync();return true;
        }
    }
    record Edit(int menuId,String text,boolean gold) implements CustomPacketPayload {
        static final Type<Edit> TYPE=new Type<>(id("edit_spring_writing"));
        static final StreamCodec<RegistryFriendlyByteBuf,Edit> CODEC=StreamCodec.of((buf,p)->{
            buf.writeVarInt(p.menuId);buf.writeUtf(p.text,64);buf.writeBoolean(p.gold);
        },buf->new Edit(buf.readVarInt(),buf.readUtf(64),buf.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    }
}
