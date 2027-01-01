package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.FieldTools.label;
import com.mojang.serialization.Codec;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;

@EventBusSubscriber(modid=ID)
public final class Wayfinding {
    static final Supplier<DataComponentType<Boolean>> TRAIL=Fuzhou.COMPONENTS.registerComponentType("compass_trail",
            b->b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    static final DeferredItem<Compass> COMPASS=ITEMS.register("luopan",Compass::new);
    static final String LANDMARKS="landmarks";
    private record Visit(int kind,BlockPos position,BoundingBox bounds) {}
    private record SectionVisits(ResourceKey<Level> dimension,long section,List<Visit> sites) {}
    private static final Map<UUID,SectionVisits> visits=new HashMap<>();
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Reading.TYPE,Reading.CODEC,
                (reading,ctx)->ctx.enqueueWork(()->FieldToolsClient.receive(reading))));
    }
    // Only cached, loaded entities. No locate call or chunk ticket is involved.
    static Reading evil(ServerLevel w,Player p) {
        var target=w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(32),m->
                m!=p && m.isAlive() && !m.isSpectator() && m.getType().is(Prayer.SPIRITS) && p.distanceToSqr(m)<=1024
                && w.getChunkSource().getChunkNow(m.chunkPosition().x,m.chunkPosition().z)!=null).stream()
                .min(Comparator.comparingDouble((LivingEntity m)->p.distanceToSqr(m)).thenComparing(Entity::getUUID)).orElse(null);
        return target==null?new Reading(4,0):reading(1,p.blockPosition(),target.blockPosition());
    }
    private record Landmark(int kind,BlockPos position) {}
    static Reading trail(Player p) {
        var known=Handbook.knowledge(p);var options=new ArrayList<Landmark>();
        if(p.level() instanceof ServerLevel world && world.dimension()==Level.OVERWORLD && known.contains("graveClue",Tag.TAG_LONG)) {
            var site=GraveSites.get(world).sites.get(known.getString("graveClueKey"));
            if(site==null || !site.done)return reading(6,p.blockPosition(),BlockPos.of(known.getLong("graveClue")));
            known.remove("graveClue");known.remove("graveClueKey");
        }
        String dimension=p.level().dimension().location().toString();
        for(var tag:known.getList(LANDMARKS,Tag.TAG_COMPOUND)) {
            var n=(CompoundTag)tag;int kind=n.getInt("kind");
            if(dimension.equals(n.getString("dimension")) && (kind==2 || kind==3))options.add(new Landmark(kind,BlockPos.of(n.getLong("position"))));
        }
        if(p.level().dimension()==Level.OVERWORLD) {
            if(known.contains("templeClue",Tag.TAG_LONG))options.add(new Landmark(2,BlockPos.of(known.getLong("templeClue"))));
            if(known.contains("mortuaryClue",Tag.TAG_LONG))options.add(new Landmark(3,BlockPos.of(known.getLong("mortuaryClue"))));
        }
        var best=options.stream().min(Comparator.comparingDouble((Landmark x)->p.blockPosition().distSqr(x.position()))
                .thenComparingInt(Landmark::kind).thenComparingLong(x->x.position().asLong())).orElse(null);
        return best==null?new Reading(5,0):reading(best.kind(),p.blockPosition(),best.position());
    }
    static Reading reading(int kind,BlockPos from,BlockPos to) {
        return new Reading(kind,from.getX()==to.getX() && from.getZ()==to.getZ()?8:Shrine.bearing(from,to));
    }
    static void remember(Player p,int kind,BlockPos position) {
        if(kind!=2 && kind!=3)return;
        var knowledge=Handbook.knowledge(p);var list=knowledge.getList(LANDMARKS,Tag.TAG_COMPOUND);
        String dimension=p.level().dimension().location().toString();
        for(var tag:list) {var n=(CompoundTag)tag;if(n.getInt("kind")==kind && dimension.equals(n.getString("dimension")) && n.getLong("position")==position.asLong())return;}
        var n=new CompoundTag();n.putInt("kind",kind);n.putString("dimension",dimension);n.putLong("position",position.asLong());
        if(list.size()>=128)list.remove(0);list.add(n);knowledge.put(LANDMARKS,list);
    }
    /** Exploration bookkeeping on section changes; only starts that are already loaded may be read. */
    static void discover(ServerLevel w,Player p) {
        var chunk=w.getChunkSource().getChunkNow(p.chunkPosition().x,p.chunkPosition().z);if(chunk==null)return;
        var registry=w.registryAccess().registryOrThrow(Registries.STRUCTURE);var sites=new ArrayList<Visit>();
        for(var ref:chunk.getAllReferences().entrySet()) {
            var id=registry.getKey(ref.getKey());
            int kind=ChineseFolklore.id("taoist_temple").equals(id)?2:ChineseFolklore.id("mortuary").equals(id)?3:0;
            if(kind==0)continue;
            for(long packed:ref.getValue()) {
                var at=new ChunkPos(packed);var startChunk=w.getChunkSource().getChunkNow(at.x,at.z);if(startChunk==null)continue;
                var start=startChunk.getStartForStructure(ref.getKey());
                if(start!=null && start.isValid())sites.add(new Visit(kind,start.getBoundingBox().getCenter(),start.getBoundingBox()));
            }
        }
        if(sites.isEmpty())visits.remove(p.getUUID());
        else {visits.put(p.getUUID(),new SectionVisits(w.dimension(),SectionPos.of(p.blockPosition()).asLong(),sites));visit(p);}
    }
    // A doorway can lie inside one section. Recheck the cached boxes, without querying the world.
    static void visit(Player p) {
        var known=visits.get(p.getUUID());if(known==null)return;
        if(known.dimension()!=p.level().dimension() || known.section()!=SectionPos.of(p.blockPosition()).asLong()) {visits.remove(p.getUUID());return;}
        known.sites().removeIf(site->{if(!site.bounds().isInside(p.blockPosition()))return false;remember(p,site.kind(),site.position());return true;});
        if(known.sites().isEmpty())visits.remove(p.getUUID());
    }
    @SubscribeEvent public static void visiting(PlayerTickEvent.Post e) {if(e.getEntity() instanceof ServerPlayer p)visit(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {visits.remove(e.getEntity().getUUID());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e) {visits.clear();}
    @SubscribeEvent public static void moved(EntityEvent.EnteringSection e) {
        if(e.getEntity() instanceof ServerPlayer p && p.isAddedToLevel() && !p.isSpectator())discover(p.serverLevel(),p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if(e.getEntity() instanceof ServerPlayer p && !p.isSpectator())discover(p.serverLevel(),p);
    }
    static boolean probe(ServerLevel w,Player p,InteractionHand hand) {
        var s=p.getItemInHand(hand);
        if(!p.isAlive() || p.isSpectator() || !s.is(COMPASS.get()) || p.getCooldowns().isOnCooldown(COMPASS.get()))return false;
        boolean trails=s.getOrDefault(TRAIL.get(),false);
        if(trails)discover(w,p);
        var result=trails?trail(p):evil(w,p);
        if(p instanceof ServerPlayer player)PacketDistributor.sendToPlayer(player,result);
        if(!result.found())return false;
        s.hurtAndBreak(1,p,LivingEntity.getSlotForHand(hand));p.getCooldowns().addCooldown(COMPASS.get(),100);return true;
    }
    record Reading(int kind,int bearing) implements CustomPacketPayload {
        static final Type<Reading> TYPE=new Type<>(id("compass_reading"));
        static final StreamCodec<RegistryFriendlyByteBuf,Reading> CODEC=StreamCodec.of((b,v)->{b.writeByte(v.kind);b.writeByte(v.bearing);},b->new Reading(b.readUnsignedByte(),b.readUnsignedByte()));
        @Override public Type<Reading> type() {return TYPE;}
        boolean found() {return kind>=1 && kind<=3 || kind==6;}
        Component text() {
            if(!found())return label(kind==4?"no_evil":"no_trail");
            return label("reading",label(kind==1?"evil":kind==2?"temple":kind==6?"grave":"mortuary"),bearing==8?label("here"):Shrine.label("dir"+Math.floorMod(bearing,8)));
        }
    }
    static final class Compass extends Item {
        Compass() {super(new Properties().durability(320));}
        @Override public boolean isValidRepairItem(ItemStack s,ItemStack material) {return material.is(Items.COPPER_INGOT);}
        @Override public int getEnchantmentValue() {return 12;}
        @Override public <T extends LivingEntity> int damageItem(ItemStack s,int amount,T user,java.util.function.Consumer<Item> broken) {
            return amount>0 && user instanceof Player p && Garments.conserve(p)?0:amount;
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag) {
            lines.add(label("mode",label(s.getOrDefault(TRAIL.get(),false)?"trail_mode":"evil_mode")));
            lines.add(label("compass_hint"));
        }
        @Override public InteractionResultHolder<ItemStack> use(Level w,Player p,InteractionHand hand) {
            var s=p.getItemInHand(hand);if(!p.isAlive() || p.isSpectator())return InteractionResultHolder.fail(s);
            if(p.isShiftKeyDown()) {
                if(!w.isClientSide) {
                    boolean trails=!s.getOrDefault(TRAIL.get(),false);s.set(TRAIL.get(),trails);
                    p.displayClientMessage(label("mode",label(trails?"trail_mode":"evil_mode")),true);
                }
            } else if(w instanceof ServerLevel level && !probe(level,p,hand))return InteractionResultHolder.fail(s);
            return InteractionResultHolder.sidedSuccess(s,w.isClientSide);
        }
    }
}
