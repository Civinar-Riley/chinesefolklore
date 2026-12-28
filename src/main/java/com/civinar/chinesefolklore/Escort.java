package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The ledger is global so changing dimensions cannot create a second party. No chunk tickets. */
@EventBusSubscriber(modid=ID)
public final class Escort extends SavedData {
    static final String OWNER = ID+".escort", GRACE = ID+".releaseAt", SUMMON = ID+".summoned";
    static final TagKey<EntityType<?>> ALLOWED = TagKey.create(Registries.ENTITY_TYPE,id("escortable"));
    static final AttributeModifier MARK = new AttributeModifier(id("escort"),0,AttributeModifier.Operation.ADD_VALUE);
    static final int RECOVER = 300, OFFLINE = 1200, BUFFER = 200;
    static final Factory<Escort> FACTORY = new Factory<>(Escort::new,Escort::load);
    final Set<UUID> delivered = new HashSet<>();
    final Map<UUID,Party> parties = new HashMap<>();
    // Unloaded members need only a short tombstone. After it expires, a stale owner tag is cleared on load.
    final Map<UUID,Long> released = new HashMap<>();
    static void register() {}
    static Escort get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY,ID+"_escort");
    }
    static class Party {
        final ResourceKey<Level> dimension;
        final LinkedHashMap<UUID,Long> members = new LinkedHashMap<>(); // zero or recovery deadline
        boolean following;
        long end, away;
        Party(ResourceKey<Level> dimension, long end) { this.dimension=dimension; this.end=end; }
        long expiry(UUID member) {
            if (away != 0) return away;
            long lost = members.getOrDefault(member,0L);
            return lost == 0 ? end : Math.min(end,lost);
        }
    }
    static boolean controlled(Entity e) {
        if (!(e instanceof Mob mob)) return false;
        return e.level().isClientSide ? mob.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(MARK.id())
                : mob.getPersistentData().hasUUID(OWNER);
    }
    static boolean valid(Mob mob) {
        return !(mob instanceof CorpseKing) && mob.isAlive() && !mob.getPersistentData().getBoolean(SUMMON)
                && !(mob instanceof ZombieVillager villager && villager.isConverting());
    }
    static boolean eligible(Mob mob) {
        return valid(mob) && mob.getType().is(ALLOWED) && mob.hasEffect(Sealing.SEALED)
                && !mob.isPassenger() && !mob.isVehicle() && !controlled(mob);
    }
    boolean space(Player p) {
        var party=parties.get(p.getUUID());
        return party==null || party.dimension.equals(p.level().dimension()) && party.away==0 && party.members.size()<PARTY_LIMIT.get();
    }
    boolean add(Player p, Mob mob, long now) {
        if (!eligible(mob) || mob.level()!=p.level() || !space(p)) return false;
        var party=parties.computeIfAbsent(p.getUUID(),k->new Party(p.level().dimension(),now+CONTROL_SECONDS.get()*20L));
        if (party.end<=now || party.members.putIfAbsent(mob.getUUID(),0L)!=null) return false;
        peel(mob);
        if (!mob.getPersistentData().hasUUID(ReturnRite.FIRST)) mob.getPersistentData().putUUID(ReturnRite.FIRST,p.getUUID());
        mob.getPersistentData().putUUID(OWNER,p.getUUID());
        mark(mob);
        setDirty();
        return true;
    }
    private static void mark(Mob mob) {
        Sealing.stop(mob);
        var speed=mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!speed.hasModifier(MARK.id())) speed.addTransientModifier(MARK);
        mob.setAggressive(true);
    }
    static void peel(Mob mob) {
        mob.getPersistentData().remove(GRACE);
        mob.removeEffect(Sealing.SEALED);
    }
    static void detach(Mob mob, long until, long now) {
        mob.getPersistentData().remove(OWNER);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(MARK.id());
        mob.setAggressive(false);
        Sealing.stop(mob);
        if (until>now) {
            mob.getPersistentData().putLong(GRACE,until);
            mob.addEffect(new MobEffectInstance(Sealing.SEALED,(int)(until-now),0,false,false,true));
        }
    }
    private void release(ServerLevel world, UUID id, long end, long now) {
        if (world!=null && world.getEntity(id) instanceof Mob mob) detach(mob,end+BUFFER,now);
        else if (end+BUFFER>now) released.put(id,end+BUFFER);
        setDirty();
    }
    boolean remove(Player owner, Mob mob, boolean grace) {
        var party=parties.get(owner.getUUID());
        if (party==null || party.members.remove(mob.getUUID())==null) return false;
        long now=owner.level().getGameTime();
        detach(mob,grace ? now+BUFFER : 0,now);
        if (party.members.isEmpty()) parties.remove(owner.getUUID());
        setDirty();
        return true;
    }
    enum Order { TOGGLE, RENEW, DISMISS }
    boolean command(Player player, Order order, long now) {
        var party=parties.get(player.getUUID());
        if (party==null || !party.dimension.equals(player.level().dimension())) return false;
        var world=(ServerLevel)player.level();
        if (order==Order.DISMISS) {
            party.members.forEach((id,deadline)->release(world,id,Math.min(now,party.expiry(id)),now));
            parties.remove(player.getUUID());
            setDirty();
            return true;
        }
        boolean found=false, reclaim=party.away!=0;
        for (var entry:party.members.entrySet()) {
            UUID id=entry.getKey();
            if (party.expiry(id)<=now) continue;
            if (world.getEntity(id) instanceof Mob m && player.distanceToSqr(m)<=576 && valid(m)) {
                found=true;
                entry.setValue(0L);
            } else if (reclaim) entry.setValue(now+RECOVER);
        }
        if (!found) return false;
        party.away=0;
        if (order==Order.RENEW || reclaim) party.end=now+CONTROL_SECONDS.get()*20L;
        if (order==Order.TOGGLE && !reclaim) party.following=!party.following;
        setDirty();
        return true;
    }
    void away(Party party, long now) {
        if (party!=null && party.away==0 && now<party.end) {
            party.away=now+OFFLINE;
            setDirty();
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { leave(e.getEntity()); }
    @SubscribeEvent public static void changed(PlayerEvent.PlayerChangedDimensionEvent e) { leave(e.getEntity()); }
    private static void leave(Player player) {
        if (player.level() instanceof ServerLevel level) {
            Escort ledger=get(level.getServer());
            ledger.away(ledger.parties.get(player.getUUID()),level.getGameTime());
        }
    }
    @SubscribeEvent public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof Player p) leave(p);
    }
    @SubscribeEvent public static void portal(EntityTravelToDimensionEvent e) {
        if (controlled(e.getEntity())) e.setCanceled(true);
    }
    @SubscribeEvent public static void despawn(MobDespawnEvent e) {
        if (controlled(e.getEntity())) e.setResult(MobDespawnEvent.Result.DENY);
    }
    @SubscribeEvent public static void loaded(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel world) || !(e.getEntity() instanceof Mob mob)) return;
        var data=mob.getPersistentData();
        long now=world.getGameTime();
        if (controlled(mob)) {
            Escort ledger=get(world.getServer());
            Party party=ledger.parties.get(data.getUUID(OWNER));
            if (party!=null && party.members.containsKey(mob.getUUID()) && party.dimension.equals(world.dimension())) {
                if (party.expiry(mob.getUUID())>now) { mark(mob); return; }
                long due=party.expiry(mob.getUUID());
                party.members.remove(mob.getUUID());
                detach(mob,due+BUFFER,now);
            } else {
                Long end=ledger.released.remove(mob.getUUID());
                detach(mob,end==null ? 0 : end,now);
            }
            ledger.setDirty();
        } else if (data.contains(GRACE)) {
            long remaining=data.getLong(GRACE)-now;
            peel(mob);
            if (remaining>0) {
                data.putLong(GRACE,now+remaining);
                mob.addEffect(new MobEffectInstance(Sealing.SEALED,(int)remaining,0,false,false,true));
            }
        }
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Pre e) {
        var server=e.getServer();
        Escort ledger=get(server);
        long now=server.overworld().getGameTime();
        if (!ledger.released.isEmpty() && ledger.released.values().removeIf(end->end<=now)) ledger.setDirty();
        var it=ledger.parties.entrySet().iterator();
        while (it.hasNext()) {
            var entry=it.next();
            var party=entry.getValue();
            Player player=server.getPlayerList().getPlayer(entry.getKey());
            var level=server.getLevel(party.dimension);
            if (player==null || !player.isAlive() || player.level()!=level) ledger.away(party,now);
            ledger.update(party,player,level,now);
            if (party.members.isEmpty()) { it.remove(); ledger.setDirty(); }
        }
    }
    void update(Party party, Player player, ServerLevel level, long now) {
        int lost=0;
        long recover=Long.MAX_VALUE;
        var it=party.members.entrySet().iterator();
        while (it.hasNext()) {
            var member=it.next(); UUID id=member.getKey();
            long end=party.expiry(id);
            if (now>=end) { release(level,id,end,now); it.remove(); continue; }
            Entity entity=level==null ? null : level.getEntity(id);
            if (entity instanceof Mob m && !valid(m)) { detach(m,0,now); it.remove(); setDirty(); continue; }
            if (party.away!=0 || player==null) continue;
            if (member.getValue()==0 && (entity==null || player.distanceToSqr(entity)>576)) {
                member.setValue(now+RECOVER);
                setDirty();
                EscortBell.sound(player,"lost");
            }
            if (member.getValue()!=0) { lost++; recover=Math.min(recover,member.getValue()); }
        }
        if (player==null || party.members.isEmpty()) return;
        if (party.away==0 && party.end-now==200) EscortBell.sound(player,"warning");
        if (now%10!=0) return;
        var status=msg(party.away!=0?"reclaim":party.following?"march":"halt",party.members.size(),
                ((party.away!=0?party.away:party.end)-now+19)/20).copy();
        if (lost>0) status.append(msg("lost",lost,(recover-now+19)/20));
        player.displayClientMessage(status,true);
    }

    static class March extends Goal {
        final Mob mob;
        March(Mob mob) { this.mob=mob; setFlags(EnumSet.allOf(Flag.class)); }
        @Override public boolean canUse() { return controlled(mob); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { Sealing.stop(mob); }
        @Override public void tick() {
            if (!controlled(mob)) return;
            var level=(ServerLevel)mob.level();
            UUID owner=mob.getPersistentData().getUUID(OWNER);
            var party=get(level.getServer()).parties.get(owner);
            if (party==null || party.away!=0 || !party.following || party.members.getOrDefault(mob.getUUID(),-1L)!=0) {
                Sealing.stop(mob); return;
            }
            Entity ahead=level.getPlayerByUUID(owner);
            for (var member:party.members.entrySet()) {
                if (member.getKey().equals(mob.getUUID())) break;
                if (member.getValue()==0 && level.getEntity(member.getKey()) instanceof Mob m) ahead=m;
            }
            if (ahead==null || mob.distanceToSqr(ahead)<3.24) { Sealing.stop(mob); return; }
            mob.getLookControl().setLookAt(ahead,30,20);
            if (mob.tickCount%8==0) mob.getNavigation().moveTo(ahead,1.15);
            if (!(mob instanceof QingZombie) && mob.onGround() && !mob.getNavigation().isDone()) mob.getJumpControl().jump();
        }
    }
    @Override public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        root.putInt("Version",2);
        var history = new ListTag();
        delivered.forEach(id -> history.add(NbtUtils.createUUID(id)));
        root.put("Delivered",history);
        ListTag list=new ListTag();
        parties.forEach((owner,party)->{
            var t=new CompoundTag();
            t.putUUID("Owner",owner); t.putString("World",party.dimension.location().toString());
            t.putBoolean("Following",party.following); t.putLong("End",party.end); t.putLong("Away",party.away);
            t.put("Members",writeTimes(party.members)); list.add(t);
        });
        root.put("Parties",list); root.put("Released",writeTimes(released)); return root;
    }
    private static ListTag writeTimes(Map<UUID,Long> times) {
        var list=new ListTag();
        times.forEach((id,time)->{ var t=new CompoundTag(); t.putUUID("Id",id); t.putLong("Until",time); list.add(t); });
        return list;
    }
    private static void readTimes(ListTag list, Map<UUID,Long> times) {
        for (Tag value:list) { var t=(CompoundTag)value; times.put(t.getUUID("Id"),t.getLong("Until")); }
    }
    static Escort load(CompoundTag root, HolderLookup.Provider registries) {
        Escort ledger=new Escort();
        for (Tag id : root.getList("Delivered",Tag.TAG_INT_ARRAY)) ledger.delivered.add(NbtUtils.loadUUID(id));
        for (Tag value:root.getList("Parties",Tag.TAG_COMPOUND)) {
            var t=(CompoundTag)value;
            var party=new Party(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(t.getString("World"))),t.getLong("End"));
            party.following=t.getBoolean("Following"); party.away=t.getLong("Away");
            readTimes(t.getList("Members",Tag.TAG_COMPOUND),party.members);
            ledger.parties.put(t.getUUID("Owner"),party);
        }
        readTimes(root.getList("Released",Tag.TAG_COMPOUND),ledger.released);
        return ledger;
    }
}
