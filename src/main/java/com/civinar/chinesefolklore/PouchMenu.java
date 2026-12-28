package com.civinar.chinesefolklore;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

final class PouchMenu extends EconomyMenu {
    final ItemStack pouch;
    private final DataSlot source = DataSlot.standalone();
    PouchMenu(int id, Inventory inv) { this(id, inv, ItemStack.EMPTY, -1); }
    PouchMenu(int id, Inventory inv, ItemStack stack, int index) {
        super(Economy.POUCH_MENU.get(), id, stack.isEmpty() ? new SimpleContainer(9) : CoinPouch.read(inv.player, stack));
        pouch = stack;
        source.set(index);
        addDataSlot(source);
        for (int i = 0; i < 9; i++) addStorage(i, 14 + 18 * i, 37);
        addInventory(inv, 80);
    }
    @Override boolean accepts(int slot, ItemStack stack) { return stack.is(Fuzhou.COIN.get()); }
    @Override boolean insert(ItemStack stack) { return accepts(0, stack) && moveItemStackTo(stack, 0, 9, false); }
    @Override boolean locked(int slot) { return slot == source.get(); }
    @Override public boolean stillValid(Player p) {
        if (p.level().isClientSide) return true;
        return p.isAlive() && !p.isSpectator() && pouch.is(Economy.POUCH.get()) &&
                (source.get() < 0 ? CoinPouch.equipped(p) : p.getInventory().getItem(source.get())) == pouch;
    }
    @Override public void clicked(int index, int button, ClickType type, Player p) {
        if (!stillValid(p) || type == ClickType.SWAP && locked(button)) return;
        super.clicked(index, button, type, p);
    }
}
