package com.civinar.chinesefolklore;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class QingZombie extends Monster implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation HOP = RawAnimation.begin().thenLoop("hop");
    private static final RawAnimation STRIKE = RawAnimation.begin().thenPlay("strike");
    private static final RawAnimation BOUND = RawAnimation.begin().thenLoop("bound");
    private static final AttributeModifier DAY = new AttributeModifier(ChineseFolklore.id("daylight"), -.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);

    QingZombie(EntityType<? extends QingZombie> type, Level world) {
        super(type, world);
        moveControl = new Hopping(this);
    }
    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,40).add(Attributes.ATTACK_DAMAGE,6)
                .add(Attributes.ARMOR,4).add(Attributes.KNOCKBACK_RESISTANCE,.5).add(Attributes.FOLLOW_RANGE,24)
                .add(Attributes.MOVEMENT_SPEED,.23).add(Attributes.STEP_HEIGHT,1);
    }
    static boolean spawn(EntityType<QingZombie> type, ServerLevelAccessor world, MobSpawnType reason, BlockPos pos, RandomSource rng) {
        return world.getLevel().dimension() == Level.OVERWORLD && world.getLevel().isNight() && pos.getY() >= 50
                && world.getMaxLocalRawBrightness(pos) <= 7 && checkAnyLightMonsterSpawnRules(type,world,reason,pos,rng);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1,true));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.8));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override public boolean canUse() { return (summoned() || !level().isDay()) && super.canUse(); }
            @Override public boolean canContinueToUse() { return (summoned() || !level().isDay()) && super.canContinueToUse(); }
        });
    }
    private boolean summoned() { return getPersistentData().getBoolean(Escort.SUMMON); }
    @Override public void tick() {
        if (level() instanceof net.minecraft.server.level.ServerLevel w && getPersistentData().hasUUID(KingTrials.MASTER)
                && !KingTrials.get(w).validGuard(this)) { discard(); return; }
        super.tick();
    }
    @Override public boolean canUsePortal(boolean passengers) { return !summoned() && super.canUsePortal(passengers); }
    @Override protected void dropFromLootTable(DamageSource source,boolean recentlyHit) {
        if (!summoned()) super.dropFromLootTable(source,recentlyHit);
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (level().isDay()) {
            if (!speed.hasModifier(DAY.id())) speed.addTransientModifier(DAY);
        } else if (speed.hasModifier(DAY.id())) speed.removeModifier(DAY.id());
    }
    @Override public boolean isWithinMeleeAttackRange(LivingEntity living) { return distanceToSqr(living) <= 6.25; }
    @Override public boolean hurt(DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FIRE)) damage *= 1.5f;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) damage *= .5f;
        return super.hurt(source,damage);
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ZOMBIE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.ZOMBIE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ZOMBIE_DEATH; }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 2, state -> state.setAndContinue(
                Sealing.marked(this) && onGround() ? BOUND : swinging ? STRIKE : !onGround() ? HOP : IDLE)));
    }
    // Only launch from the ground so a blocked hop cannot climb a wall.
    private static final class Hopping extends MoveControl {
        Hopping(QingZombie mob) { super(mob); }
        @Override public void tick() {
            if (mob.hasEffect(Sealing.SEALED)) {
                operation = Operation.WAIT; mob.setSpeed(0); mob.setXxa(0); mob.setZza(0); return;
            }
            if (mob.isInWater() || mob.isInLava()) { super.tick(); return; }
            boolean wanted = hasWanted();
            // Consume each navigation command even in the air, so stopping a path
            // cannot leave an old command queued for the next landing.
            operation = Operation.WAIT;
            float speed = wanted ? (float)(mob.getAttributeValue(Attributes.MOVEMENT_SPEED)*speedModifier) : 0;
            // Navigation uses this speed for stuck and node-timeout detection.
            mob.setSpeed(speed);
            mob.setXxa(0);
            mob.setZza(0);
            if (!wanted || !mob.onGround() || speed <= MIN_SPEED) return;
            double x = wantedX - mob.getX(), z = wantedZ - mob.getZ(), distance = Math.hypot(x,z);
            if (distance < .08) return;
            mob.setYRot(rotlerp(mob.getYRot(), (float)Math.toDegrees(Mth.atan2(z,x))-90, 90));
            double launch = Math.min(distance*.19, speed*1.12);
            mob.setDeltaMovement(x/distance*launch, wantedY-mob.getY() > .6 ? .42 : .33, z/distance*launch);
            mob.hasImpulse = true;
        }
    }
}
