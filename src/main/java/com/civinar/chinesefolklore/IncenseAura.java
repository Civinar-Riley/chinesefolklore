package com.civinar.chinesefolklore;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.registries.*;

@EventBusSubscriber(modid = ChineseFolklore.ID)
public final class IncenseAura {
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ChineseFolklore.ID);
    static final DeferredHolder<MobEffect, MobEffect> CALM = EFFECTS.register("calm", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xbcd4a4) {});
    private static final String NEXT_HEAL = "chinese_folklore.next_heal";
    private static final Map<ServerLevel, Map<Long, Set<BlockEntity>>> ACTIVE = new IdentityHashMap<>();

    static void track(ServerLevel level, BlockEntity source) {
        ACTIVE.computeIfAbsent(level, k -> new HashMap<>()).computeIfAbsent(
                ChunkPos.asLong(source.getBlockPos()), k -> new HashSet<>()).add(source);
    }
    static void forget(BlockEntity source) {
        if (!(source.getLevel() instanceof ServerLevel level)) return;
        var chunks = ACTIVE.get(level);
        if (chunks == null) return;
        long key = ChunkPos.asLong(source.getBlockPos());
        var set = chunks.get(key);
        if (set != null && set.remove(source) && set.isEmpty()) chunks.remove(key);
        if (chunks.isEmpty()) ACTIVE.remove(level);
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) ACTIVE.remove(level);
    }
    @SubscribeEvent public static void drops(BlockDropsEvent event) {
        if (event.getBlockEntity() instanceof IncenseEntity burner && burner.ashes() > 0) {
            Vec3 at = event.getPos().getCenter();
            event.getDrops().add(new ItemEntity((ServerLevel) event.getLevel(), at.x, at.y, at.z,
                    new ItemStack(ChineseFolklore.ASH.get(), burner.ashes())));
        }
    }
    static void soothe(ServerLevel level, IncenseEntity source) {
        Vec3 at = source.getBlockPos().getCenter();
        int r = source.radius() * 2;
        long now = level.getGameTime();
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(at, at).inflate(r))) {
            if (player.isSpectator() || !player.isAlive() || player.getType().is(EntityTypeTags.UNDEAD) || player.distanceToSqr(at) > r * r) continue;
            var data = player.getPersistentData();
            if (!player.hasEffect(CALM)) data.putLong(NEXT_HEAL, now + 80);
            player.addEffect(new MobEffectInstance(CALM, 30, 0, true, false, true));
            if (now >= data.getLong(NEXT_HEAL)) {
                player.heal(1);
                data.putLong(NEXT_HEAL, now + 80);
            }
        }
    }
    static final TagKey<EntityType<?>> WARD_TARGETS = TagKey.create(Registries.ENTITY_TYPE, ChineseFolklore.id("ward_targets"));
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel world && event.getEntity() instanceof PathfinderMob mob
                && !(mob instanceof CorpseKing) && (Sealing.zombie(mob) || mob instanceof WanderingGhost || mob.getType().is(WARD_TARGETS))
                && mob.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Avoid)) {
            mob.goalSelector.addGoal(0, new Avoid(mob, world));
        }
    }
    static int radius(BlockEntity source, PathfinderMob mob, long now) {
        if (mob instanceof CorpseKing || source.isRemoved() || Sealing.protectedTarget(mob)) return 0;
        if (source instanceof WallMirror.Mount mirror) return mirror.shinesOn(mob)?8:0;
        if (source instanceof IncenseEntity burner) return Sealing.zombie(mob) && burner.active(now) ? burner.radius() : 0;
        return mob.getType().is(WARD_TARGETS) ? 6 : 0;
    }
    static boolean illuminated(ServerLevel w,WanderingGhost ghost) {
        var chunks=ACTIVE.get(w);
        if (chunks==null) return false;
        int x=ghost.getBlockX(), z=ghost.getBlockZ();
        for (int cx=(x-8)>>4;cx<=(x+8)>>4;cx++) for (int cz=(z-8)>>4;cz<=(z+8)>>4;cz++) {
            var sources=chunks.get(ChunkPos.asLong(cx,cz));
            if (sources!=null) for (var source:sources) if (source instanceof WallMirror.Mount mirror && mirror.shinesOn(ghost)) {
                var owner=mirror.owner==null?null:w.getPlayerByUUID(mirror.owner);if(ghost.festivalBound() && owner!=null && !ghost.revealedFor(100))GhostFestival.revealed(ghost,owner);return true;
            }
        }
        return false;
    }
    static final class Avoid extends Goal {
        private final PathfinderMob mob;
        private final ServerLevel world;
        private BlockEntity source;
        private net.minecraft.core.BlockPos mounted;
        Avoid(PathfinderMob mob, ServerLevel world) {
            this.mob = mob;
            this.world = world;
            setFlags(EnumSet.of(Flag.MOVE));
        }
        @Override public boolean canUse() {
            mounted=DoorWards.wardSource(world,mob);
            if(mounted!=null) {source=null;return true;}
            var chunks = ACTIVE.get(world);
            if (chunks == null) return false;
            int x = mob.getBlockX(), z = mob.getBlockZ();
            for (int cx = (x - 9) >> 4; cx <= (x + 9) >> 4; cx++) {
                for (int cz = (z - 9) >> 4; cz <= (z + 9) >> 4; cz++) {
                    var sources = chunks.get(ChunkPos.asLong(cx, cz));
                    if (sources == null) continue;
                    for (var candidate : sources) {
                        int r = radius(candidate, mob, world.getGameTime());
                        if (r > 0 && mob.distanceToSqr(candidate.getBlockPos().getCenter()) <= r * r) {
                            source = candidate;
                            return true;
                        }
                    }
                }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            if(mounted!=null)return DoorWards.hasWard(world,mounted,mob) && mounted.closerToCenterThan(mob.position(),7.5);
            int r = radius(source, mob, world.getGameTime());
            return r > 0 && source.getBlockPos().closerToCenterThan(mob.position(), r + 1.5);
        }
        @Override public void start() { mob.getNavigation().stop(); flee(); }
        @Override public void tick() { if (mob.getNavigation().isDone() && mob.tickCount % 10 == 0) flee(); }
        private void flee() {
            Vec3 origin = (mounted!=null?mounted:source.getBlockPos()).getCenter();
            Vec3 away = DefaultRandomPos.getPosAway(mob, 10, 4, origin);
            if (away != null && away.distanceToSqr(origin) > mob.distanceToSqr(origin)) {
                mob.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            }
        }
        @Override public void stop() { source = null; mounted=null; mob.getNavigation().stop(); }
    }
}
