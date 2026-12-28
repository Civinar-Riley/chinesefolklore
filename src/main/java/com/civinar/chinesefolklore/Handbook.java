package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import vazkii.patchouli.api.PatchouliAPI;

@EventBusSubscriber(modid = ID)
public final class Handbook {
    static final ResourceLocation BOOK = id("minsu_zhiguai");
    static final ResourceLocation FIRST = id("first_material");
    static CompoundTag knowledge(Player player) {
        var root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(ID)) {
            var data = new CompoundTag();
            data.putInt("version", 1);
            persisted.put(ID, data);
        }
        return persisted.getCompound(ID);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator() || p.tickCount % 20 != 0) return;
        var data = knowledge(p);
        if (data.getBoolean("delivered")) return;
        if (!data.getBoolean("pending")) {
            var milestone = p.server.getAdvancements().get(FIRST);
            if (milestone == null || !p.getAdvancements().getOrStartProgress(milestone).isDone()) return;
            data.putBoolean("pending", true);
        }
        deliver(p);
    }
    static boolean deliver(Player p) {
        var data = knowledge(p);
        if (!data.getBoolean("pending") || data.getBoolean("delivered") || p.getInventory().getFreeSlot() < 0) return false;
        ItemStack gift = PatchouliAPI.get().getBookStack(BOOK);
        if (gift.isEmpty() || !p.getInventory().add(gift)) return false;
        data.putBoolean("delivered", true);
        data.remove("pending");
        p.displayClientMessage(Fuzhou.msg("gift"), true);
        return true;
    }
}
