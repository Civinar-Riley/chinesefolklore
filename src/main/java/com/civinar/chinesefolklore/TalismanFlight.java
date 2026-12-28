package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class TalismanFlight extends ThrowableItemProjectile {
    private boolean recover;
    private int age;
    TalismanFlight(EntityType<? extends TalismanFlight> type, Level world) { super(type, world); }
    TalismanFlight(Level world, Player player, ItemStack stack) {
        super(FLIGHT.get(), player, world);
        setItem(stack);
        recover = !player.hasInfiniteMaterials();
    }
    @Override protected Item getDefaultItem() { return SEAL.get(); }
    @Override protected double getDefaultGravity() { return .009; }
    @Override protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && (getItem().is(BLAST.get()) ? e instanceof LivingEntity : e instanceof CorpseKing || Sealing.eligible(e));
    }
    @Override public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide) {
            if (tickCount % 3 == 0) level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 0, 0, 0);
        } else if (++age >= 25) resolve(null, position());
    }
    @Override protected void onHit(HitResult hit) {
        if (!level().isClientSide) resolve(hit instanceof EntityHitResult entity ? entity.getEntity() : null, hit.getLocation());
    }
    void resolve(Entity target, Vec3 pos) {
        if (isRemoved() || !(level() instanceof ServerLevel world)) return;
        setPos(pos);
        if (getItem().is(BLAST.get())) detonate(world, pos);
        else if (!(target instanceof LivingEntity living && Sealing.bind(living,getOwner() instanceof Player p?p:null)) && recover) spawnAtLocation(getItem().copyWithCount(1));
        discard();
    }
    private void detonate(ServerLevel world, Vec3 at) {
        world.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .8f, 1.1f);
        world.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 20, .5, .4, .5, .09);
        world.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 12, .45, .45, .45, .06);
        world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), at.x, at.y, at.z, 14, .4, .4, .4, .1);
        var caster = getOwner();
        var source = damageSources().explosion(this, caster);
        for (var mob : world.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(3.5))) {
            if (mob == caster || mob.isSpectator() || mob.distanceToSqr(at) > 12.25 || !mob.isAlive()) continue;
            if (mob instanceof TamableAnimal pet && pet.isTame() && caster != null && caster.getUUID().equals(pet.getOwnerUUID())) continue;
            if (mob instanceof Player other && caster instanceof Player player && !player.canHarmPlayer(other)) continue;
            boolean zombie = Sealing.zombie(mob);
            if (mob.hurt(source, zombie ? 9 : 6)) {
                mob.knockback(.65, at.x - mob.getX(), at.z - mob.getZ());
                if (zombie) mob.addEffect(new MobEffectInstance(Sealing.FEAR, 60));
            }
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag data) {
        super.addAdditionalSaveData(data);
        data.putBoolean("Recover", recover); data.putInt("FlightTicks", age);
    }
    @Override public void readAdditionalSaveData(CompoundTag data) {
        super.readAdditionalSaveData(data);
        recover = data.getBoolean("Recover"); age = data.getInt("FlightTicks");
    }
}
