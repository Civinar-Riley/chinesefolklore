package com.civinar.chinesefolklore;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class BlackDog extends Wolf {
    BlackDog(EntityType<? extends Wolf> type, Level world) { super(type, world); }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 12);
    }
    @Override protected void applyTamingSideEffects() { if (isTame()) setHealth(getMaxHealth()); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1, 10, 2));
        goalSelector.addGoal(5, new BreedGoal(this, 1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, true, Sealing::zombie));
    }
    @Override public boolean canAttack(LivingEntity target) {
        return !isOrderedToSit() && !Sealing.protectedTarget(target) && super.canAttack(target);
    }
    @Override public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity living && !canAttack(living)) return false;
        return Sealing.zombie(target) ? target.hurt(damageSources().mobAttack(this), 6) : super.doHurtTarget(target);
    }
    @Override public boolean canMate(Animal other) { return other instanceof BlackDog && super.canMate(other); }
    @Override public BlackDog getBreedOffspring(ServerLevel level, AgeableMob other) {
        BlackDog pup = Fuzhou.DOG.get().create(level);
        if (pup != null && isTame()) {
            pup.setOwnerUUID(getOwnerUUID());
            pup.setTame(true, true);
        }
        return pup;
    }
}
