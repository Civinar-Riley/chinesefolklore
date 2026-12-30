package com.civinar.chinesefolklore;

import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Filters use read-only slots, synchronized only to players viewing this menu. */
final class MedicineMenu extends AbstractContainerMenu {
    static final int DRAWERS=36,PLAYER_END=72,FILTER_END=108;
    final Container contents,filters;
    MedicineMenu(int id,Inventory inv) {this(id,inv,new SimpleContainer(36),new SimpleContainer(36));}
    MedicineMenu(int id,Inventory inv,Container contents,Container filters) {
        super(StorageFurniture.MEDICINE_MENU.get(),id);this.contents=contents;this.filters=filters;checkContainerSize(contents,36);checkContainerSize(filters,36);
        for(int i=0;i<36;i++) {
            final int index=i;addSlot(new Slot(contents,i,14+(i%6)*58,43+(i/6)*26) {
                @Override public boolean mayPlace(ItemStack stack) {return contents.canPlaceItem(index,stack) && StorageFurniture.Contents.accepts(filters.getItem(index),stack);}
            });
        }
        for(int i=0;i<36;i++)addSlot(new Slot(inv,(i+9)%36,103+(i%9)*18,216+(i/9)*18+(i>=27?4:0)));
        for(int i=0;i<36;i++)addSlot(new Slot(filters,i,-10000,-10000) {
            @Override public boolean mayPlace(ItemStack stack) {return false;}
            @Override public boolean mayPickup(Player p) {return false;}
            @Override public boolean isActive() {return false;}
        });
    }
    @Override public boolean stillValid(Player p) {return !p.isSpectator() && contents.stillValid(p);}
    @Override public void clicked(int slot,int button,ClickType click,Player p) {
        if(!stillValid(p) || slot>=PLAYER_END)return;super.clicked(slot,button,click,p);
    }
    @Override public boolean clickMenuButton(Player p,int slot) {
        if(!stillValid(p) || !(contents instanceof StorageFurniture.Contents c) || !c.filter(slot,getCarried()))return false;
        broadcastChanges();return true;
    }
    private boolean insert(ItemStack stack) {
        int before=stack.getCount();
        // Assigned drawers precede general storage; each pass respects the complete sample components.
        for(boolean assigned:new boolean[]{true,false})for(boolean merge:new boolean[]{true,false})for(int i=0;i<36 && !stack.isEmpty();i++) {
            var slot=slots.get(i);var old=slot.getItem();
            if(filters.getItem(i).isEmpty()==assigned || !slot.mayPlace(stack) || old.isEmpty()==merge)continue;
            if(!old.isEmpty() && !ItemStack.isSameItemSameComponents(old,stack))continue;
            int amount=Math.min(stack.getCount(),slot.getMaxStackSize(stack)-old.getCount());if(amount<=0)continue;
            if(old.isEmpty())slot.setByPlayer(stack.split(amount));else {old.grow(amount);stack.shrink(amount);slot.setChanged();}
        }
        return stack.getCount()!=before;
    }
    @Override public ItemStack quickMoveStack(Player p,int index) {
        if(!stillValid(p) || index<0 || index>=PLAYER_END)return ItemStack.EMPTY;var from=slots.get(index);
        if(!from.hasItem() || !from.mayPickup(p))return ItemStack.EMPTY;var stack=from.getItem();var original=stack.copy();
        if(!(index<36?moveItemStackTo(stack,36,PLAYER_END,true):insert(stack)))return ItemStack.EMPTY;
        if(stack.isEmpty())from.setByPlayer(ItemStack.EMPTY);else from.setChanged();from.onTake(p,stack);return original;
    }
}
