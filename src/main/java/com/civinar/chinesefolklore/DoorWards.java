package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/** Door-mounted paper, indexed by chunk. No replacement doors, ticking block entities or display entities. */
@EventBusSubscriber(modid=ID)
public final class DoorWards {
    static final int NONE=0,QIN=1,YUCHI=2,FU=3,INVERTED_FU=4;
    static final DeferredItem<Item> QIN_ITEM=painting("door_god_qin");
    static final DeferredItem<Item> YUCHI_ITEM=painting("door_god_yuchi");
    static final DeferredItem<Item> SET=ITEMS.register("door_god_set",()->new Item(new Item.Properties()) {
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            if(w.isClientSide)return InteractionResultHolder.success(p.getItemInHand(hand));
            boolean ok=unpack(p,hand);if(!ok)p.displayClientMessage(label("kit_full"),true);
            return ok?InteractionResultHolder.success(p.getItemInHand(hand)):InteractionResultHolder.fail(p.getItemInHand(hand));
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag f) {lines.add(label("kit_contents"));}
    });
    static Consumer<Sync> clientUpdates=ignored->{};
    static ResourceLocation clientDimension;
    static final Map<Long,Map<BlockPos,Entry>> CLIENT=new HashMap<>();

    private static DeferredItem<Item> painting(String name) {return ITEMS.register(name,()->new Item(new Item.Properties()) {
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag f) {lines.add(label("attach"));lines.add(label("pair_hint"));}
    });}
    static Component label(String key) {return Component.translatable("doors."+ID+"."+key);}
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Sync.TYPE,Sync.CODEC,(packet,ctx)->
                ctx.enqueueWork(()->clientUpdates.accept(packet))));
    }
    static int art(ItemStack s) {return s.is(QIN_ITEM.get())?QIN:s.is(YUCHI_ITEM.get())?YUCHI:s.is(FuPaper.UPRIGHT.get().asItem())?FU:s.is(FuPaper.INVERTED.get().asItem())?INVERTED_FU:NONE;}
    static ItemStack paper(int art) {return switch(art) {
        case QIN->new ItemStack(QIN_ITEM.get());case YUCHI->new ItemStack(YUCHI_ITEM.get());
        case FU->new ItemStack(FuPaper.UPRIGHT.get());case INVERTED_FU->new ItemStack(FuPaper.INVERTED.get());default->ItemStack.EMPTY;
    };}
    public static BlockPos base(BlockPos p,BlockState s) {return s.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER?p.below():p; }
    static Direction normal(BlockState s) {return s.getValue(DoorBlock.OPEN)?
            (s.getValue(DoorBlock.HINGE)==net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT?s.getValue(DoorBlock.FACING).getCounterClockWise():s.getValue(DoorBlock.FACING).getClockWise()):s.getValue(DoorBlock.FACING);}

    record Entry(String door,int art,boolean artBack,boolean ward,boolean wardBack,boolean nailed,boolean nailBack) {
        boolean empty() {return art==NONE && !ward && !nailed;}
        boolean god() {return art==QIN || art==YUCHI;}
        Entry drawing(int value,boolean back) {return new Entry(door,value,back,ward,wardBack,nailed,nailBack);}
        Entry ward(boolean value,boolean back) {return new Entry(door,art,artBack,value,back,nailed,nailBack);}
        Entry nail(boolean back) {return new Entry(door,art,artBack,ward,wardBack,true,back);}
        CompoundTag save(BlockPos p) {
            var n=new CompoundTag();n.putLong("Pos",p.asLong());n.putString("Door",door);n.putInt("Art",art);n.putBoolean("ArtBack",artBack);
            n.putBoolean("Ward",ward);n.putBoolean("WardBack",wardBack);n.putBoolean("Nailed",nailed);n.putBoolean("NailBack",nailBack);return n;
        }
        static Entry load(CompoundTag n) {return new Entry(n.getString("Door"),Math.clamp(n.getInt("Art"),NONE,INVERTED_FU),n.getBoolean("ArtBack"),n.getBoolean("Ward"),n.getBoolean("WardBack"),n.getBoolean("Nailed"),n.getBoolean("NailBack"));}
    }
    static final class Store extends SavedData {
        final Map<Long,Map<BlockPos,Entry>> chunks=new HashMap<>();
        static final Factory<Store> FACTORY=new Factory<>(Store::new,Store::load);
        Entry get(BlockPos p) {return chunks.getOrDefault(ChunkPos.asLong(p),Map.of()).get(p);}
        void put(BlockPos p,Entry value) {
            long key=ChunkPos.asLong(p);
            if(value==null || value.empty()) {var entries=chunks.get(key);if(entries!=null) {entries.remove(p);if(entries.isEmpty())chunks.remove(key);}}
            else chunks.computeIfAbsent(key,k->new HashMap<>()).put(p.immutable(),value);
            setDirty();
        }
        CompoundTag chunk(long key) {var n=new CompoundTag();var list=new ListTag();chunks.getOrDefault(key,Map.of()).forEach((p,e)->list.add(e.save(p)));n.put("Doors",list);return n;}
        @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider lookup) {
            n.putInt("Version",1);var list=new ListTag();chunks.values().forEach(entries->entries.forEach((p,e)->list.add(e.save(p))));n.put("Doors",list);return n;
        }
        static Store load(CompoundTag n,HolderLookup.Provider lookup) {
            var result=new Store();for(var tag:n.getList("Doors",Tag.TAG_COMPOUND)) {var t=(CompoundTag)tag;var e=Entry.load(t);if(!e.empty() && ResourceLocation.tryParse(e.door)!=null)result.put(BlockPos.of(t.getLong("Pos")),e);}return result;
        }
    }
    static Store store(ServerLevel w) {return w.getDataStorage().computeIfAbsent(Store.FACTORY,ID+"_door_wards");}
    static Entry get(Level w,BlockPos p) {return w instanceof ServerLevel s?store(s).get(p):
            w.dimension().location().equals(clientDimension)?CLIENT.getOrDefault(ChunkPos.asLong(p),Map.of()).get(p):null;}
    static boolean valid(Level w,BlockPos p,Entry e) {
        if(e==null || !w.hasChunkAt(p))return false;var s=w.getBlockState(p);var top=w.getBlockState(p.above());
        return s.getBlock() instanceof DoorBlock && BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString().equals(e.door)
                && s.getValue(DoorBlock.HALF)==DoubleBlockHalf.LOWER && top.is(s.getBlock()) && top.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER;
    }
    static void changed(ServerLevel w,BlockPos p,Entry e) {store(w).put(p,e);sync(w,ChunkPos.asLong(p));}
    static void sync(ServerLevel w,long key) {PacketDistributor.sendToPlayersTrackingChunk(w,new ChunkPos(key),new Sync(w.dimension().location(),key,store(w).chunk(key)));}
    @SubscribeEvent public static void watch(ChunkWatchEvent.Sent e) {
        var data=store(e.getLevel());long key=e.getPos().toLong();if(data.chunks.containsKey(key))
            PacketDistributor.sendToPlayer(e.getPlayer(),new Sync(e.getLevel().dimension().location(),key,data.chunk(key)));
    }
    @SubscribeEvent public static void unwatch(ChunkWatchEvent.UnWatch e) {
        long key=e.getPos().toLong();if(store(e.getLevel()).chunks.containsKey(key))
            PacketDistributor.sendToPlayer(e.getPlayer(),new Sync(e.getLevel().dimension().location(),key,new CompoundTag()));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void click(PlayerInteractEvent.RightClickBlock event) {
        if(event.getUseBlock()==net.neoforged.neoforge.common.util.TriState.FALSE || event.getUseItem()==net.neoforged.neoforge.common.util.TriState.FALSE)return;
        var p=event.getEntity();if(!p.isShiftKeyDown() || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DoorBlock))return;
        var result=interact(event.getLevel(),event.getPos(),p,event.getHand(),event.getHitVec());
        if(result!=InteractionResult.PASS) {event.setCancellationResult(result);event.setCanceled(true);}
    }
    static InteractionResult interact(Level w,BlockPos clicked,Player p,InteractionHand hand,BlockHitResult hit) {
        var s=w.getBlockState(clicked);if(!(s.getBlock() instanceof DoorBlock) || !p.isShiftKeyDown())return InteractionResult.PASS;
        var stack=p.getItemInHand(hand);int drawing=art(stack);boolean ward=stack.is(HouseWard.PAPER.get()),nail=stack.is(Rites.NAIL.get());
        if(drawing==NONE && !ward && !nail && !stack.isEmpty())return InteractionResult.PASS;
        var at=base(clicked,s);var current=get(w,at);
        if(stack.isEmpty() && (current==null || current.art==NONE && !current.ward))return InteractionResult.PASS;
        if(p.isSpectator() || !p.mayBuild() || !w.mayInteract(p,at) || !w.mayInteract(p,at.above())
                || !p.mayUseItemAt(at,hit.getDirection(),stack) || !p.mayUseItemAt(at.above(),hit.getDirection(),stack))return InteractionResult.FAIL;
        if(hit.getDirection().getAxis()!=normal(s).getAxis())return InteractionResult.FAIL;
        if(nail && !s.is(net.minecraft.tags.BlockTags.WOODEN_DOORS))return InteractionResult.FAIL;
        if(current==null)current=new Entry(BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString(),NONE,false,false,false,false,false);
        if(!valid(w,at,current))return InteractionResult.FAIL;
        if(drawing!=NONE && current.art!=NONE || ward && current.ward || nail && current.nailed) {if(!w.isClientSide)p.displayClientMessage(label("occupied"),true);return InteractionResult.FAIL;}
        if(w instanceof ServerLevel server) {
            boolean back=hit.getDirection()!=normal(s);Entry next;
            if(stack.isEmpty()) {
                boolean takeArt=current.art!=NONE && (s.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER || !current.ward);
                var returned=takeArt?paper(current.art):new ItemStack(HouseWard.PAPER.get());
                next=takeArt?current.drawing(NONE,false):current.ward(false,false);
                // Remove from persistent state before returning the only recoverable copy.
                changed(server,at,next);if(!p.isCreative())p.getInventory().placeItemBackInInventory(returned);
            } else {
                next=drawing!=NONE?current.drawing(drawing,back):ward?current.ward(true,back):current.nail(back);
                changed(server,at,next);stack.consume(1,p);
            }
            w.playSound(null,clicked,nail?SoundEvents.WOOD_PLACE:SoundEvents.PAINTING_PLACE,SoundSource.BLOCKS,.7f,1);
        }
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    /** Called only when a door actually changes block type; toggles never remove attachments. */
    public static void removed(Level w,BlockPos p,BlockState before,boolean drops) {
        if(!(w instanceof ServerLevel server))return;var at=base(p,before);var e=store(server).get(at);if(e==null)return;
        changed(server,at,null);if(!drops)return;
        if(e.art!=NONE)Block.popResource(w,at,paper(e.art));if(e.ward)Block.popResource(w,at,new ItemStack(HouseWard.PAPER.get()));
    }
    static boolean paired(Level w,BlockPos at,Entry e) {
        if(!valid(w,at,e) || !e.god())return false;var s=w.getBlockState(at);
        for(var direction:List.of(s.getValue(DoorBlock.FACING).getClockWise(),s.getValue(DoorBlock.FACING).getCounterClockWise())) {
            var other=at.relative(direction);if(!w.hasChunkAt(other))continue;var q=get(w,other);if(!valid(w,other,q) || !q.god() || q.art==e.art || q.artBack!=e.artBack)continue;
            var t=w.getBlockState(other);if(t.getValue(DoorBlock.FACING)==s.getValue(DoorBlock.FACING) && t.getValue(DoorBlock.HINGE)!=s.getValue(DoorBlock.HINGE))return true;
        }return false;
    }
    public static boolean blocks(BlockGetter view,BlockPos pos,BlockState state,LivingEntity target) {
        if(!(view instanceof ServerLevel w) || target instanceof CorpseKing || Sealing.protectedTarget(target))return false;
        var at=base(pos,state);var e=get(w,at);if(!valid(w,at,e) || !e.god())return false;
        return Sealing.zombie(target) || target instanceof PaperDoll || target instanceof WanderingGhost && paired(w,at,e);
    }
    static BlockPos wardSource(ServerLevel w,net.minecraft.world.entity.PathfinderMob mob) {
        if(mob instanceof CorpseKing || !mob.getType().is(IncenseAura.WARD_TARGETS) || Sealing.protectedTarget(mob))return null;
        int x=mob.getBlockX(),z=mob.getBlockZ();var data=store(w);
        for(int cx=(x-6)>>4;cx<=(x+6)>>4;cx++)for(int cz=(z-6)>>4;cz<=(z+6)>>4;cz++)
            for(var item:data.chunks.getOrDefault(ChunkPos.asLong(cx,cz),Map.of()).entrySet())
                if(item.getValue().ward && valid(w,item.getKey(),item.getValue()) && mob.distanceToSqr(item.getKey().getCenter())<=36)return item.getKey();
        return null;
    }
    static boolean hasWard(ServerLevel w,BlockPos p,LivingEntity target) {var e=get(w,p);return valid(w,p,e) && e.ward && !Sealing.protectedTarget(target) && !(target instanceof CorpseKing);}
    @SubscribeEvent public static void destroy(LivingDestroyBlockEvent event) {
        var mob=event.getEntity();if(!(mob.level() instanceof ServerLevel w) || !Sealing.zombie(mob) || mob instanceof CorpseKing || !(event.getState().getBlock() instanceof DoorBlock))return;
        var at=base(event.getPos(),event.getState());var e=get(w,at);if(valid(w,at,e) && e.nailed)event.setCanceled(true);
    }
    static boolean unpack(Player p,InteractionHand hand) {
        var kit=p.getItemInHand(hand);if(!kit.is(SET.get()) || p.isSpectator())return false;
        var inv=p.getInventory();var next=new ArrayList<ItemStack>();int source=-1;
        for(int i=0;i<36;i++) {next.add(inv.getItem(i).copy());if(inv.getItem(i)==kit)source=i;}
        if(source>=0 && !p.isCreative())next.get(source).shrink(1);
        for(var god:List.of(QIN_ITEM.get(),YUCHI_ITEM.get())) {
            var item=new ItemStack(god);boolean added=false;
            for(var slot:next)if(!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot,item) && slot.getCount()<slot.getMaxStackSize()) {slot.grow(1);added=true;break;}
            if(!added)for(int i=0;i<36;i++)if(next.get(i).isEmpty()) {next.set(i,item);added=true;break;}
            if(!added)return false;
        }
        if(source<0)kit.consume(1,p);for(int i=0;i<36;i++)inv.setItem(i,next.get(i));inv.setChanged();return true;
    }
    record Sync(ResourceLocation dimension,long chunk,CompoundTag data) implements CustomPacketPayload {
        static final Type<Sync> TYPE=new Type<>(id("door_wards"));
        static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=new StreamCodec<>() {
            public Sync decode(RegistryFriendlyByteBuf b) {return new Sync(b.readResourceLocation(),b.readLong(),Objects.requireNonNull(b.readNbt()));}
            public void encode(RegistryFriendlyByteBuf b,Sync p) {b.writeResourceLocation(p.dimension);b.writeLong(p.chunk);b.writeNbt(p.data);}
        };
        @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    }
}
