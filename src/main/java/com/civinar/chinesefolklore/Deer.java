package com.civinar.chinesefolklore;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;

final class Deer extends Animal implements IShearable {
    private static final EntityDataAccessor<Boolean> MALE = SynchedEntityData.defineId(Deer.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CLIPPED = SynchedEntityData.defineId(Deer.class, EntityDataSerializers.BOOLEAN);
    static final long REGROW = 3 * 24000L;
    private long regrowAt;

    Deer(EntityType<? extends Deer> type, Level level) {
        super(type, level);
        if (!level.isClientSide) entityData.set(MALE, random.nextBoolean());
    }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, .27);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MALE, false);
        builder.define(CLIPPED, false);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.55));
        goalSelector.addGoal(2, new BreedGoal(this, 1));
        goalSelector.addGoal(3, new TemptGoal(this, 1.15, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }
    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.WHEAT) || stack.is(Items.CARROT); }
    @Override public Deer getBreedOffspring(ServerLevel level, AgeableMob other) { return Wildlife.DEER.get().create(level); }
    boolean isStag() { return entityData.get(MALE); }
    boolean hasVelvet() { return !isBaby() && isStag() && !entityData.get(CLIPPED); }
    @Override public boolean isShearable(Player player, ItemStack tool, Level level, BlockPos pos) {
        return isAlive() && hasVelvet() && (player == null || !player.isSpectator());
    }
    @Override public List<ItemStack> onSheared(Player player, ItemStack tool, Level level, BlockPos pos) {
        if (level.isClientSide || !isShearable(player, tool, level, pos)) return List.of();
        regrowAt = level.getGameTime() + REGROW;
        entityData.set(CLIPPED, true);
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, .9f, 1.15f);
        return List.of(new ItemStack(Wildlife.VELVET.get()));
    }
    @Override public void tick() {
        super.tick();
        if (regrowAt != 0 && level().getGameTime() >= regrowAt) {
            regrowAt = 0;
            entityData.set(CLIPPED, false);
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Stag", isStag());
        tag.putLong("VelvetRegrowth", regrowAt);
        // The entity loot table reads the derived flag, never a player-supplied override.
        tag.putBoolean("HasVelvet", hasVelvet());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Stag")) entityData.set(MALE, tag.getBoolean("Stag"));
        regrowAt = isStag() ? tag.getLong("VelvetRegrowth") : 0;
        if (regrowAt <= level().getGameTime()) regrowAt = 0;
        entityData.set(CLIPPED, regrowAt != 0);
    }
}
