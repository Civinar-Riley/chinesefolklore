package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

final class Economy {
    static final DeferredItem<Item> MANTOU = ITEMS.registerSimpleItem("mantou", new Item.Properties().food(
            new FoodProperties.Builder().nutrition(5).saturationModifier(.6f).build()));
    static final DeferredItem<Item> RICE_BOWL = ITEMS.registerSimpleItem("sticky_rice_bowl", new Item.Properties().stacksTo(1).food(
            new FoodProperties.Builder().nutrition(5).saturationModifier(.6f).usingConvertsTo(Items.BOWL).build()));
    static final DeferredItem<Item> DUMPLING = ITEMS.registerSimpleItem("dumpling", new Item.Properties().food(
            new FoodProperties.Builder().nutrition(6).saturationModifier(.6f).build()));
    static final DeferredItem<Item> MOLD = ITEMS.register("coin_mold", () -> new Item(new Item.Properties().durability(256)) {
        @Override public boolean isValidRepairItem(ItemStack mold, ItemStack repair) { return repair.is(Items.IRON_INGOT); }
        @Override public boolean isEnchantable(ItemStack stack) { return false; }
    });
    static final DeferredBlock<MintBlock> MINT = block("coin_mint", MintBlock::new);
    static final Supplier<BlockEntityType<Mint>> FURNACE = ENTITIES.register("coin_mint", () ->
            BlockEntityType.Builder.of(Mint::new, MINT.get()).build(null));
    static final DeferredItem<CoinPouch> POUCH = ITEMS.register("coin_pouch", CoinPouch::new);
    static final Supplier<MenuType<MintMenu>> MINT_MENU = Fuzhou.MENUS.register("coin_mint", () ->
            new MenuType<>(MintMenu::new, FeatureFlags.DEFAULT_FLAGS));
    static final Supplier<MenuType<PouchMenu>> POUCH_MENU = Fuzhou.MENUS.register("coin_pouch", () ->
            new MenuType<>(PouchMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static Component label(String key, Object... args) { return Component.translatable("economy." + ID + "." + key, args); }
    static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                FURNACE.get(), (mint, side) -> side == null ? null : new SidedInvWrapper(mint, side)));
        bus.addListener((RegisterPayloadHandlersEvent e) -> CoinPouch.Open.register(e.registrar("1")));
    }
}
