package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Finite, saved sessions. Unloaded souls reserve their slots and are never respawned. */
@EventBusSubscriber(modid=ID)
public final class GhostFestival extends SavedData {
    static final DeferredBlock<RiverLantern> LOTUS=BLOCKS.register("lotus_river_lantern",RiverLantern::new);
    static final DeferredBlock<Gravestone> TABLET=block("zhongyuan_tablet",Gravestone::new);
    static final Factory<GhostFestival> FACTORY=new Factory<>(GhostFestival::new,GhostFestival::load);
    final Map<BlockPos,Session> active=new HashMap<>();
    final Map<UUID,Ticket> invitations=new HashMap<>();
    final Map<UUID,Map<UUID,Boolean>> pending=new HashMap<>();
    record Ticket(BlockPos site,long until) {}
    static void register() {ITEMS.register("lotus_river_lantern",()->new PlaceOnWaterBlockItem(LOTUS.get(),new Item.Properties()));GhostMenu.register();}
    static GhostFestival get(ServerLevel w) {return w.getDataStorage().computeIfAbsent(FACTORY,ID+"_ghost_festivals");}
    static Component text(String key,Object... args) {return Component.translatable("zhongyuan."+ID+"."+key,args);}
    static final class Session {
        final UUID id,host;final BlockPos site;
        final Set<UUID> members=new HashSet<>(),contributors=new HashSet<>(),resolved=new HashSet<>(),outside=new HashSet<>();
        final Map<UUID,BlockPos> souls=new HashMap<>();
        final Map<UUID,Long> missing=new HashMap<>();
        final ServerBossEvent bar=new ServerBossEvent(text("progress",0,0,8,600),BossEvent.BossBarColor.BLUE,BossEvent.BossBarOverlay.PROGRESS);
        long due,nextSpawn,awaySince=-1;int rested,killed;boolean started;
        Session(UUID id,BlockPos site,UUID host,long due) {this.id=id;this.site=site.immutable();this.host=host;this.due=due;members.add(host);}
        boolean accepts(Player p) {return p.isAlive() && !p.isSpectator() && members.contains(p.getUUID()) && p.distanceToSqr(site.getCenter())<=48*48;}
        int live() {return souls.size()-resolved.size();}
        int remaining() {return 8-rested-killed;}
    }
    record Layout(boolean table,boolean permission,boolean night,int white,int candles,int plates,int papers,int rice,
                  int lanterns,Set<BlockPos> pond,List<SpringFestival.Slot> slots,List<OfferingPlate.Contents> dishes) {
        boolean ready() {return table && permission && night && white>=2 && candles>=2 && plates>=1 && papers>=8 && rice>=2 && lanterns>=3 && !pond.isEmpty();}
    }
    static boolean water(ServerLevel w,BlockPos p) {
        if(!w.hasChunkAt(p) || !w.hasChunkAt(p.above()))return false;
        var s=w.getBlockState(p);var above=w.getBlockState(p.above());
        return s.getBlock() instanceof LiquidBlock && s.getFluidState().is(FluidTags.WATER) && s.getFluidState().isSource()
                && (above.isAir() || above.getBlock() instanceof RiverLantern);
    }
    static Layout inspect(ServerLevel w,BlockPos site,Player who) {
        boolean table=SpringFestival.table(w,site),permission=who.level()==w && who.isAlive() && !who.isSpectator() && who.mayBuild();
        int white=0,candles=0,papers=0,rice=0;var slots=new ArrayList<SpringFestival.Slot>();var dishes=new ArrayList<OfferingPlate.Contents>();
        var surfaces=new HashSet<BlockPos>();
        if(table) {
            var state=w.getBlockState(site);
            for(int i=0;i<3;i++) {
                var at=OfferingTable.section(site,state,i);permission&=w.mayInteract(who,at) && who.mayUseItemAt(at,Direction.UP,ItemStack.EMPTY);
                var tray=(Offerings)w.getBlockEntity(at);
                for(int j=0;j<3;j++) {var slot=new SpringFestival.Slot(tray,j);slots.add(slot);if(slot.item().is(Gravestone.MONEY.get()))papers+=slot.item().getCount();}
            }
            for(var at:BlockPos.betweenClosed(site.offset(-12,-4,-12),site.offset(12,4,12))) {
                if(!w.hasChunkAt(at))continue;var s=w.getBlockState(at);
                if(at.distSqr(site)<=144 && water(w,at))surfaces.add(at.immutable());
                if(at.distSqr(site)<=144 && s.is(HouseholdLights.WHITE.get()) && PeachLantern.isLit(s))white++;
                if(Math.abs(at.getX()-site.getX())<=3 && Math.abs(at.getZ()-site.getZ())<=3 && Math.abs(at.getY()-site.getY())<=2) {
                    if(s.is(Rites.CANDLE.get()) && s.getValue(CandleBlock.LIT))candles+=s.getValue(CandleBlock.CANDLES);
                    if(w.getBlockEntity(at) instanceof OfferingPlate.Contents dish && w.mayInteract(who,at)) {
                        dishes.add(dish);if(dish.food().is(Economy.RICE_BOWL.get()))rice+=dish.portions();
                    }
                }
            }
        }
        Set<BlockPos> pond=Set.of();int lanterns=0;var unvisited=new HashSet<>(surfaces);
        while(!unvisited.isEmpty()) {
            var first=unvisited.iterator().next();var component=new HashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();queue.add(first);unvisited.remove(first);
            while(!queue.isEmpty()) {var at=queue.remove();component.add(at);for(var d:Direction.Plane.HORIZONTAL) {var next=at.relative(d);if(unvisited.remove(next))queue.add(next);}}
            boolean square=false;int count=0;
            for(var at:component) {
                if(w.getBlockState(at.above()).getBlock() instanceof RiverLantern)count++;
                if(!square) {boolean full=true;for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)full&=component.contains(at.offset(x,0,z));square=full;}
            }
            if(square && (pond.isEmpty() || count>lanterns)) {pond=component;lanterns=count;}
        }
        long clock=Math.floorMod(w.getDayTime(),24000);
        return new Layout(table,permission,w.dimensionType().hasSkyLight() && clock>=13000 && clock<23000,white,candles,dishes.size(),papers,rice,lanterns,pond,slots,dishes);
    }
    static boolean opening(ServerLevel w,BlockPos lamp,Player who) {
        if(!GHOST_ENABLED.get() || !(who instanceof ServerPlayer p))return false;var book=get(w);BlockPos chosen=null;double best=Double.MAX_VALUE;
        for(var at:BlockPos.betweenClosed(lamp.offset(-12,-4,-12),lamp.offset(12,4,12))) {
            if(!w.hasChunkAt(at) || !(w.getBlockEntity(at) instanceof Offerings) || !SpringFestival.table(w,at)
                    || !SpringFestival.eligible(w,p,at,16) || book.active.containsKey(at) || SpringFestival.get(w).active.containsKey(at))continue;
            double distance=lamp.distSqr(at);if(distance>=best)continue;var l=inspect(w,at,p);
            if(l.ready() && l.pond.contains(lamp.below())) {chosen=at.immutable();best=distance;}
        }
        if(chosen==null)return false;book.invitations.put(p.getUUID(),new Ticket(chosen,w.getGameTime()+1200));GhostMenu.open(p,chosen);return true;
    }
    boolean ticket(Player p,BlockPos site,long now) {var t=invitations.get(p.getUUID());return t!=null && t.site.equals(site) && t.until>=now;}
    boolean begin(ServerLevel w,BlockPos site,Player p) {
        if(!GHOST_ENABLED.get() || w.getDifficulty()==Difficulty.PEACEFUL || active.containsKey(site) || SpringFestival.get(w).active.containsKey(site)
                || !ticket(p,site,w.getGameTime()) || !SpringFestival.eligible(w,p,site,16) || !inspect(w,site,p).ready() || ((Offerings)w.getBlockEntity(site)).active!=null)return false;
        var f=new Session(UUID.randomUUID(),site,p.getUUID(),w.getGameTime()+300);active.put(f.site,f);invitations.remove(p.getUUID());setDirty();
        for(var other:w.players())if(SpringFestival.eligible(w,other,site,32))other.displayClientMessage(text("invite"),false);return true;
    }
    boolean join(ServerLevel w,Session f,Player p) {
        if(f.started || w.getGameTime()>=f.due || active.get(f.site)!=f || !SpringFestival.eligible(w,p,f.site,32))return false;
        boolean added=f.members.add(p.getUUID());if(added)setDirty();return added;
    }
    WanderingGhost admit(ServerLevel w,Session f) {
        var ghost=WanderingGhost.TYPE.get().create(w);if(ghost==null)return null;
        for(int r:new int[]{5,7,3})for(int i=0;i<8;i++)for(int dy=1;dy>=-3;dy--) {
            double angle=i*Math.PI/4;var at=f.site.offset((int)Math.round(Math.sin(angle)*r),dy,(int)Math.round(Math.cos(angle)*r));
            if(!w.hasChunkAt(at) || !w.getWorldBorder().isWithinBounds(at) || !w.getBlockState(at.below()).isFaceSturdy(w,at.below(),Direction.UP))continue;
            ghost.setPos(at.getBottomCenter());if(!w.noCollision(ghost) || w.containsAnyLiquid(ghost.getBoundingBox()))continue;
            ghost.bindFestival(f.id,f.site);if(w.addFreshEntity(ghost) && ghost.isAlive() && !ghost.isRemoved())return ghost;return null;
        }
        return null;
    }
    boolean launch(ServerLevel w,Session f,Player host) {
        if(f.started || active.get(f.site)!=f || host==null || !host.getUUID().equals(f.host) || !SpringFestival.eligible(w,host,f.site,32)
                || !inspect(w,f.site,host).ready() || ((Offerings)w.getBlockEntity(f.site)).active!=null || w.getDifficulty()==Difficulty.PEACEFUL)return false;
        f.members.removeIf(id->{var p=id.equals(host.getUUID())?host:w.getPlayerByUUID(id);return p==null || !SpringFestival.eligible(w,p,f.site,32);});
        var first=admit(w,f);if(first==null)return false;var l=inspect(w,f.site,host);
        if(!l.ready() || !first.isAlive() || first.isRemoved()) {first.discard();return false;}
        int papers=8,rice=2;
        for(var slot:l.slots)while(papers>0 && slot.item().is(Gravestone.MONEY.get())) {donor(f,slot.tray().donors[slot.index()]);slot.take();if(slot.item().isEmpty())slot.tray().donors[slot.index()]=null;papers--;}
        for(var dish:l.dishes)while(rice>0 && dish.food().is(Economy.RICE_BOWL.get())) {donor(f,dish.donor());dish.take();Block.popResource(w,f.site,new ItemStack(Items.BOWL));rice--;}
        f.started=true;f.due=w.getGameTime()+12000;f.nextSpawn=w.getGameTime();f.souls.put(first.getUUID(),first.blockPosition());setDirty();spawnBatch(w,f);return true;
    }
    static void donor(Session f,UUID donor) {if(donor!=null && f.members.contains(donor))f.contributors.add(donor);}
    static void offering(ServerLevel w,BlockPos site,UUID donor) {var book=get(w);var f=book.active.get(site);if(f!=null && f.started) {donor(f,donor);book.setDirty();}}
    void spawnBatch(ServerLevel w,Session f) {
        if(!f.started || f.souls.size()>=8 || w.getGameTime()<f.nextSpawn)return;f.nextSpawn=w.getGameTime()+100;
        while(f.live()<4 && f.souls.size()<8) {var g=admit(w,f);if(g==null)break;f.souls.put(g.getUUID(),g.blockPosition());}setDirty();
    }
    Session session(WanderingGhost ghost) {var f=active.get(ghost.festivalSite);return f!=null && f.started && f.id.equals(ghost.festival)
            && f.souls.containsKey(ghost.getUUID()) && !f.resolved.contains(ghost.getUUID())?f:null;}
    static boolean allowed(WanderingGhost ghost,Player p) {if(!(ghost.level() instanceof ServerLevel w) || p.level()!=w)return false;var f=get(w).session(ghost);return f!=null && f.accepts(p);}
    static boolean canRepose(WanderingGhost ghost,Player p,BlockPos altar) {return !ghost.festivalBound() || allowed(ghost,p) && ghost.festivalSite.equals(altar);}
    static void revealed(WanderingGhost ghost,Player p) {if(ghost.level() instanceof ServerLevel w) {var f=get(w).session(ghost);if(f!=null && allowed(ghost,p) && f.contributors.add(p.getUUID()))get(w).setDirty();}}
    static boolean reposed(WanderingGhost ghost,Player p,BlockPos altar) {
        if(!(ghost.level() instanceof ServerLevel w) || !canRepose(ghost,p,altar))return false;var book=get(w);var f=book.session(ghost);
        if(f==null || !f.resolved.add(ghost.getUUID()))return false;f.rested++;f.contributors.add(p.getUUID());book.setDirty();Commission.festivalRepose(p,ghost);
        if(f.rested>=5) {book.finish(w,f,"success",true);book.deliver(p);}return true;
    }
    void killed(ServerLevel w,WanderingGhost ghost) {
        var f=session(ghost);if(f==null || !f.resolved.add(ghost.getUUID()))return;f.killed++;setDirty();if(f.killed>=4)finish(w,f,"impossible",false);
    }
    void finish(ServerLevel w,Session f,String reason,boolean won) {
        if(!active.remove(f.site,f))return;f.bar.removeAllPlayers();setDirty();
        if(won) {
            for(var id:f.contributors)pending.computeIfAbsent(id,k->new HashMap<>()).put(f.id,f.killed==0);
            for(var stack:List.of(new ItemStack(Fuzhou.COIN.get(),20+w.random.nextInt(13)),new ItemStack(Pattern.THUNDER.scroll.get()),new ItemStack(LOTUS.get(),2),new ItemStack(TABLET.get())))Block.popResource(w,f.site,stack);
        }
        for(var id:f.souls.keySet())if(w.getEntity(id) instanceof WanderingGhost g)g.fadeFestival(w.getGameTime()+40+w.random.nextInt(41));
        for(var id:f.members) {var p=w.getServer().getPlayerList().getPlayer(id);if(p!=null) {p.displayClientMessage(text(reason),false);deliver(p);}}
    }
    void deliver(Player p) {
        var events=pending.remove(p.getUUID());if(events==null)return;var knowledge=Handbook.knowledge(p);var claimed=knowledge.getCompound("ZhongyuanRewards");
        events.forEach((event,home)->{if(claimed.getBoolean(event.toString()))return;claimed.putBoolean(event.toString(),true);p.giveExperiencePoints(80);
            if(home) {knowledge.putBoolean("ghostsHome",true);if(p instanceof ServerPlayer server) {var a=server.getServer().getAdvancements().get(id("ghosts_home"));if(a!=null)server.getAdvancements().award(a,"complete");}}});
        knowledge.put("ZhongyuanRewards",claimed);setDirty();
    }
    void tick(ServerLevel w) {
        long now=w.getGameTime();invitations.values().removeIf(t->t.until<now);
        for(var f:List.copyOf(active.values())) {
            if(!f.started) {if(now>=f.due) {var host=w.getServer().getPlayerList().getPlayer(f.host);if(!launch(w,f,host))finish(w,f,"cancelled",false);}
                else if(now%20==0)for(var id:f.members) {var p=w.getPlayerByUUID(id);if(p!=null)p.displayClientMessage(text("preparing",f.members.size(),(f.due-now+19)/20),true);}continue;}
            if(now%20!=0)continue;
            if(f.rested>=5) {finish(w,f,"success",true);continue;}
            if(now>=f.due || w.getDifficulty()==Difficulty.PEACEFUL || w.hasChunkAt(f.site) && !SpringFestival.table(w,f.site)) {finish(w,f,"failed",false);continue;}
            boolean near=false;
            for(var id:f.members) {var p=w.getPlayerByUUID(id);if(p!=null && f.accepts(p)) {near=true;f.outside.remove(id);}else if(p!=null && f.outside.add(id))p.displayClientMessage(text("outside"),true);}
            if(near)f.awaySince=-1;else if(f.awaySince<0)f.awaySince=now;
            if(f.awaySince>=0 && now-f.awaySince>=1200) {finish(w,f,"away",false);continue;}
            for(var id:List.copyOf(f.souls.keySet())) {
                if(f.resolved.contains(id))continue;var last=f.souls.get(id);
                if(w.getEntity(id) instanceof WanderingGhost ghost && ghost.isAlive()) {
                    if(ghost.getTarget() instanceof Player p && f.accepts(p) && ghost.distanceToSqr(p)<=144 && ghost.blockPosition().distSqr(f.site)<last.distSqr(f.site))f.contributors.add(p.getUUID());
                    f.souls.put(id,ghost.blockPosition());f.missing.remove(id);
                } else if(w.hasChunkAt(last)) {long since=f.missing.computeIfAbsent(id,k->now);if(now-since>=100 && f.resolved.add(id))f.killed++;}
            }
            if(f.killed>=4) {finish(w,f,"impossible",false);continue;}spawnBatch(w,f);
            f.bar.setProgress(f.rested/5f);f.bar.setName(text("progress",f.rested,f.live(),f.remaining(),Math.max(0,(f.due-now+19)/20)));
            for(var p:w.players())if(f.members.contains(p.getUUID()))f.bar.addPlayer(p);else f.bar.removePlayer(p);
            for(var p:List.copyOf(f.bar.getPlayers()))if(p.serverLevel()!=w || w.getServer().getPlayerList().getPlayer(p.getUUID())!=p)f.bar.removePlayer(p);setDirty();
        }
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post e) {if(e.getLevel() instanceof ServerLevel w)get(w).tick(w);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e) {if(e.getEntity() instanceof WanderingGhost g && g.festivalBound() && g.level() instanceof ServerLevel w)get(w).killed(w,g);}
    @SubscribeEvent public static void drops(LivingDropsEvent e) {if(e.getEntity() instanceof WanderingGhost g && g.festivalBound())e.setCanceled(true);}
    @SubscribeEvent public static void experience(LivingExperienceDropEvent e) {if(e.getEntity() instanceof WanderingGhost g && g.festivalBound())e.setDroppedExperience(0);}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {if(e.getEntity().level() instanceof ServerLevel w)for(var world:w.getServer().getAllLevels())get(world).deliver(e.getEntity());}
    static boolean openNearby(ServerPlayer p) {
        var book=get(p.serverLevel());var t=book.invitations.get(p.getUUID());BlockPos site=t!=null && t.until>=p.serverLevel().getGameTime()?t.site:null;
        if(site==null)site=book.active.keySet().stream().filter(at->at.closerToCenterThan(p.position(),32)).min(Comparator.comparingDouble(at->at.distToCenterSqr(p.position()))).orElse(null);
        if(site==null)return false;GhostMenu.open(p,site);return true;
    }
    static ListTag ids(Collection<UUID> ids) {var list=new ListTag();for(var id:ids) {var t=new CompoundTag();t.putUUID("Id",id);list.add(t);}return list;}
    static Set<UUID> ids(CompoundTag n,String key) {var ids=new HashSet<UUID>();for(var tag:n.getList(key,Tag.TAG_COMPOUND)) {var t=(CompoundTag)tag;if(t.hasUUID("Id"))ids.add(t.getUUID("Id"));}return ids;}
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider lookup) {
        n.putInt("Version",1);var list=new ListTag();
        for(var f:active.values()) {
            var t=new CompoundTag();t.putUUID("Id",f.id);t.putUUID("Host",f.host);t.putLong("Site",f.site.asLong());t.putLong("Due",f.due);t.putLong("Spawn",f.nextSpawn);t.putLong("Away",f.awaySince);t.putBoolean("Started",f.started);t.putInt("Rested",f.rested);t.putInt("Killed",f.killed);
            t.put("Members",ids(f.members));t.put("Contributors",ids(f.contributors));t.put("Resolved",ids(f.resolved));var souls=new ListTag();f.souls.forEach((id,pos)->{var s=new CompoundTag();s.putUUID("Id",id);s.putLong("Pos",pos.asLong());souls.add(s);});t.put("Souls",souls);list.add(t);
        }
        n.put("Sessions",list);var rewards=new ListTag();pending.forEach((player,events)->events.forEach((event,home)->{var t=new CompoundTag();t.putUUID("Player",player);t.putUUID("Event",event);t.putBoolean("Home",home);rewards.add(t);}));n.put("Rewards",rewards);return n;
    }
    static GhostFestival load(CompoundTag n,HolderLookup.Provider lookup) {
        var book=new GhostFestival();
        for(var tag:n.getList("Sessions",Tag.TAG_COMPOUND)) {
            var t=(CompoundTag)tag;if(!t.hasUUID("Id") || !t.hasUUID("Host"))continue;var f=new Session(t.getUUID("Id"),BlockPos.of(t.getLong("Site")),t.getUUID("Host"),t.getLong("Due"));
            f.members.clear();f.members.addAll(ids(t,"Members"));if(f.members.isEmpty())continue;f.contributors.addAll(ids(t,"Contributors"));f.contributors.retainAll(f.members);f.started=t.getBoolean("Started");f.nextSpawn=t.getLong("Spawn");f.awaySince=t.getLong("Away");
            for(var entry:t.getList("Souls",Tag.TAG_COMPOUND)) {var s=(CompoundTag)entry;if(s.hasUUID("Id"))f.souls.put(s.getUUID("Id"),BlockPos.of(s.getLong("Pos")));}
            f.resolved.addAll(ids(t,"Resolved"));f.resolved.retainAll(f.souls.keySet());f.rested=Math.clamp(t.getInt("Rested"),0,f.resolved.size());f.killed=f.resolved.size()-f.rested;book.active.put(f.site,f);
        }
        for(var tag:n.getList("Rewards",Tag.TAG_COMPOUND)) {var t=(CompoundTag)tag;if(t.hasUUID("Player") && t.hasUUID("Event"))book.pending.computeIfAbsent(t.getUUID("Player"),k->new HashMap<>()).put(t.getUUID("Event"),t.getBoolean("Home"));}return book;
    }
}
