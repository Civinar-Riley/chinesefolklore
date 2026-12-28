package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Economy.*;
import static com.civinar.chinesefolklore.Fuzhou.COIN;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class Mint extends BaseContainerBlockEntity implements WorldlyContainer {
    static final int COPPER = 0, FUEL = 1, DIE = 2, OUTPUT = 3;
    private static final int[] TOP = {COPPER}, SIDE = {FUEL}, BOTTOM = {OUTPUT};
    private static final int HEAT_PER_BATCH = 200; // furnace fuel units, independent of the configured duration
    private NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    private int heat, capacity, elapsed, duration, coins;
    private boolean check = true, running;
    final ContainerData progress = new ContainerData() {
        public int getCount() { return 4; }
        public void set(int key, int value) {}
        public int get(int key) {
            return switch (key) {
                case 0 -> elapsed;
                case 1 -> elapsed > 0 ? duration : MINT_SECONDS.get() * 20;
                case 2 -> capacity == 0 ? 0 : (int)Math.ceil(100.0 * heat / capacity);
                case 3 -> elapsed > 0 ? coins : MINT_YIELD.get();
                default -> 0;
            };
        }
    };
    Mint(BlockPos pos, BlockState state) { super(FURNACE.get(), pos, state); }
    @Override protected Component getDefaultName() { return MINT.get().getName(); }
    @Override protected AbstractContainerMenu createMenu(int n, Inventory inv) { return new MintMenu(n, inv, this, progress); }
    @Override public int getContainerSize() { return 4; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> list) { items = list; check = true; }
    @Override public int[] getSlotsForFace(Direction dir) { return dir == Direction.UP ? TOP : dir == Direction.DOWN ? BOTTOM : SIDE; }
    static boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case COPPER -> stack.is(Items.COPPER_INGOT);
            case FUEL -> stack.getBurnTime(RecipeType.SMELTING) > 0;
            case DIE -> stack.is(MOLD.get()) && stack.getDamageValue() < stack.getMaxDamage();
            default -> false;
        };
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return accepts(slot, stack); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return dir != null && slot == getSlotsForFace(dir)[0] && accepts(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return dir == Direction.DOWN && slot == OUTPUT && stack.is(COIN.get());
    }
    @Override public void setChanged() { check = true; super.setChanged(); }
    @Override public void clearContent() { super.clearContent(); setChanged(); }
    @Override public ItemStack removeItemNoUpdate(int slot) { check = true; return super.removeItemNoUpdate(slot); }
    private boolean ready() {
        ItemStack out = getItem(OUTPUT);
        return accepts(COPPER, getItem(COPPER)) && accepts(DIE, getItem(DIE)) &&
                (out.isEmpty() || (ItemStack.isSameItemSameComponents(out, new ItemStack(COIN.get()))
                        && out.getCount() + coins <= out.getMaxStackSize()));
    }
    private boolean refuel() {
        ItemStack fuel = getItem(FUEL);
        int burn = fuel.getBurnTime(RecipeType.SMELTING);
        if (burn <= 0) return false;
        ItemStack left = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        if (fuel.isEmpty()) items.set(FUEL, left);
        else if (!left.isEmpty()) Containers.dropItemStack(level, worldPosition.getX()+.5, worldPosition.getY()+1, worldPosition.getZ()+.5, left);
        heat += burn;
        capacity = heat;
        return true;
    }
    private void light(boolean active) {
        running = active;
        if (getBlockState().getValue(LIT) != active) level.setBlock(worldPosition, getBlockState().setValue(LIT, active), 3);
    }
    void tick() {
        if (!running && !check && (elapsed > 0 || coins == MINT_YIELD.get())) return;
        if (check || !running || elapsed == 0) {
            check = false;
            if (elapsed == 0) {
                coins = MINT_YIELD.get();
                duration = MINT_SECONDS.get() * 20;
            }
            if (!ready()) { light(false); return; }
        }
        // Integer differences spend exactly 200 units even for non-divisible tick counts.
        int cost = (elapsed + 1) * HEAT_PER_BATCH / duration - elapsed * HEAT_PER_BATCH / duration;
        if (heat < Math.max(1, cost) && !refuel()) { light(false); return; }
        if (!running) light(true);
        heat -= cost;
        elapsed++;
        level.blockEntityChanged(worldPosition);
        if (elapsed < duration) return;
        // Mutate all three slots on the server thread before notifying either viewers or hoppers.
        if (!ready()) { elapsed--; heat += cost; light(false); return; }
        getItem(COPPER).shrink(1);
        ItemStack mold = getItem(DIE);
        mold.setDamageValue(mold.getDamageValue() + 1);
        if (mold.getDamageValue() >= mold.getMaxDamage()) items.set(DIE, ItemStack.EMPTY);
        if (getItem(OUTPUT).isEmpty()) items.set(OUTPUT, new ItemStack(COIN.get(), coins));
        else getItem(OUTPUT).grow(coins);
        elapsed = 0;
        setChanged();
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        ContainerHelper.saveAllItems(tag, items, lookup);
        tag.putInt("Version", 1);
        tag.putInt("Heat", heat); tag.putInt("Capacity", capacity);
        tag.putInt("Elapsed", elapsed); tag.putInt("Duration", duration); tag.putInt("Coins", coins);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        items.clear(); ContainerHelper.loadAllItems(tag, items, lookup);
        heat = Math.max(0, tag.getInt("Heat")); capacity = Math.max(heat, tag.getInt("Capacity"));
        duration = Math.clamp(tag.getInt("Duration"), 20, 1200);
        elapsed = Math.clamp(tag.getInt("Elapsed"), 0, duration-1);
        coins = Math.clamp(tag.getInt("Coins"), 1, 64);
        check = true; running = false;
    }
}
