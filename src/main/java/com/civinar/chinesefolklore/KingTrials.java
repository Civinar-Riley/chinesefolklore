package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** One record per cleared site or active fight. No chunk tickets or idle coffin scans. */
@EventBusSubscriber(modid=ID)
public final class KingTrials extends SavedData {
    static final long COOLDOWN=3L*24000;
    static final String MASTER=ID+".king";
    static final Factory<KingTrials> FACTORY=new Factory<>(KingTrials::new,KingTrials::load);
    final Map<BlockPos,Long> cleared=new HashMap<>();
    final Map<UUID,Fight> active=new HashMap<>();
    // Waking rituals are cancellable. No items leave the inventory until the mob is admitted.
    final Map<BlockPos,KingRitual.Call> calls=new HashMap<>();
    // Only the overworld owns these two fields, even for a coffin placed in another dimension.
    private boolean defeated;
    private final Set<UUID> pending=new HashSet<>();

    static KingTrials get(ServerLevel w) {
        return w.getDataStorage().computeIfAbsent(FACTORY,ID+"_kings");
    }
    static final class Fight {
        final UUID king;
        final BlockPos site;
        final Set<UUID> participants=new HashSet<>(), fallen=new HashSet<>(), guards=new HashSet<>();
        int summoned;
        long awaySince=-1;
        Fight(UUID king,BlockPos site) { this.king=king; this.site=site.immutable(); }
        boolean full() { return guards.size()>2 || summoned>6; }
        boolean absent(long now,boolean near) {
            if (near) awaySince=-1;
            else if (awaySince<0) awaySince=now;
            return awaySince>=0 && now-awaySince>=1200;
        }
    }
    Fight at(BlockPos site) {
        for (var f:active.values()) if (f.site.equals(site)) return f;
        return null;
    }
    void start(Fight f,Player p,long now) {
        f.participants.add(p.getUUID());
        active.put(f.king,f);
        if (cleared.containsKey(f.site)) cleared.put(f.site,now+COOLDOWN);
        setDirty();
    }
    void join(Fight f,Player p) {
        if (f!=null && !p.isSpectator() && p.isAlive() && f.participants.add(p.getUUID())) setDirty();
    }
    static void support(Player healer,Player target) {
        if (healer==target || !(target.level() instanceof ServerLevel w) || healer.level()!=w) return;
        SpringFestival.support(healer,target);
        var book=get(w);
        for (var f:book.active.values()) if (f.participants.contains(target.getUUID())
                && inRange(f,target) && inRange(f,healer)) book.join(f,healer);
    }
    // A heal event has no source. Scope instant healing to the actual potion/cloud tick,
    // and associate regeneration with the exact effect instance until it heals once.
    private Entity dispenser;
    private record Regeneration(MobEffectInstance effect,int amplifier,java.lang.ref.WeakReference<Player> owner) {}
    private final Map<Player,Regeneration> healing=new WeakHashMap<>();
    private static Entity owner(Entity source) {
        return source instanceof ThrownPotion potion?potion.getOwner():source instanceof AreaEffectCloud cloud?cloud.getOwner():source;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void beforePotion(EntityTickEvent.Pre e) {
        var source=e.getEntity();
        if ((source instanceof ThrownPotion || source instanceof AreaEffectCloud) && source.level() instanceof ServerLevel w) {
            var book=get(w);
            if (!book.active.isEmpty() || !SpringFestival.get(w).active.isEmpty()) book.dispenser=source;
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void afterPotion(EntityTickEvent.Post e) {
        var source=e.getEntity();
        if ((source instanceof ThrownPotion || source instanceof AreaEffectCloud) && source.level() instanceof ServerLevel w) {
            var book=get(w);
            if (book.dispenser==source) book.dispenser=null;
        }
    }
    @SubscribeEvent public static void regen(MobEffectEvent.Added e) {
        if (!(e.getEntity() instanceof Player target) || !e.getEffectInstance().is(MobEffects.REGENERATION)
                || !(target.level() instanceof ServerLevel w)) return;
        var book=get(w);var old=e.getOldEffectInstance();var next=e.getEffectInstance();
        if (book.active.isEmpty() && SpringFestival.get(w).active.isEmpty() || old!=null && (old.getAmplifier()>next.getAmplifier() || old.getAmplifier()==next.getAmplifier()
                && (old.isInfiniteDuration() || !next.isInfiniteDuration() && old.getDuration()>=next.getDuration()))) return;
        book.healing.remove(target);
        if (owner(e.getEffectSource()) instanceof Player healer && healer!=target)
            book.healing.put(target,new Regeneration(old==null?next:old,next.getAmplifier(),new java.lang.ref.WeakReference<>(healer)));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void healed(LivingHealEvent e) {
        if (!(e.getEntity() instanceof Player target) || !(target.level() instanceof ServerLevel w) || e.getAmount()<=0
                || target.getHealth()>=target.getMaxHealth() || !target.isAlive()) return;
        var book=get(w);if (book.active.isEmpty() && SpringFestival.get(w).active.isEmpty()) return;
        if (book.dispenser!=null && owner(book.dispenser) instanceof Player healer) { support(healer,target); return; }
        var record=book.healing.get(target);if (record==null) return;
        var effect=target.getEffect(MobEffects.REGENERATION);
        if (record.effect()!=effect || effect.getAmplifier()!=record.amplifier()) { book.healing.remove(target);return; }
        if (e.getAmount()==1 && MobEffects.REGENERATION.value().shouldApplyEffectTickThisTick(effect.getDuration(),effect.getAmplifier())) {
            book.healing.remove(target);
            var healer=record.owner().get();if (healer!=null) support(healer,target);
        }
    }
    static boolean inRange(Fight f,Player p) {
        return p.isAlive() && !p.isSpectator() && p.distanceToSqr(f.site.getCenter())<=4096;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void scaledHealth(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof CorpseKing king && king.healthScale()>1)
            event.setNewDamage(event.getNewDamage()/king.healthScale());
    }
    @SubscribeEvent public static void damage(LivingDamageEvent.Post event) {
        if (event.getNewDamage()>0 && event.getEntity() instanceof CorpseKing king
                && event.getSource().getEntity() instanceof Player p) king.contribute(p);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel w)) return;
        if (event.getEntity() instanceof Player p) {
            var book=get(w);
            for (var f:book.active.values()) if (f.participants.contains(p.getUUID())) {
                f.fallen.add(p.getUUID()); book.setDirty();
            }
        } else if (event.getEntity() instanceof QingZombie z && z.getPersistentData().hasUUID(MASTER)) {
            var book=get(w); var f=book.active.get(z.getPersistentData().getUUID(MASTER));
            if (f!=null && f.guards.remove(z.getUUID())) book.setDirty();
        }
    }
    // Chunk unloads are temporary. Only an actual removal frees a guard slot or cancels a fight.
    @SubscribeEvent public static void leave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel w)) return;
        Entity entity=e.getEntity();var reason=entity.getRemovalReason();
        if (reason==null || !reason.shouldDestroy()) return;
        if (entity instanceof CorpseKing) {
            var book=get(w);var f=book.active.get(entity.getUUID());
            if (f!=null) book.fail(w,f);
        } else if (entity instanceof QingZombie z && z.getPersistentData().hasUUID(MASTER)) {
            var book=get(w);var f=book.active.get(z.getPersistentData().getUUID(MASTER));
            if (f!=null && f.guards.remove(z.getUUID())) book.setDirty();
        }
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w)) return;
        var book=get(w); long now=w.getGameTime();
        if (!book.calls.isEmpty()) for (var call:List.copyOf(book.calls.values())) {
            if (call.tick(w,book,now)) book.calls.remove(call.site(),call);
        }
        book.dispenser=null;
        if (book.active.isEmpty()) { if (SpringFestival.get(w).active.isEmpty() && !book.healing.isEmpty()) book.healing.clear();return; }
        for (var f:List.copyOf(book.active.values())) {
            if (!f.fallen.isEmpty() && f.fallen.containsAll(f.participants)) { book.fail(w,f); continue; }
            if (now%10!=0) continue;
            boolean near=false;
            for (UUID id:f.participants) {
                Player p=w.getPlayerByUUID(id);
                if (p==null || !p.isAlive()) continue;
                if (f.fallen.remove(id)) book.setDirty();
                near|=inRange(f,p);
            }
            long last=f.awaySince;
            if (w.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL || f.absent(now,near)) book.fail(w,f);
            else if (last!=f.awaySince) book.setDirty();
        }
    }
    void removeSite(ServerLevel w,BlockPos pos) {
        calls.remove(pos);
        if (cleared.remove(pos)!=null) setDirty();
        var f=at(pos); if (f!=null) fail(w,f);
    }
    void fail(ServerLevel w,Fight f) {
        if (!active.remove(f.king,f)) return;
        if (w.getEntity(f.king) instanceof CorpseKing king && !king.isRemoved()) king.discard();
        clearGuards(w,f); setDirty();
    }
    private static void clearGuards(ServerLevel w,Fight f) {
        for (UUID id:f.guards) if (w.getEntity(id) instanceof QingZombie z) z.discard();
        // Unloaded guards and the king check their fight on their next server tick.
    }
    boolean validGuard(QingZombie z) {
        var f=active.get(z.getPersistentData().getUUID(MASTER));
        return f!=null && f.guards.contains(z.getUUID());
    }
    boolean firstKill() {
        if (defeated) return false;
        defeated=true; setDirty(); return true;
    }
    void victory(ServerLevel w,CorpseKing king,long now) {
        var f=active.remove(king.getUUID());
        if (f==null) return; // No rewards for commands, duplicate death events or stale saves.
        cleared.putIfAbsent(f.site,now+COOLDOWN);
        clearGuards(w,f); setDirty();
        var global=get(w.getServer().overworld());
        boolean first=global.firstKill();
        var rng=king.getRandom();
        king.spawnAtLocation(new ItemStack(Fuzhou.COIN.get(),32+rng.nextInt(33)));
        king.spawnAtLocation(new ItemStack(CorpseKing.PLATE.get(),2+rng.nextInt(3)));
        if (rng.nextInt(100)<35) king.spawnAtLocation(CorpseKing.SHARD.get());
        if (rng.nextBoolean()) king.spawnAtLocation((rng.nextBoolean()?Pattern.THUNDER:Pattern.GUARD).scroll.get());
        if (first || rng.nextInt(5)==0) king.spawnAtLocation(CorpseKing.HEAD.get());
        ExperienceOrb.award(w,king.position(),100);
        for (UUID id:f.participants) {
            var p=w.getServer().getPlayerList().getPlayer(id);
            if (p==null) { global.pending.add(id); global.setDirty(); }
            else credit(p);
        }
    }
    static void credit(Player p) {
        var data=Handbook.knowledge(p);
        if (!data.getBoolean("kingSlain")) {
            data.putBoolean("kingSlain",true);
            if (p instanceof ServerPlayer sp) award(sp,"king_slayer");
        }
        if (Commission.KING.state(p)==Commission.ACTIVE) {
            data.putInt("kingWins",1); Commission.sync(p);
        }
    }
    static void award(ServerPlayer p,String name) {
        var advancement=p.server.getAdvancements().get(id(name));
        if (advancement!=null) p.getAdvancements().award(advancement,"done");
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            var book=get(p.server.overworld());
            if (book.pending.remove(p.getUUID())) { credit(p); book.setDirty(); }
        }
    }
    private static ListTag ids(Set<UUID> set) {
        ListTag list=new ListTag(); for (UUID id:set) list.add(NbtUtils.createUUID(id)); return list;
    }
    private static void ids(CompoundTag tag,String key,Set<UUID> out) {
        for (var id:tag.getList(key,Tag.TAG_INT_ARRAY)) out.add(NbtUtils.loadUUID(id));
    }
    @Override public CompoundTag save(CompoundTag data,HolderLookup.Provider provider) {
        data.putBoolean("Defeated",defeated); data.put("Pending",ids(pending));
        var sites=new ListTag(); var fights=new ListTag();
        cleared.forEach((pos,next)->{
            var n=new CompoundTag(); n.putLong("Site",pos.asLong()); n.putLong("Next",next); sites.add(n);
        });
        for (var f:active.values()) {
            var n=new CompoundTag(); n.putUUID("King",f.king); n.putLong("Site",f.site.asLong());
            n.put("Players",ids(f.participants)); n.put("Fallen",ids(f.fallen)); n.put("Guards",ids(f.guards));
            n.putInt("Total",f.summoned); n.putLong("Away",f.awaySince); fights.add(n);
        }
        data.put("Cleared",sites); data.put("Fights",fights); return data;
    }
    static KingTrials load(CompoundTag data,HolderLookup.Provider provider) {
        var book=new KingTrials(); book.defeated=data.getBoolean("Defeated"); ids(data,"Pending",book.pending);
        for (var v:data.getList("Cleared",Tag.TAG_COMPOUND)) {
            var n=(CompoundTag)v; book.cleared.put(BlockPos.of(n.getLong("Site")),n.getLong("Next"));
        }
        for (var v:data.getList("Fights",Tag.TAG_COMPOUND)) {
            var n=(CompoundTag)v; var f=new Fight(n.getUUID("King"),BlockPos.of(n.getLong("Site")));
            ids(n,"Players",f.participants); ids(n,"Fallen",f.fallen); ids(n,"Guards",f.guards);
            f.summoned=n.getInt("Total"); f.awaySince=n.getLong("Away"); book.active.put(f.king,f);
        }
        return book;
    }
}
