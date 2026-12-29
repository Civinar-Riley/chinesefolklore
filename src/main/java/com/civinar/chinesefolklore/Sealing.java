package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = ID)
public final class Sealing {
    static final TagKey<EntityType<?>> ZOMBIES = TagKey.create(Registries.ENTITY_TYPE, id("zombie_like"));
    static final TagKey<EntityType<?>> SEALABLE = TagKey.create(Registries.ENTITY_TYPE, id("sealable"));
    static final DeferredHolder<MobEffect, MobEffect> SEALED = IncenseAura.EFFECTS.register("sealed", Binding::new);
    static final DeferredHolder<MobEffect, MobEffect> FEAR = IncenseAura.EFFECTS.register("fear", () ->
            new MobEffect(MobEffectCategory.HARMFUL, 0xd8752d) {}.addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    id("fear"), -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    static void register() { /* Load these effect registrations before the registry event. */ }
    static boolean zombie(Entity e) { return e.getType().is(ZOMBIES); }
    static boolean protectedTarget(LivingEntity e) {
        return e instanceof WanderingGhost ghost && ghost.inRitual() || Escort.controlled(e) || e.hasEffect(SEALED) || e instanceof ZombieVillager villager && villager.isConverting();
    }
    static boolean eligible(Entity e) { return e instanceof Mob && e.isAlive() && e.getType().is(SEALABLE); }
    static boolean bind(LivingEntity target) { return bind(target,null); }
    static boolean bind(LivingEntity target,net.minecraft.world.entity.player.Player caster) {
        if (target instanceof CorpseKing king) return king.bind(caster);
        if (!eligible(target) || Escort.controlled(target)) return false;
        double bonus = caster != null && Garments.YELLOW.full(caster) ? 1.25 : 1;
        int ticks = (int)Math.round(400 * (target instanceof QingZombie ? QING_SEAL_RATE : SEAL_RATE).get() * bonus);
        if (!target.addEffect(new MobEffectInstance(SEALED, ticks, 0, false, false, true)) && !target.hasEffect(SEALED)) return false;
        stop((Mob)target);
        target.level().playSound(null, target.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .75f);
        return true;
    }
    // Tracking clients receive movement modifiers even for mobs whose effects are server-only.
    static boolean marked(LivingEntity mob) {
        var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && (speed.hasModifier(id("sealed")) || speed.hasModifier(id("escort")));
    }
    static void stop(Mob mob) {
        if (mob.getTarget() != null) mob.setTarget(null);
        mob.getNavigation().stop();
        mob.setJumping(false);
        mob.setXxa(0); mob.setYya(0); mob.setZza(0);
        mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
    }
    private static class Binding extends MobEffect {
        Binding() {
            super(MobEffectCategory.HARMFUL, 0xf8c54a);
            addAttributeModifier(Attributes.MOVEMENT_SPEED, id("sealed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            addAttributeModifier(Attributes.JUMP_STRENGTH, id("sealed_jump"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        @Override public boolean shouldApplyEffectTickThisTick(int ticks, int amp) { return true; }
        @Override public boolean applyEffectTick(LivingEntity target, int amp) {
            if (target instanceof Mob mob && target.level() instanceof ServerLevel world) {
                stop(mob);
                if (target.tickCount % 12 == 0) world.sendParticles(ParticleTypes.WAX_ON, target.getX(), target.getY(.38), target.getZ(), 2, .33, .25, .33, .01);
            }
            return true;
        }
    }
    // A temporary high-priority goal leaves NoAI, pre-existing goals and their control flags untouched.
    private static class Still extends Goal {
        final Mob mob;
        Still(Mob mob) { this.mob = mob; setFlags(EnumSet.allOf(Flag.class)); }
        @Override public boolean canUse() { return mob.hasEffect(SEALED); }
        @Override public void start() { Sealing.stop(mob); }
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob mob && eligible(mob)
                && mob.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Still)) {
            mob.goalSelector.addGoal(-1, new Still(mob));
            mob.goalSelector.addGoal(-2, new Escort.March(mob));
        }
    }
    @SubscribeEvent public static void target(LivingChangeTargetEvent e) {
        var next = e.getNewAboutToBeSetTarget();
        if (next != null && (Escort.controlled(e.getEntity()) || e.getEntity().hasEffect(SEALED) || (e.getEntity() instanceof BlackDog || e.getEntity() instanceof Taoist) && protectedTarget(next))) e.setCanceled(true);
    }
    @SubscribeEvent public static void hurt(LivingIncomingDamageEvent e) {
        if (e.getSource().getEntity() instanceof Mob mob && (Escort.controlled(mob) || mob.hasEffect(SEALED)
                || (mob instanceof BlackDog || mob instanceof Taoist) && protectedTarget(e.getEntity()))) e.setCanceled(true);
    }
    @SubscribeEvent public static void peel(MobEffectEvent.Expired e) {
        var target = e.getEntity();
        if (e.getEffectInstance() != null && e.getEffectInstance().is(SEALED) && target.level() instanceof ServerLevel world)
            world.sendParticles(ParticleTypes.FALLING_HONEY, target.getX(), target.getEyeY(), target.getZ(), 5, .22, .08, .22, .01);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract e) {
        var player = e.getEntity();
        var held = e.getItemStack();
        if (player.isSpectator()) return;
        if (held.is(SEAL.get())) {
            if (!e.getLevel().isClientSide) {
                if (e.getTarget() instanceof LivingEntity living && bind(living,player)) held.consume(1, player);
                else player.displayClientMessage(msg("invalid"), true);
            }
        } else if (held.is(BLAST.get())) {
            if (!e.getLevel().isClientSide) BLAST.get().use(e.getLevel(), player, e.getHand());
        } else if (held.isEmpty() && player.isShiftKeyDown() && e.getTarget() instanceof Mob mob && marked(mob) && !Escort.controlled(mob)) {
            if (!e.getLevel().isClientSide) Escort.peel(mob);
        } else return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
    }
}
