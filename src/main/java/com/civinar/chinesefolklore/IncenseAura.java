package com.civinar.chinesefolklore;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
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
    private static final Map<ServerLevel, Map<Long, Set<IncenseEntity>>> ACTIVE = new IdentityHashMap<>();

    static void track(ServerLevel level, IncenseEntity source) {
        ACTIVE.computeIfAbsent(level, k -> new HashMap<>()).computeIfAbsent(
                ChunkPos.asLong(source.getBlockPos()), k -> new HashSet<>()).add(source);
    }
    static void forget(IncenseEntity source) {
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
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel world && event.getEntity() instanceof Zombie z
                && z.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof AvoidIncense)) {
            z.goalSelector.addGoal(0, new AvoidIncense(z, world));
        }
    }
    private static final class AvoidIncense extends Goal {
        private final Zombie zombie;
        private final ServerLevel world;
        private IncenseEntity source;
        AvoidIncense(Zombie zombie, ServerLevel world) {
            this.zombie = zombie;
            this.world = world;
            setFlags(EnumSet.of(Flag.MOVE));
        }
        @Override public boolean canUse() {
            var chunks = ACTIVE.get(world);
            if (chunks == null) return false;
            int x = zombie.getBlockX(), z = zombie.getBlockZ();
            for (int cx = (x - 9) >> 4; cx <= (x + 9) >> 4; cx++) {
                for (int cz = (z - 9) >> 4; cz <= (z + 9) >> 4; cz++) {
                    var sources = chunks.get(ChunkPos.asLong(cx, cz));
                    if (sources == null) continue;
                    for (var candidate : sources) {
                        if (candidate.active(world.getGameTime()) && candidate.getBlockPos().closerToCenterThan(zombie.position(), candidate.radius() + .5)) {
                            source = candidate;
                            return true;
                        }
                    }
                }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return source.active(world.getGameTime()) && source.getBlockPos().closerToCenterThan(zombie.position(), source.radius() + 1.5);
        }
        @Override public void start() { zombie.getNavigation().stop(); flee(); }
        @Override public void tick() { if (zombie.getNavigation().isDone() && zombie.tickCount % 10 == 0) flee(); }
        private void flee() {
            Vec3 origin = source.getBlockPos().getCenter();
            Vec3 away = DefaultRandomPos.getPosAway(zombie, 10, 4, origin);
            if (away != null && away.distanceToSqr(origin) > zombie.distanceToSqr(origin)) {
                zombie.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            }
        }
        @Override public void stop() { source = null; zombie.getNavigation().stop(); }
    }
}
