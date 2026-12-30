package com.civinar.chinesefolklore;

import java.util.ArrayList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Plan the entire kit before changing any slot, including the hand that holds it. */
final class DecorationKit {
    private DecorationKit() {}

    static boolean unpack(Player player,InteractionHand hand,Item expected,ItemLike... pieces) {
        var kit=player.getItemInHand(hand);
        if(!kit.is(expected) || player.isSpectator() || player.level().isClientSide)return false;
        var inv=player.getInventory();
        var next=new ArrayList<ItemStack>(inv.items.size());
        for(var stack:inv.items)next.add(stack.copy());
        // Only a consumed main-hand kit can free a usable slot. Never put pieces into the offhand.
        if(hand==InteractionHand.MAIN_HAND)next.get(inv.selected).consume(1,player);
        for(var piece:pieces) {
            var item=new ItemStack(piece);
            int empty=-1;
            for(int i=0;i<next.size();i++) {
                var stack=next.get(i);
                if(stack.isEmpty()) {
                    if(empty<0)empty=i;
                } else if(ItemStack.isSameItemSameComponents(stack,item) && stack.getCount()<stack.getMaxStackSize()) {
                    stack.grow(1);
                    item=ItemStack.EMPTY;
                    break;
                }
            }
            if(!item.isEmpty()) {
                if(empty<0)return false;
                next.set(empty,item);
            }
        }
        if(hand==InteractionHand.OFF_HAND)kit.consume(1,player);
        for(int i=0;i<next.size();i++)if(!ItemStack.matches(inv.getItem(i),next.get(i)))inv.setItem(i,next.get(i));
        inv.setChanged();
        return true;
    }
}
