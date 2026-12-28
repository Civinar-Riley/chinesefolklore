package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.IncenseBlock.*;
import java.util.Arrays;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The first burning slots are ordered by expiry. Unlit sticks follow them. */
final class IncenseEntity extends BlockEntity {
    static final int LIFETIME = 600 * 20;
    private final int capacity;
    private final long[] deadlines;
    private int count;
    private int ash;
    private int burning;
    private long nextSmoke;

    IncenseEntity(BlockPos pos, BlockState state) {
        super(ChineseFolklore.BURNER.get(), pos, state);
        capacity = ((IncenseBlock) state.getBlock()).capacity;
        deadlines = new long[Math.max(1, capacity)];
        count = capacity == 0 ? 1 : 0;
    }
    int ashes() { return ash; }
    int radius() { return capacity == 0 ? 4 : capacity * 2; }
    boolean active(long now) { return !isRemoved() && burning > 0 && deadlines[burning - 1] > now; }

    String addAsh() {
        if (ash >= capacity) return "ash_full";
        ash++;
        sync();
        return null;
    }
    String insert() {
        if (ash == 0) return "need_ash";
        if (count >= capacity) return "sticks_full";
        count++;
        sync();
        return null;
    }
    boolean ignite(ServerLevel world) {
        if (count == burning) return false;
        if (burning == 0) nextSmoke = world.getGameTime() + smokeInterval();
        Arrays.fill(deadlines, burning, count, world.getGameTime() + LIFETIME);
        burning = count;
        sync();
        IncenseAura.track(world, this);
        schedule(world);
        return true;
    }
    int available(ServerLevel world) {
        return available(world, false);
    }
    int available(ServerLevel world, boolean allowSingle) {
        if (isRemoved() || (capacity == 0 ? !allowSingle : ash == 0)) return 0;
        settle(world);
        return burning;
    }
    // Ritual sticks are consumed oldest first. The rest retain their original expiry.
    boolean spend(ServerLevel world, int amount) {
        return spend(world, amount, false, () -> true);
    }
    boolean spend(ServerLevel world, int amount, boolean allowSingle, java.util.function.BooleanSupplier payment) {
        if (amount <= 0 || available(world, allowSingle) < amount || !payment.getAsBoolean()) return false;
        burning -= amount;
        count -= amount;
        System.arraycopy(deadlines, amount, deadlines, 0, burning);
        if (burning == 0) IncenseAura.forget(this);
        if (capacity == 0) world.removeBlock(worldPosition, false);
        else sync();
        return true;
    }
    private int smokeInterval() { return capacity == 0 ? 80 : 60; }
    private void sync() {
        setChanged();
        if (level == null || isRemoved()) return;
        BlockState state = getBlockState();
        BlockState updated = state.setValue(STICKS, count).setValue(BURNING, burning).setValue(ASH_LAYER, ash > 0);
        if (state != updated) level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
    }
    void settle(ServerLevel world) {
        int expired = 0;
        while (expired < burning && deadlines[expired] <= world.getGameTime()) expired++;
        if (expired == 0) return;
        burning -= expired;
        count -= expired;
        System.arraycopy(deadlines, expired, deadlines, 0, burning);
        if (burning == 0) IncenseAura.forget(this);
        if (capacity == 0) {
            world.removeBlock(worldPosition, false);
            Block.popResource(world, worldPosition, new ItemStack(ChineseFolklore.ASH.get()));
            return;
        }
        ash = Math.min(capacity, ash + expired);
        sync();
    }
    private void schedule(ServerLevel world) {
        if (burning > 0) world.scheduleTick(worldPosition, getBlockState().getBlock(),
                (int) Math.clamp(deadlines[0] - world.getGameTime(), 1, 20));
    }
    void pulse(ServerLevel world) {
        settle(world);
        if (burning == 0) return;
        IncenseAura.soothe(world, this);
        if (world.getGameTime() >= nextSmoke) {
            world.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + .5, worldPosition.getY() + (capacity == 0 ? .7 : 1.28),
                    worldPosition.getZ() + .5, 1, .02, .025, .02, .005);
            nextSmoke = world.getGameTime() + smokeInterval();
        }
        schedule(world);
    }
    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel world && burning > 0) {
            settle(world);
            if (burning > 0) {
                IncenseAura.track(world, this);
                nextSmoke = world.getGameTime() + smokeInterval();
                schedule(world);
            }
        }
    }
    @Override public void setRemoved() { IncenseAura.forget(this); super.setRemoved(); }
    @Override public void onChunkUnloaded() { IncenseAura.forget(this); super.onChunkUnloaded(); }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Version", 1);
        tag.putInt("Ash", ash);
        tag.putInt("Count", count);
        tag.putLongArray("Expires", Arrays.copyOf(deadlines, burning));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ash = Math.clamp(tag.getInt("Ash"), 0, capacity);
        count = capacity == 0 ? 1 : Math.clamp(tag.getInt("Count"), 0, capacity);
        long[] times = tag.getLongArray("Expires");
        burning = Math.min(count, times.length);
        System.arraycopy(times, 0, deadlines, 0, burning);
    }
}
