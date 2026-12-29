package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

final class Crocodile extends PathfinderMob {
    static final ResourceKey<DamageType> BITE = ResourceKey.create(Registries.DAMAGE_TYPE, id("crocodile_bite"));
    private long nextBite;
    private int ashore;

    Crocodile(EntityType<? extends Crocodile> type, Level level) {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 65, 18, 1, .5f, false);
        setPathfindingMalus(PathType.WATER, 0);
    }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 2)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 10)
                .add(Attributes.STEP_HEIGHT, 1);
    }
    static boolean spawn(EntityType<Crocodile> type, ServerLevelAccessor world, MobSpawnType reason, BlockPos pos, RandomSource rng) {
        if (world.getFluidState(pos.above()).is(FluidTags.WATER)) return false;
        if (world.getFluidState(pos).is(FluidTags.WATER) || world.getFluidState(pos.below()).is(FluidTags.WATER)) return true;
        if (!SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(world, pos, type)) return false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 0, 3))) {
            if (world.hasChunkAt(p) && world.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }
    @Override public boolean checkSpawnObstruction(LevelReader level) { return level.isUnobstructed(this); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected PathNavigation createNavigation(Level level) { return new AmphibiousPathNavigation(this, level); }
    @Override public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(.1f, input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.9));
            if (horizontalCollision && !getNavigation().isDone()) setDeltaMovement(getDeltaMovement().add(0, .09, 0));
        } else super.travel(input);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true) {
            @Override protected boolean canPerformAttack(LivingEntity target) { return readyToBite(target); }
        });
        // SmoothSwimmingMoveControl needs a real path, not just a single move-control hint.
        goalSelector.addGoal(2, new MoveToBlockGoal(this, 1, 10, 2) {
            @Override public boolean canUse() { return ashore > 1200 && getTarget() == null && super.canUse(); }
            @Override public boolean canContinueToUse() {
                return !isInWater() && getTarget() == null && tryTicks < 160 && super.canContinueToUse();
            }
            @Override protected BlockPos getMoveToTarget() { return blockPos; }
            @Override protected void moveMobToBlock() {
                getNavigation().moveTo(blockPos.getX()+.5, blockPos.getY(), blockPos.getZ()+.5, speedModifier);
            }
            @Override protected boolean isValidTarget(LevelReader level, BlockPos pos) {
                // A wide reptile may stop one path node short. Aim into the water, clear of the lip.
                if (!level.hasChunkAt(pos) || !level.getFluidState(pos).is(FluidTags.WATER)
                        || !level.getBlockState(pos.above()).isAir()) return false;
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var edge = pos.relative(side);
                    if (!level.hasChunkAt(edge) || !level.getFluidState(edge).is(FluidTags.WATER)) return false;
                }
                return true;
            }
        });
        goalSelector.addGoal(3, new RandomStrollGoal(this, .85, 80));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::prey));
    }
    boolean prey(LivingEntity target) {
        if (ashore > 1200 || distanceToSqr(target) > (isInWater() ? 100 : 64)) return false;
        if (target instanceof Player p) return !p.isCreative() && !p.isSpectator() && level().getDifficulty() != Difficulty.PEACEFUL
                && Garments.CROCODILE.count(p) < 2;
        if (target instanceof TamableAnimal pet && pet.isTame()) {
            return !(pet.getOwner() instanceof Player owner && owner.isAlive() && owner.distanceToSqr(pet) <= 64
                    && Garments.CROCODILE.full(owner));
        }
        return target instanceof Deer;
    }
    @Override public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && (target == getLastHurtByMob() || prey(target));
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        ashore = isInWater() ? 0 : Math.min(1201, ashore + 1);
        if (getTarget() != null && !canAttack(getTarget())) {
            setTarget(null);
            navigation.stop();
        }
    }
    private boolean readyToBite(LivingEntity victim) {
        return level().getGameTime() >= nextBite && distanceToSqr(victim) <= 6.25 && canAttack(victim) && hasLineOfSight(victim);
    }
    @Override public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity victim) || level().isClientSide || !readyToBite(victim)) return false;
        float damage = switch (level().getDifficulty()) {
            case EASY -> 3;
            case HARD -> 7;
            default -> 5;
        };
        nextBite = level().getGameTime() + 40;
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.GENERIC_EAT, .65f, .58f);
        Vec3 before = victim.getDeltaMovement();
        if (!victim.hurt(damageSources().source(BITE, this), damage)) return false;
        setLastHurtMob(victim);
        if (victim.isAlive() && !victim.isPassenger()) {
            // Replace the usual knockback with a collision-checked pull. Never tunnel through a wall.
            Vec3 toward = position().subtract(victim.position()).multiply(1, 0, 1);
            victim.setDeltaMovement(before);
            victim.move(MoverType.SELF, toward.lengthSqr() > 1 ? toward.normalize() : toward);
            if (victim instanceof ServerPlayer p && p.connection != null)
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        }
        return true;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Ashore", ashore);
        tag.putLong("NextBite", nextBite);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ashore = tag.getInt("Ashore");
        nextBite = tag.getLong("NextBite");
    }
}
