package com.civinar.chinesefolklore;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

abstract class EconomyMenu extends AbstractContainerMenu {
    final Container contents;
    EconomyMenu(MenuType<?> type, int id, Container contents) {
        super(type, id);
        this.contents = contents;
    }
    void addStorage(int index, int x, int y) {
        addSlot(new Slot(contents, index, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return accepts(getContainerSlot(), stack); }
        });
    }
    void addInventory(Inventory inv, int y) {
        for (int i = 0; i < 36; i++) {
            int index = (i + 9) % 36;
            addSlot(new Slot(inv, index, 14 + (i % 9) * 18, y + (i / 9) * 18 + (i >= 27 ? 4 : 0)) {
                @Override public boolean mayPlace(ItemStack stack) { return !locked(getContainerSlot()); }
                @Override public boolean mayPickup(Player p) { return !locked(getContainerSlot()); }
            });
        }
    }
    boolean locked(int slot) { return false; }
    abstract boolean accepts(int slot, ItemStack stack);
    abstract boolean insert(ItemStack stack);
    @Override public boolean stillValid(Player p) { return contents.stillValid(p); }
    @Override public ItemStack quickMoveStack(Player p, int index) {
        if (!stillValid(p) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot from = slots.get(index);
        if (!from.hasItem() || !from.mayPickup(p)) return ItemStack.EMPTY;
        ItemStack stack = from.getItem(), before = stack.copy();
        int n = contents.getContainerSize();
        if (!(index < n ? moveItemStackTo(stack, n, slots.size(), true) : insert(stack))) return ItemStack.EMPTY;
        if (stack.isEmpty()) from.setByPlayer(ItemStack.EMPTY);
        else from.setChanged();
        from.onTake(p, stack);
        return before;
    }
}
