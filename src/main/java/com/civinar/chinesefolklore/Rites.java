package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.*;

final class Rites {
    static final Supplier<DataComponentType<Boolean>> BLESSED = Fuzhou.COMPONENTS.registerComponentType("consecrated",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    static final DeferredItem<Item> CORD = ITEMS.registerSimpleItem("red_cord");
    static final DeferredItem<Item> RESIDUE = ITEMS.registerSimpleItem("corpse_residue");
    static final DeferredItem<Item> NAIL = ITEMS.registerSimpleItem("peach_nail");
    static final DeferredItem<EscortBell> BELL = ITEMS.register("escort_bell", EscortBell::new);
    static final DeferredBlock<CandleBlock> CANDLE = block("ritual_candle", () -> new CandleBlock(Block.Properties.ofFullCopy(Blocks.RED_CANDLE)));
    static final DeferredBlock<OfferingTable> PEACH_BENCH = block("peach_long_table", () -> new OfferingTable(false));
    static final DeferredBlock<OfferingTable> DARK_BENCH = block("dark_oak_long_table", () -> new OfferingTable(false));
    static final DeferredBlock<OfferingTable> PEACH_ALTAR = block("peach_altar", () -> new OfferingTable(true));
    static final DeferredBlock<OfferingTable> DARK_ALTAR = block("dark_oak_altar", () -> new OfferingTable(true));
    static final Supplier<BlockEntityType<Offerings>> OFFERINGS = ENTITIES.register("offerings", () -> BlockEntityType.Builder.of(
            Offerings::new, PEACH_BENCH.get(), DARK_BENCH.get(), PEACH_ALTAR.get(), DARK_ALTAR.get()).build(null));
    static final Supplier<MenuType<RitualMenu>> MENU = Fuzhou.MENUS.register("altar", () -> new MenuType<>(RitualMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static int litCandles(BlockState state) {
        if (state.is(CANDLE.get()) && state.getValue(CandleBlock.LIT)) return state.getValue(CandleBlock.CANDLES);
        return state.is(CandleStand.STAND.get()) && state.getValue(CandleStand.STAGE) == CandleStand.LIT ? 1 : 0;
    }

    static void register() {
        OfferingTable.register();
        Escort.register();
        CorpsePoison.register();
        Prayer.register();
    }
}
