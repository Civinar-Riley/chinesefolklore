package com.civinar.chinesefolklore;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class BlackDog extends Wolf {
    private static final int HOME = 16, WATCH = 12;
    private BlockPos home;
    private long nextWarning;

    BlackDog(EntityType<? extends Wolf> type, Level world) { super(type, world); }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, WATCH);
    }
    @Override protected void applyTamingSideEffects() { if (isTame()) setHealth(getMaxHealth()); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        // A guard must keep working while its owner is offline or in another dimension.
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this) {
            @Override public boolean canUse() { return home == null && super.canUse(); }
        });
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 1.2));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1, 10, 2) {
            @Override public boolean canUse() { return home == null && super.canUse(); }
            @Override public boolean canContinueToUse() { return home == null && super.canContinueToUse(); }
        });
        goalSelector.addGoal(6, new BreedGoal(this, 1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, true, Sealing::zombie));
    }
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isOwnedBy(player)) return super.mobInteract(player, hand);
        if (!stack.isEmpty()) {
            // The vanilla wolf toggles sitting even for unrelated held items.
            if (!isFood(stack) && !(stack.getItem() instanceof DyeItem) && !stack.is(Items.WOLF_ARMOR)
                    && !stack.is(Items.ARMADILLO_SCUTE) && !stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHEARS_REMOVE_ARMOR))
                return InteractionResult.PASS;
            boolean sitting = isOrderedToSit();
            InteractionResult result = super.mobInteract(player, hand);
            if (sitting != isOrderedToSit()) setOrderedToSit(sitting);
            return result;
        }
        if (!level().isClientSide) {
            boolean guard = player.isShiftKeyDown() && home == null;
            boolean sit = !player.isShiftKeyDown() && !isOrderedToSit();
            setHome(guard ? blockPosition() : null);
            setOrderedToSit(sit);
            setInSittingPose(sit);
            setJumping(false);
            setTarget(null);
            navigation.stop();
            player.displayClientMessage(Fuzhou.msg(guard ? "dog_guard" : sit ? "dog_sit" : "dog_follow"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    private void setHome(BlockPos pos) {
        home = pos;
        if (home == null) clearRestriction();
        else restrictTo(home, HOME);
    }
    boolean guarding() { return home != null; }
    @Override public boolean isWithinRestriction(BlockPos pos) {
        return home != null && !isLeashed() ? home.distSqr(pos) <= HOME * HOME : super.isWithinRestriction(pos);
    }
    @Override public boolean shouldTryTeleportToOwner() { return home == null && super.shouldTryTeleportToOwner(); }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("GuardPost", home.asLong());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHome(isTame() && !isOrderedToSit() && tag.contains("GuardPost") ? BlockPos.of(tag.getLong("GuardPost")) : null);
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (home != null && !isLeashed() && !hasRestriction()) restrictTo(home, HOME);
        if (getTarget() != null && !canAttack(getTarget())) {
            setTarget(null);
            navigation.stop();
        }
        long now = level().getGameTime();
        if (isTame() && now >= nextWarning && (now + getId()) % 40 == 0 && detectsSpirit()) {
            playSound(SoundEvents.WOLF_GROWL, .65f, .84f);
            nextWarning = now + 200;
        }
    }
    boolean detectsSpirit() {
        return !level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(WATCH), mob ->
                (mob instanceof PaperDoll doll && !doll.fighting() || mob instanceof WanderingGhost ghost && ghost.isInvisible() && !ghost.inRitual())
                && mob.isAlive() && distanceToSqr(mob) <= WATCH * WATCH).isEmpty();
    }
    @Override public boolean canAttack(LivingEntity target) {
        return !isOrderedToSit() && !Sealing.protectedTarget(target)
                && (home == null || home.distSqr(target.blockPosition()) <= HOME * HOME && isWithinRestriction())
                && super.canAttack(target);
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
