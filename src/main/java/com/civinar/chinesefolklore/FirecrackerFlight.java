package com.civinar.chinesefolklore;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A moving fuse, using collision-aware TNT-style movement. Contact never detonates it. */
final class FirecrackerFlight extends Entity implements ItemSupplier {
    int remaining=50;UUID owner;
    FirecrackerFlight(EntityType<? extends FirecrackerFlight> type,Level w) {super(type,w);}
    FirecrackerFlight(ServerLevel w,Player p) {
        this(Firecrackers.FLIGHT.get(),w);owner=p.getUUID();
        setPos(p.getX(),p.getEyeY()-.12,p.getZ());
        setDeltaMovement(p.getLookAngle().scale(.75).add(0,.12,0));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override public ItemStack getItem() {return new ItemStack(Firecrackers.ITEM.get());}
    @Override protected double getDefaultGravity() {return .04;}
    @Override public boolean canUsePortal(boolean passengers) {return false;}
    @Override public void tick() {
        super.tick();if(isRemoved())return;
        applyGravity();move(MoverType.SELF,getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(.98));
        if(onGround())setDeltaMovement(getDeltaMovement().multiply(.7,-.25,.7));
        if(level().isClientSide) {
            if(tickCount%2==0)level().addParticle(ParticleTypes.SMOKE,getX(),getY()+.1,getZ(),0,.015,0);
        } else if(--remaining<=0 && level() instanceof ServerLevel server) {
            Firecrackers.blast(server,position(),owner==null?null:server.getEntity(owner),this);discard();
        }
    }
    @Override protected void addAdditionalSaveData(CompoundTag n) {n.putInt("Version",1);n.putInt("Fuse",remaining);if(owner!=null)n.putUUID("Igniter",owner);}
    @Override protected void readAdditionalSaveData(CompoundTag n) {remaining=Math.clamp(n.getInt("Fuse"),1,50);owner=n.hasUUID("Igniter")?n.getUUID("Igniter"):null;}
}
