package com.civinar.chinesefolklore;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

final class MintMenu extends EconomyMenu {
    final ContainerData progress;
    MintMenu(int id, Inventory inv) { this(id, inv, new SimpleContainer(4), new SimpleContainerData(4)); }
    MintMenu(int id, Inventory inv, Container contents, ContainerData progress) {
        super(Economy.MINT_MENU.get(), id, contents);
        this.progress = progress;
        addDataSlots(progress);
        addStorage(Mint.COPPER, 18, 31);
        addStorage(Mint.FUEL, 18, 72);
        addStorage(Mint.DIE, 71, 31);
        addStorage(Mint.OUTPUT, 148, 49);
        addInventory(inv, 115);
    }
    @Override boolean accepts(int slot, ItemStack stack) { return Mint.accepts(slot, stack); }
    @Override boolean insert(ItemStack stack) {
        for (int i = 0; i < Mint.OUTPUT; i++) if (accepts(i, stack)) return moveItemStackTo(stack, i, i + 1, false);
        return false;
    }
}
