package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;

/** Only settle the exact live members that were offered to this visitor. */
record ReturnRite(List<UUID> members, int coins) {
    static final String FIRST=ID+".firstEscort";
    static final ReturnRite NONE=new ReturnRite(List.of(),0);
    static boolean allowed(Mob mob) {
        if(mob instanceof WanderingGhost g && g.festivalBound())return false;
        if (mob instanceof CorpseKing || mob.getPersistentData().getBoolean(Escort.SUMMON)) return false;
        var spawn=mob.getSpawnType();
        if (spawn==MobSpawnType.NATURAL) return true;
        if (spawn!=null && spawn!=MobSpawnType.STRUCTURE) return false;
        var source=mob.getPersistentData().getString(ID+".origin");
        return "mortuary".equals(source) || "cemetery".equals(source);
    }
    static ReturnRite inspect(Player p, Taoist priest) {
        if (!(p.level() instanceof ServerLevel w) || !p.isAlive() || p.isSpectator() || priest.level()!=w
                || !priest.isAlive() || !priest.atTemple() || priest.distanceToSqr(p)>36) return NONE;
        var ledger=Escort.get(w.getServer());
        var party=ledger.parties.get(p.getUUID());
        if (party==null || party.away!=0 || party.end<=w.getGameTime() || !party.dimension.equals(w.dimension())) return NONE;
        List<UUID> targets=new ArrayList<>();
        int sum=0;
        for (var entry : party.members.entrySet()) {
            UUID id=entry.getKey();
            if (entry.getValue()!=0 || ledger.delivered.contains(id) || !(w.getEntity(id) instanceof Mob m)
                    || !Escort.valid(m) || !m.getType().is(Escort.ALLOWED) || !allowed(m) || m.isPassenger() || m.isVehicle()
                    || m.isLeashed() || !Escort.controlled(m) || m.distanceToSqr(priest)>64) continue;
            var tag=m.getPersistentData();
            if (!p.getUUID().equals(tag.getUUID(Escort.OWNER)) || tag.hasUUID(FIRST) && !p.getUUID().equals(tag.getUUID(FIRST))) continue;
            if (targets.size()==TaoistMenu.MAX_TYPES) return NONE;
            targets.add(id);
            sum+=6+Math.floorMod(id.hashCode(),5);
        }
        return new ReturnRite(List.copyOf(targets),sum);
    }
    boolean complete(Player p,Taoist priest) {
        if (members.isEmpty() || !equals(inspect(p,priest)) || !Trade.room(p,Fuzhou.COIN.get(),coins)) return false;
        var world=(ServerLevel)p.level();
        var ledger=Escort.get(world.getServer());
        // Reserve the batch before any removal can invoke listeners.
        var batch=members.stream().map(id -> (Mob)world.getEntity(id)).toList();
        ledger.delivered.addAll(members);
        for (Mob mob : batch) ledger.remove(p,mob,false);
        for (Mob mob : batch) {
            world.sendParticles(ParticleTypes.END_ROD,mob.getX(),mob.getY()+1,mob.getZ(),18,.28,.55,.28,.025);
            mob.discard();
        }
        Commission.returned(p,members.size());
        Trade.give(p,Fuzhou.COIN.get(),coins);
        p.giveExperiencePoints(5*members.size());
        return true;
    }
}
