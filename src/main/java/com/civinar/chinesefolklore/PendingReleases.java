package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** A broken block cannot retain the snapshot if another mod vetoes the entity spawn. */
@EventBusSubscriber(modid=ID)
public final class PendingReleases extends SavedData {
    static final Factory<PendingReleases> FACTORY=new Factory<>(PendingReleases::new,PendingReleases::load);
    static final String KEY=ID+"_pending_releases";
    record Pending(BlockPos pos,CompoundTag body) {}
    private final Map<UUID,Pending> waiting=new LinkedHashMap<>();
    static void keep(ServerLevel w,BlockPos pos,CompoundTag body) {
        if (!body.hasUUID("UUID")) return;
        var data=w.getDataStorage().computeIfAbsent(FACTORY,KEY);
        data.waiting.putIfAbsent(body.getUUID("UUID"),new Pending(pos.immutable(),body.copy()));
        data.setDirty();
    }
    @SubscribeEvent public static void retry(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel w) || w.getGameTime()%40!=0) return;
        var data=w.getDataStorage().get(FACTORY,KEY);
        if (data!=null) data.retry(w);
    }
    void retry(ServerLevel w) {
        for (var it=waiting.entrySet().iterator();it.hasNext();) {
            var entry=it.next(); var pending=entry.getValue();
            if (!w.isPositionEntityTicking(pending.pos)) continue;
            if (w.getEntity(entry.getKey())==null) {
                Mob mob=Coffin.restore(w,pending.body);
                if (mob==null) continue;
                mob.moveTo(Vec3.atBottomCenterOf(pending.pos),0,0);
                if (!w.noCollision(mob) || !w.addFreshEntity(mob)) continue;
            }
            it.remove(); setDirty();
        }
    }
    @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider registries) {
        var list=new ListTag();
        for (var value:waiting.values()) {
            var tag=new CompoundTag(); tag.putLong("Pos",value.pos.asLong());tag.put("Body",value.body.copy());list.add(tag);
        }
        root.put("Pending",list); return root;
    }
    static PendingReleases load(CompoundTag root,HolderLookup.Provider registries) {
        var data=new PendingReleases();
        for (Tag value:root.getList("Pending",Tag.TAG_COMPOUND)) {
            var tag=(CompoundTag)value; var body=tag.getCompound("Body");
            if (body.hasUUID("UUID")) data.waiting.put(body.getUUID("UUID"),new Pending(BlockPos.of(tag.getLong("Pos")),body));
        }
        return data;
    }
}
