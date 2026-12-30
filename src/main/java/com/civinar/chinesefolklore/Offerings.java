package com.civinar.chinesefolklore;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class Offerings extends BlockEntity {
    final NonNullList<ItemStack> items=NonNullList.withSize(3,ItemStack.EMPTY);
    final byte[] rotation=new byte[3];
    final java.util.UUID[] donors=new java.util.UUID[3];
    RitualMenu active;
    Offerings(BlockPos pos,BlockState state) { super(Rites.OFFERINGS.get(),pos,state); }
    void sync() {
        setChanged();
        if (level!=null) level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries);
        tag.putInt("Version",1); tag.putByteArray("Angles",rotation);
        ContainerHelper.saveAllItems(tag,items,registries);
        for(int i=0;i<3;i++)if(donors[i]!=null && !items.get(i).isEmpty())tag.putUUID("Donor"+i,donors[i]);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        items.clear(); ContainerHelper.loadAllItems(tag,items,registries);
        var angles=tag.getByteArray("Angles");
        for(int i=0;i<3;i++)donors[i]=tag.hasUUID("Donor"+i)?tag.getUUID("Donor"+i):null;
        for(int i=0;i<3;i++)rotation[i]=(byte)(i<angles.length?Math.floorMod(angles[i],8):0);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
}
