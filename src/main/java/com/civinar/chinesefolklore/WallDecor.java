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
import net.minecraft.world.item.component.*;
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
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Wall-mounted baked decorations. Only editable plaques need a block entity, with no ticker. */
class WallDecor extends Block {
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty STYLE=IntegerProperty.create("style",0,2);
    static final String DATA="PlaqueWriting";
    static final int LIMIT=8;
    static final String[] PRESETS={"宁静致远","福满人间","桃符护宅"};
    static final DeferredBlock<Picture> SCROLL=block("calligraphy_scroll",Picture::new);
    static final DeferredBlock<WallDecor> TAIJI=block("taiji_bagua_chart",WallDecor::new);
    static final DeferredBlock<Plaque> PLAQUE=BLOCKS.register("wooden_plaque",Plaque::new);
    static final Supplier<BlockEntityType<Writing>> TYPE=ENTITIES.register("plaque_writing",()->
            BlockEntityType.Builder.of(Writing::new,PLAQUE.get()).build(null));
    static final Supplier<MenuType<Editor>> MENU=Fuzhou.MENUS.register("plaque_writing",()->IMenuTypeExtension.create(Editor::new));
    static {
        ITEMS.register("wooden_plaque",()->new BlockItem(PLAQUE.get(),new Item.Properties()) {
            @Override public void appendHoverText(ItemStack item,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
                var data=item.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA);
                String value=data.getString("Text");
                lines.add(Component.literal(valid(value)?value:PRESETS[0]).withStyle(!data.contains("Gold") || data.getBoolean("Gold")?
                        net.minecraft.ChatFormatting.GOLD:net.minecraft.ChatFormatting.GRAY));
                lines.add(label(data.getBoolean("Waxed")?"waxed":"editable"));
            }
        });
    }
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToServer(Edit.TYPE,Edit.CODEC,(data,ctx)->
                ctx.enqueueWork(()->{
                    if(ctx.player() instanceof ServerPlayer player && player.containerMenu instanceof Editor menu && menu.containerId==data.menuId()) {
                        if(!menu.save(player,data.text(),data.gold()))player.displayClientMessage(label("changed"),true);
                        player.closeContainer();
                    }
                })));
    }
    static Component label(String key,Object... args) {return Component.translatable("decor."+ID+"."+key,args);}
    static boolean valid(String text) {return SpringCouplet.valid(text,LIMIT);}
    WallDecor() {
        super(Properties.of().strength(.5f).sound(SoundType.WOOD).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY));
        registerDefaultState(defaultBlockState().setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {builder.add(FACE);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var face=ctx.getClickedFace();if(!face.getAxis().isHorizontal())return null;
        var state=defaultBlockState().setValue(FACE,face);
        return state.canSurvive(ctx.getLevel(),ctx.getClickedPos())?state:null;
    }
    @Override protected boolean canSurvive(BlockState state,LevelReader world,BlockPos pos) {
        var face=state.getValue(FACE);var wall=pos.relative(face.getOpposite());
        return world.hasChunkAt(wall) && world.getBlockState(wall).isFaceSturdy(world,wall,face);
    }
    @Override protected BlockState updateShape(BlockState state,Direction side,BlockState other,LevelAccessor world,BlockPos pos,BlockPos from) {
        return side==state.getValue(FACE).getOpposite() && !state.canSurvive(world,pos)?Blocks.AIR.defaultBlockState():state;
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation) {return state.setValue(FACE,rotation.rotate(state.getValue(FACE)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror) {return state.setValue(FACE,mirror.mirror(state.getValue(FACE)));}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
        double bottom=this instanceof Plaque?4:0,top=this instanceof Plaque?12:16;
        return switch(state.getValue(FACE)) {
            case SOUTH->box(1,bottom,0,15,top,1.5);case EAST->box(0,bottom,1,1.5,top,15);
            case WEST->box(14.5,bottom,1,16,top,15);default->box(1,bottom,14.5,15,top,16);
        };
    }
    static boolean permitted(Player player,Level world,BlockPos pos) {
        if(player.isSpectator() || !player.isAlive() || !player.mayBuild() || player.level()!=world
                || !world.hasChunkAt(pos) || !pos.closerToCenterThan(player.position(),8) || !world.mayInteract(player,pos))return false;
        var state=world.getBlockState(pos);
        return state.getBlock() instanceof WallDecor && state.canSurvive(world,pos);
    }
    static final class Picture extends WallDecor {
        Picture() {registerDefaultState(defaultBlockState().setValue(STYLE,0));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {super.createBlockStateDefinition(builder);builder.add(STYLE);}
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
            if(!permitted(player,world,pos))return InteractionResult.FAIL;
            if(!world.isClientSide) {world.setBlock(pos,state.cycle(STYLE),UPDATE_ALL);player.displayClientMessage(label("style_"+world.getBlockState(pos).getValue(STYLE)),true);}
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        @Override public ItemStack getCloneItemStack(LevelReader world,BlockPos pos,BlockState state) {
            var item=new ItemStack(this);item.set(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY.with(STYLE,state));return item;
        }
    }
    static final class Plaque extends WallDecor implements EntityBlock {
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) {return new Writing(pos,state);}
        @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,LivingEntity who,ItemStack stack) {
            if(world.getBlockEntity(pos) instanceof Writing writing) {
                writing.read(stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(DATA));writing.sync();
            }
        }
        @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
            return List.of(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Writing writing?writing.item():new ItemStack(this));
        }
        @Override public ItemStack getCloneItemStack(LevelReader world,BlockPos pos,BlockState state) {
            return world.getBlockEntity(pos) instanceof Writing writing?writing.item():new ItemStack(this);
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level world,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
            if(!stack.is(Items.HONEYCOMB))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if(!(world.getBlockEntity(pos) instanceof Writing writing) || !mayEdit(player,writing))return ItemInteractionResult.FAIL;
            if(!world.isClientSide && !writing.waxed) {writing.waxed=true;writing.revision++;writing.sync();stack.consume(1,player);}
            player.displayClientMessage(label("waxed"),true);return ItemInteractionResult.sidedSuccess(world.isClientSide);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
            if(!(world.getBlockEntity(pos) instanceof Writing writing) || !mayEdit(player,writing))return InteractionResult.FAIL;
            if(writing.waxed) {player.displayClientMessage(label("waxed"),true);return InteractionResult.sidedSuccess(world.isClientSide);}
            if(player instanceof ServerPlayer server)server.openMenu(new SimpleMenuProvider((id,inv,who)->new Editor(id,inv,writing),label("title")),
                    buf->{buf.writeBlockPos(pos);buf.writeUtf(writing.text,64);buf.writeBoolean(writing.gold);});
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
    }
    static boolean mayEdit(Player player,Writing writing) {
        return writing!=null && !writing.isRemoved() && writing.getLevel()!=null && permitted(player,writing.getLevel(),writing.getBlockPos())
                && writing.getLevel().getBlockState(writing.getBlockPos()).is(PLAQUE.get()) && writing.getLevel().getBlockEntity(writing.getBlockPos())==writing;
    }
    static final class Writing extends BlockEntity {
        String text=PRESETS[0];boolean gold=true,waxed;int revision;
        Writing(BlockPos pos,BlockState state) {super(TYPE.get(),pos,state);}
        void read(CompoundTag data) {
            String value=data.getString("Text");text=valid(value)?value:PRESETS[0];
            gold=!data.contains("Gold") || data.getBoolean("Gold");waxed=data.getBoolean("Waxed");
        }
        CompoundTag data() {
            var data=new CompoundTag();data.putInt("Version",1);data.putString("Text",text);data.putBoolean("Gold",gold);data.putBoolean("Waxed",waxed);return data;
        }
        ItemStack item() {var item=new ItemStack(PLAQUE.get());CustomData.update(DataComponents.CUSTOM_DATA,item,n->n.put(DATA,data()));return item;}
        void sync() {setChanged();if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),UPDATE_CLIENTS);}
        @Override protected void saveAdditional(CompoundTag data,HolderLookup.Provider registries) {super.saveAdditional(data,registries);data.put(DATA,data());}
        @Override protected void loadAdditional(CompoundTag data,HolderLookup.Provider registries) {super.loadAdditional(data,registries);read(data.getCompound(DATA));}
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {return saveWithoutMetadata(registries);}
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {return ClientboundBlockEntityDataPacket.create(this);}
    }
    static final class Editor extends AbstractContainerMenu {
        final Player viewer;final BlockPos pos;final String initialText;final boolean initialGold;
        final Writing original;final int revision;
        Editor(int id,Inventory inv,RegistryFriendlyByteBuf buf) {this(id,inv,buf.readBlockPos(),buf.readUtf(64),buf.readBoolean(),null);}
        Editor(int id,Inventory inv,Writing writing) {this(id,inv,writing.getBlockPos(),writing.text,writing.gold,writing);}
        private Editor(int id,Inventory inv,BlockPos pos,String text,boolean gold,Writing original) {
            super(MENU.get(),id);viewer=inv.player;this.pos=pos;initialText=text;initialGold=gold;this.original=original;revision=original==null?-1:original.revision;
        }
        @Override public boolean stillValid(Player player) {return player==viewer && (player.level().isClientSide || mayEdit(player,original) && !original.waxed);}
        @Override public ItemStack quickMoveStack(Player player,int slot) {return ItemStack.EMPTY;}
        boolean save(Player player,String text,boolean gold) {
            if(!stillValid(player) || original==null || original.revision!=revision || !original.text.equals(initialText) || original.gold!=initialGold || !valid(text))return false;
            original.text=text;original.gold=gold;original.revision++;original.sync();return true;
        }
    }
    record Edit(int menuId,String text,boolean gold) implements CustomPacketPayload {
        static final Type<Edit> TYPE=new Type<>(id("edit_plaque_writing"));
        static final StreamCodec<RegistryFriendlyByteBuf,Edit> CODEC=StreamCodec.of((buf,value)->{
            buf.writeVarInt(value.menuId);buf.writeUtf(value.text,64);buf.writeBoolean(value.gold);
        },buf->new Edit(buf.readVarInt(),buf.readUtf(64),buf.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    }
}
