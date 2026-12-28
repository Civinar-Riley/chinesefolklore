package com.civinar.chinesefolklore;

import java.util.function.Supplier;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;

/** Suppliers defer registry access until the corresponding item or drop is needed. */
public final class PeachBoats {
    public static final EnumProxy<Boat.Type> PEACH = new EnumProxy<>(Boat.Type.class,
            (Supplier<Block>) () -> ChineseFolklore.PLANKS.get(), "chinese_folklore:peach",
            (Supplier<Item>) () -> ChineseFolklore.BOAT.get(), (Supplier<Item>) () -> ChineseFolklore.CHEST_BOAT.get(),
            (Supplier<Item>) () -> Items.STICK, false);

    static BoatItem create(boolean chest) {
        return new BoatItem(chest, PEACH.getValue(), new Item.Properties().stacksTo(1));
    }
}
