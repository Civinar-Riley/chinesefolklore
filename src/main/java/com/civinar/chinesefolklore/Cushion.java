package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.registries.DeferredBlock;

final class Cushion extends Block {
    static final DeferredBlock<Cushion> MAT=block("rush_cushion",Cushion::new);
    static final Supplier<EntityType<Seat>> SEAT=Fuzhou.TYPES.register("cushion_seat", () ->
            EntityType.Builder.of(Seat::new,MobCategory.MISC).sized(.2f,.1f).noSave().noSummon()
                    .clientTrackingRange(6).build(id("cushion_seat").toString()));
    static void register() {}
    Cushion() { super(Properties.ofFullCopy(Blocks.YELLOW_WOOL).noOcclusion()); }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter w,BlockPos pos,CollisionContext c) {
        return box(1,0,1,15,4,15);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level w,BlockPos pos,Player p,BlockHitResult hit) {
        if (p.isSpectator() || p.isPassenger() || !w.mayInteract(p,pos) || !w.getBlockState(pos.above()).isAir()
                || !w.getEntitiesOfClass(Seat.class,new AABB(pos)).isEmpty()) return InteractionResult.FAIL;
        if (!w.isClientSide) {
            var seat=new Seat(SEAT.get(),w);
            seat.setPos(pos.getX()+.5,pos.getY()+.25,pos.getZ()+.5);
            if (!w.addFreshEntity(seat) || !p.startRiding(seat)) { seat.discard(); return InteractionResult.FAIL; }
        }
        return InteractionResult.sidedSuccess(w.isClientSide);
    }
    static class Seat extends Entity {
        Seat(EntityType<? extends Seat> type,Level level) { super(type,level); noPhysics=true; }
        @Override public void tick() {
            super.tick();
            if (!level().isClientSide && (!isVehicle() || !level().getBlockState(blockPosition()).is(MAT.get()))) discard();
        }
        @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
        @Override protected void readAdditionalSaveData(CompoundTag t) {}
        @Override protected void addAdditionalSaveData(CompoundTag t) {}
    }
}
