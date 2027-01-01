package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The structure start, rather than any movable block, owns the encounter and its reward. */
@EventBusSubscriber(modid=ID)
public final class GraveSites extends SavedData {
    static final String BOUND="FolkloreGrave";
    static final Factory<GraveSites> FACTORY=new Factory<>(GraveSites::new,GraveSites::load);
    final Map<String,Site> sites=new LinkedHashMap<>();
    private final Map<Long,List<Site>> chunks=new HashMap<>();
    private final Set<String> active=new HashSet<>();
    private final Map<UUID,Set<String>> pending=new HashMap<>();
    static GraveSites get(ServerLevel w) {return w.getDataStorage().computeIfAbsent(FACTORY,ID+"_grave_sites");}
    static Component text(String key,Object... args) {return Component.translatable("grave."+ID+"."+key,args);}
    static boolean night(ServerLevel w) {long time=Math.floorMod(w.getDayTime(),24000);return w.dimensionType().hasSkyLight() && time>=13000 && time<23000;}
    static String key(String structure,ChunkPos start) {return structure+"/"+start.x+"/"+start.z;}
    // StructureStart includes a twelve-block terrain blending halo, which is not part of the site.
    static BoundingBox physicalBounds(StructureStart start) {return new PiecesContainer(start.getPieces()).calculateBoundingBox();}
    static final class Site {
        final String key;final BoundingBox bounds;final BlockPos anchor,altar;final boolean large,chamber;
        final int event,variant;final Set<UUID> contributors=new HashSet<>();
        int clues,route;boolean done,resealed;long due,away=-1,missing=-1;UUID owner,target;BlockPos last,coffin,paper;
        Site(String key,BoundingBox bounds,BlockPos anchor,BlockPos altar,boolean large,boolean chamber,int event,int variant) {
            this.key=key;this.bounds=bounds;this.anchor=anchor.immutable();this.altar=altar.immutable();
            this.large=large;this.chamber=chamber;this.event=event;this.variant=variant;last=anchor;
        }
        int phase() {return done?6:route==1?4:route==2?5:clues&3;}
        boolean contains(BlockPos p,int margin) {return bounds.inflatedBy(margin,margin+6,margin).isInside(p);}
    }
    void add(Site s) {
        if(sites.putIfAbsent(s.key,s)!=null)return;
        for(int x=(s.bounds.minX()-8)>>4;x<=(s.bounds.maxX()+8)>>4;x++)
            for(int z=(s.bounds.minZ()-8)>>4;z<=(s.bounds.maxZ()+8)>>4;z++)chunks.computeIfAbsent(ChunkPos.asLong(x,z),k->new ArrayList<>()).add(s);
        if(!s.done && s.route!=0)active.add(s.key);
        setDirty();
    }
    Site at(BlockPos p) {return chunks.getOrDefault(new ChunkPos(p).toLong(),List.of()).stream().filter(s->s.contains(p,0)).findFirst().orElse(null);}
    Site find(ServerLevel w,BlockPos p) {
        var old=at(p);if(old!=null)return old;
        var chunk=w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);if(chunk==null)return null;
        var registry=w.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for(var entry:chunk.getAllReferences().entrySet()) {
            var id=registry.getKey(entry.getKey());if(id==null || !id.getNamespace().equals(ID) || !Set.of("lonely_grave","small_cemetery").contains(id.getPath()))continue;
            for(long ref:entry.getValue()) {
                var startChunk=w.getChunkSource().getChunkNow(ChunkPos.getX(ref),ChunkPos.getZ(ref));if(startChunk==null)continue;
                var start=startChunk.getStartForStructure(entry.getKey());if(start==null || !start.isValid())continue;
                var bounds=physicalBounds(start);if(!bounds.inflatedBy(0,2,0).isInside(p))continue;
                String key=key(id.getPath(),start.getChunkPos());if(sites.containsKey(key))return sites.get(key);
                BlockPos anchor=null,altar=null,coffin=null,paper=null;boolean chamber=id.getPath().equals("small_cemetery") && start.getPieces().size()>1;
                // A single bounded inspection when the natural start is first investigated. No terrain is loaded.
                for(var pos:BlockPos.betweenClosed(bounds.minX(),bounds.minY(),bounds.minZ(),bounds.maxX(),bounds.maxY()+2,bounds.maxZ())) {
                    if(!w.hasChunkAt(pos))continue;var state=w.getBlockState(pos);
                    if(state.is(Gravestone.STONE.get()) && (anchor==null || pos.getY()>anchor.getY()))anchor=pos.immutable();
                    if(state.is(Gravestone.STAND.get()) && (altar==null || pos.getY()<altar.getY()))altar=pos.immutable();
                    if(state.is(CoffinBlock.WOOD.get()) && !state.getValue(CoffinBlock.HEAD) && (coffin==null || pos.getY()<coffin.getY()))coffin=pos.immutable();
                    if(state.is(PaperFigure.FIGURE.get()) && state.getValue(PaperFigure.HALF)==net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER)paper=pos.immutable();
                }
                if(anchor==null)anchor=p.immutable();if(altar==null)altar=anchor;
                int roll=Objects.hash(w.getSeed(),key);
                int event=Math.floorMod(roll,3);if(event==2 && coffin==null)event=Math.floorMod(roll,2);
                var site=new Site(key,bounds,anchor,altar,id.getPath().equals("small_cemetery"),chamber,event,Math.floorMod(roll/3,3));
                site.coffin=coffin;site.paper=paper;
                add(site);return site;
            }
        }
        return null;
    }
    static boolean relevant(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(Gravestone.STONE.get()) || s.is(Gravestone.STAND.get()) || s.is(Gravestone.SOIL.get())
                || s.is(CoffinBlock.WOOD.get()) || s.is(PaperFigure.FIGURE.get()) || s.is(GraveRelics.CRYPT_MARKER.get());
    }
    static boolean permitted(ServerLevel w,Player p,BlockPos at,Site s) {
        return p.isAlive() && !p.isSpectator() && p.mayBuild() && p.level()==w && w.hasChunkAt(at)
                && at.closerToCenterThan(p.position(),8) && s.contains(at,0) && w.mayInteract(p,at)
                && p.mayUseItemAt(at,Direction.UP,ItemStack.EMPTY);
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void use(PlayerInteractEvent.RightClickBlock e) {
        var w=e.getLevel();var p=e.getEntity();if(e.isCanceled() || e.getUseBlock().isFalse() || p.isSpectator() || !relevant(w.getBlockState(e.getPos())))return;
        if(w instanceof ServerLevel server) {
            var s=get(server).find(server,e.getPos());if(s==null)return;
            if(!permitted(server,p,e.getPos(),s))return;
            if(e.getItemStack().is(GraveRelics.SLIPS.get()))GraveRelics.hint(server,p,s);
            else if(p instanceof ServerPlayer sp)GraveMenu.open(sp,s,e.getPos());
        } else if(!e.getItemStack().isEmpty() && e.getItemStack().getItem() instanceof BlockItem && p.isShiftKeyDown())return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
    }
    @SubscribeEvent public static void dig(BlockEvent.BreakEvent e) {
        if(!(e.getLevel() instanceof ServerLevel w) || !relevant(e.getState()) || e.isCanceled())return;
        var s=get(w).find(w,e.getPos());if(s==null || s.done)return;
        e.setCanceled(true);
        if(permitted(w,e.getPlayer(),e.getPos(),s) && e.getPlayer() instanceof ServerPlayer p) {GraveMenu.open(p,s,e.getPos());p.displayClientMessage(text("break_warning"),false);}
    }
    void investigate(Player p,Site s,int clue) {
        if(s.done)return;
        s.clues|=clue;s.contributors.add(p.getUUID());setDirty();
        award(p,"grave_investigator");
        p.displayClientMessage(text((clue==1?"epitaph_":"scene_")+s.event+"_"+s.variant),false);
    }
    static void award(Player p,String name) {
        if(p instanceof ServerPlayer sp) {var advancement=sp.server.getAdvancements().get(id(name));if(advancement!=null)sp.getAdvancements().award(advancement,"complete");}
    }
    static Item offering(Site s) {return switch(s.variant) {case 0->Economy.RICE_BOWL.get();case 1->Items.APPLE;default->Gravestone.MONEY.get();};}
    static Map<Item,Integer> price(Site s) {
        var result=new LinkedHashMap<Item,Integer>();result.put(INCENSE.get().asItem(),1);
        if(s.event==2) {result.put(Fuzhou.SEAL.get(),1);result.put(Rites.NAIL.get(),1);}
        else {result.put(Gravestone.MONEY.get(),2);result.merge(offering(s),1,Integer::sum);}
        return result;
    }
    static boolean canPay(Player p,Site s) {return price(s).entrySet().stream().allMatch(e->p.getInventory().countItem(e.getKey())>=e.getValue());}
    boolean start(ServerLevel w,Player p,Site s,boolean breach) {
        if(s.done || s.route!=0 || !night(w) || !s.contains(p.blockPosition(),6) || !s.altar.closerToCenterThan(p.position(),8) || !p.isAlive() || p.isSpectator())return false;
        if(!breach && ((s.clues&3)!=3 || !canPay(p,s))) {p.displayClientMessage(text("need_clues"),true);return false;}
        if(breach && w.getDifficulty()==Difficulty.PEACEFUL) {p.displayClientMessage(text("peaceful"),true);return false;}
        Mob mob=null;
        if(breach || s.event==0) {
            mob=!breach || s.event==0?WanderingGhost.TYPE.get().create(w):s.event==1?PaperDoll.TYPE.get().create(w):Fuzhou.QING.get().create(w);
            if(mob==null)return false;
            var at=KingRitual.findSpace(w,s.altar,Direction.SOUTH,mob,7);if(at==null) {p.displayClientMessage(text("blocked"),true);return false;}
            mob.moveTo(at.x,at.y,at.z,0,0);mob.setPersistenceRequired();mob.getPersistentData().putString(BOUND,s.key);
            mob.getPersistentData().putBoolean("GraveCalm",!breach);mob.setNoAi(!breach);mob.setInvulnerable(!breach);
            mob.setCustomName(text("encounter_"+s.event));
            if(mob instanceof WanderingGhost ghost)ghost.reveal(24000);
            if(mob instanceof PaperDoll doll)doll.unmask();
        }
        s.owner=p.getUUID();s.route=breach?2:1;s.due=w.getGameTime()+200;s.away=-1;s.missing=-1;
        s.target=mob==null?null:mob.getUUID();s.last=mob==null?s.altar:mob.blockPosition();s.contributors.add(p.getUUID());active.add(s.key);setDirty();
        if(mob!=null && !w.addFreshEntity(mob)) {reset(w,s);return false;}
        if(mob!=null && breach && !p.isCreative())mob.setTarget(p);
        if(breach)coffinOutcome(w,s,true);
        w.playSound(null,s.altar,breach?SoundEvents.CHAIN_BREAK:SoundEvents.BOOK_PAGE_TURN,SoundSource.BLOCKS,.8f,.65f);
        return true;
    }
    void reset(ServerLevel w,Site s) {
        if(s.target!=null && w.getEntity(s.target)!=null)w.getEntity(s.target).discard();
        s.route=0;s.owner=null;s.target=null;s.away=-1;s.missing=-1;active.remove(s.key);setDirty();
    }
    void finish(ServerLevel w,Site s) {
        if(s.done || s.route==0)return;
        s.done=true;active.remove(s.key);setDirty();
        if(s.route==1 && s.target!=null && w.getEntity(s.target)!=null)w.getEntity(s.target).discard();
        for(var who:s.contributors)pending.computeIfAbsent(who,k->new HashSet<>()).add(s.key);
        // One world reward is committed before any item is created.
        Block.popResource(w,s.altar.above(),new ItemStack(Fuzhou.COIN.get(),s.chamber?32:16));
        Block.popResource(w,s.altar.above(),new ItemStack(Fuzhou.INK.get(),s.chamber?3:1));
        Block.popResource(w,s.altar.above(),new ItemStack(Fuzhou.SEAL.get(),2));
        Block.popResource(w,s.altar.above(),new ItemStack(GraveRelics.memento(s.event,s.route==1)));
        if(s.chamber || s.large && Math.floorMod(s.key.hashCode(),3)==0)Block.popResource(w,s.altar.above(),new ItemStack(Math.floorMod(s.key.hashCode(),2)==0?GraveRelics.LAMP.get().asItem():GraveRelics.SLIPS.get()));
        var stand=w.getBlockState(s.altar);if(stand.is(Gravestone.STAND.get()))w.setBlock(s.altar,stand.setValue(Gravestone.RESULT,s.route),3);
        coffinOutcome(w,s,s.route==2 && !s.resealed);
        if(s.event==1 && s.route==1 && s.paper!=null && w.hasChunkAt(s.paper)) {
            var paper=w.getBlockState(s.paper);
            if(paper.is(PaperFigure.FIGURE.get()) && w.getBlockState(s.paper.above()).is(PaperFigure.FIGURE.get())) {
                var direction=Direction.getNearest(s.anchor.getX()-s.paper.getX(),0,s.anchor.getZ()-s.paper.getZ());
                if(direction.getAxis().isHorizontal()) {paper=paper.setValue(PaperFigure.FACE,direction);w.setBlock(s.paper,paper,3);w.setBlock(s.paper.above(),paper.setValue(PaperFigure.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),3);}
            }
        }
        for(var who:s.contributors) {var p=w.getServer().getPlayerList().getPlayer(who);if(p!=null) {deliver(p);p.displayClientMessage(text(s.route==1?"rested":"breached"),false);}}
        w.sendParticles(ParticleTypes.SOUL,s.altar.getX()+.5,s.altar.getY()+1.3,s.altar.getZ()+.5,24,.6,.6,.6,.04);
    }
    private static void coffinOutcome(ServerLevel w,Site s,boolean open) {
        if(s.coffin==null || !w.hasChunkAt(s.coffin) || !(w.getBlockEntity(s.coffin) instanceof Coffin coffin) || !coffin.empty())return;
        var state=w.getBlockState(s.coffin);if(!state.is(CoffinBlock.WOOD.get()) || state.getValue(CoffinBlock.HEAD))return;
        var head=s.coffin.relative(CoffinBlock.axis(state));if(!CoffinBlock.pair(state,w.getBlockState(head)))return;
        state=state.setValue(CoffinBlock.OPEN,open).setValue(CoffinBlock.PAPER,open?0:1);w.setBlock(s.coffin,state,3);w.setBlock(head,state.setValue(CoffinBlock.HEAD,true),3);
    }
    void deliver(Player p) {
        var rewards=pending.remove(p.getUUID());if(rewards==null)return;
        var knowledge=Handbook.knowledge(p);var claimed=knowledge.getCompound("GraveRewards");
        for(String key:rewards)if(!claimed.getBoolean(key)) {claimed.putBoolean(key,true);p.giveExperiencePoints(30);award(p,"grave_resolver");}
        knowledge.put("GraveRewards",claimed);setDirty();
    }
    void tick(ServerLevel w) {
        long now=w.getGameTime();
        for(String key:List.copyOf(active)) {
            var s=sites.get(key);if(s==null || s.done) {active.remove(key);continue;}
            if(!w.hasChunkAt(s.altar))continue;
            var owner=s.owner==null?null:w.getPlayerByUUID(s.owner);
            if(s.route==1) {
                if(owner==null || !owner.isAlive() || owner.isSpectator() || !s.contains(owner.blockPosition(),6) || !canPay(owner,s)) {reset(w,s);continue;}
                w.sendParticles(ParticleTypes.END_ROD,s.altar.getX()+.5,s.altar.getY()+1.4,s.altar.getZ()+.5,3,.3,.3,.3,.01);
                owner.displayClientMessage(text("ritual_progress",Math.max(0,(s.due-now+19)/20)),true);
                if(now>=s.due) {price(s).forEach((item,n)->Trade.take(owner,item,n));finish(w,s);}
            } else {
                boolean near=s.contributors.stream().map(w::getPlayerByUUID).anyMatch(p->p!=null && p.isAlive() && !p.isSpectator() && s.contains(p.blockPosition(),16));
                if(near)s.away=-1;else if(s.away<0)s.away=now;
                if(w.getDifficulty()==Difficulty.PEACEFUL || s.away>=0 && now-s.away>=600) {reset(w,s);continue;}
                if(s.target!=null && w.getEntity(s.target) instanceof Mob mob && mob.isAlive()) {
                    s.last=mob.blockPosition();s.missing=-1;
                    if(mob.hasEffect(Sealing.SEALED) && s.event==2 && owner!=null && s.contains(mob.blockPosition(),3)
                            && owner.getInventory().countItem(Rites.NAIL.get())>0) {Trade.take(owner,Rites.NAIL.get(),1);s.resealed=true;mob.discard();finish(w,s);continue;}
                    if(!s.contains(mob.blockPosition(),16))mob.getNavigation().moveTo(s.altar.getX()+.5,s.altar.getY()+1,s.altar.getZ()+.5,1);
                } else if(w.hasChunkAt(s.last)) {if(s.missing<0)s.missing=now;else if(now-s.missing>=100)reset(w,s);}
            }
            setDirty();
        }
    }
    static boolean bound(Entity mob) {return mob.getPersistentData().contains(BOUND,Tag.TAG_STRING);}
    static boolean calm(Entity mob) {return bound(mob) && mob.getPersistentData().getBoolean("GraveCalm");}
    static void contributed(Entity mob,Player p) {
        if(!(mob.level() instanceof ServerLevel w) || !bound(mob) || p.isSpectator())return;
        var s=get(w).sites.get(mob.getPersistentData().getString(BOUND));
        if(s!=null && !s.done && s.route!=0 && s.contains(p.blockPosition(),16)) {s.contributors.add(p.getUUID());get(w).setDirty();}
    }
    boolean quiet(BlockPos p) {return chunks.getOrDefault(new ChunkPos(p).toLong(),List.of()).stream().anyMatch(s->s.done && s.contains(p,8));}
    @SubscribeEvent public static void tick(LevelTickEvent.Post e) {if(e.getLevel() instanceof ServerLevel w && w.getGameTime()%20==0)get(w).tick(w);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e) {
        var mob=e.getEntity();if(e.isCanceled() || !bound(mob) || !(mob.level() instanceof ServerLevel w))return;
        if(e.getSource().getEntity() instanceof Player p)contributed(mob,p);
        var book=get(w);var s=book.sites.get(mob.getPersistentData().getString(BOUND));
        if(s!=null && !s.done && s.route==2 && mob.getUUID().equals(s.target))book.finish(w,s);
    }
    @SubscribeEvent public static void hit(LivingDamageEvent.Post e) {if(e.getSource().getEntity() instanceof Player p)contributed(e.getEntity(),p);}
    @SubscribeEvent public static void drops(LivingDropsEvent e) {if(bound(e.getEntity()))e.setCanceled(true);}
    @SubscribeEvent public static void experience(LivingExperienceDropEvent e) {if(bound(e.getEntity()))e.setDroppedExperience(0);}
    @SubscribeEvent public static void join(EntityJoinLevelEvent e) {
        if(!(e.getLevel() instanceof ServerLevel w) || !e.loadedFromDisk() || !bound(e.getEntity()))return;
        var s=get(w).sites.get(e.getEntity().getPersistentData().getString(BOUND));
        if(s==null || s.done || s.route==0 || !e.getEntity().getUUID().equals(s.target))e.setCanceled(true);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {if(e.getEntity().level() instanceof ServerLevel w)for(var level:w.getServer().getAllLevels())get(level).deliver(e.getEntity());}
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider lookup) {
        n.putInt("Version",1);var list=new ListTag();
        for(var s:sites.values()) {
            var t=new CompoundTag();t.putString("Key",s.key);t.putIntArray("Bounds",new int[]{s.bounds.minX(),s.bounds.minY(),s.bounds.minZ(),s.bounds.maxX(),s.bounds.maxY(),s.bounds.maxZ()});
            t.putLong("Anchor",s.anchor.asLong());t.putLong("Altar",s.altar.asLong());t.putBoolean("Large",s.large);t.putBoolean("Chamber",s.chamber);t.putInt("Event",s.event);t.putInt("Variant",s.variant);
            t.putInt("Clues",s.clues);t.putInt("Route",s.route);t.putBoolean("Done",s.done);t.putLong("Due",s.due);t.putLong("Away",s.away);t.putLong("Missing",s.missing);t.putLong("Last",s.last.asLong());
            t.putBoolean("Resealed",s.resealed);
            if(s.owner!=null)t.putUUID("Owner",s.owner);if(s.target!=null)t.putUUID("Target",s.target);t.put("Contributors",GhostFestival.ids(s.contributors));list.add(t);
            if(s.coffin!=null)t.putLong("Coffin",s.coffin.asLong());if(s.paper!=null)t.putLong("Paper",s.paper.asLong());
        }
        n.put("Sites",list);var rewards=new ListTag();pending.forEach((who,keys)->{for(String key:keys) {var t=new CompoundTag();t.putUUID("Player",who);t.putString("Site",key);rewards.add(t);}});n.put("Pending",rewards);return n;
    }
    static GraveSites load(CompoundTag n,HolderLookup.Provider lookup) {
        var book=new GraveSites();
        for(var tag:n.getList("Sites",Tag.TAG_COMPOUND)) {
            var t=(CompoundTag)tag;var b=t.getIntArray("Bounds");if(b.length!=6 || t.getString("Key").isEmpty())continue;
            var s=new Site(t.getString("Key"),new BoundingBox(b[0],b[1],b[2],b[3],b[4],b[5]),BlockPos.of(t.getLong("Anchor")),BlockPos.of(t.getLong("Altar")),t.getBoolean("Large"),t.getBoolean("Chamber"),Math.floorMod(t.getInt("Event"),3),Math.floorMod(t.getInt("Variant"),3));
            s.clues=t.getInt("Clues")&3;s.route=Math.clamp(t.getInt("Route"),0,2);s.done=t.getBoolean("Done");s.due=t.getLong("Due");s.away=t.getLong("Away");s.missing=t.getLong("Missing");s.last=BlockPos.of(t.getLong("Last"));
            s.resealed=t.getBoolean("Resealed");
            s.owner=t.hasUUID("Owner")?t.getUUID("Owner"):null;s.target=t.hasUUID("Target")?t.getUUID("Target"):null;s.contributors.addAll(GhostFestival.ids(t,"Contributors"));book.add(s);
            s.coffin=t.contains("Coffin",Tag.TAG_LONG)?BlockPos.of(t.getLong("Coffin")):null;s.paper=t.contains("Paper",Tag.TAG_LONG)?BlockPos.of(t.getLong("Paper")):null;
        }
        for(var tag:n.getList("Pending",Tag.TAG_COMPOUND)) {var t=(CompoundTag)tag;if(t.hasUUID("Player"))book.pending.computeIfAbsent(t.getUUID("Player"),k->new HashSet<>()).add(t.getString("Site"));}
        return book;
    }
}
