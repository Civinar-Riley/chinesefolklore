package com.civinar.chinesefolklore;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.feature.Feature;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.*;

@Mod(ChineseFolklore.ID)
public final class ChineseFolklore {
    public static final String ID = "chinese_folklore";
    public static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath(ID, name); }

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
    static final ModConfigSpec.DoubleValue ANIMAL_RATE = CONFIG.comment("Natural spawn weight multiplier for black dogs, deer and crocodiles")
            .defineInRange("animalSpawnRate", 1.0, 0.0, 5.0);
    static final ModConfigSpec.DoubleValue PEACH_RATE = CONFIG.comment("Density of wild peach trees in new chunks")
            .defineInRange("peachTreeRate", 1.0, 0.0, 3.0);
    static final ModConfigSpec.DoubleValue ORE_RATE = CONFIG.comment("Density of cinnabar deposits in new chunks")
            .defineInRange("cinnabarRate", 1.0, 0.0, 5.0);
    static final ModConfigSpec.DoubleValue SEAL_RATE = CONFIG.defineInRange("sealDurationMultiplier", 1.0, 0.1, 10.0);
    static final ModConfigSpec.DoubleValue QING_SEAL_RATE = CONFIG.defineInRange("qingSealDurationMultiplier", .75, 0.1, 10.0);
    static final ModConfigSpec.IntValue PARTY_LIMIT = CONFIG.defineInRange("escortLimit", 6, 1, 16);
    static final ModConfigSpec.IntValue CONTROL_SECONDS = CONFIG.defineInRange("escortSeconds", 60, 15, 600);
    static final ModConfigSpec.BooleanValue POISON_ENABLED = CONFIG.define("corpsePoison", true);
    static final ModConfigSpec.IntValue POISON_RATE = CONFIG.defineInRange("infectionPercent", 20, 0, 100);
    static final ModConfigSpec.IntValue STAGE_SECONDS = CONFIG.defineInRange("poisonStageSeconds", 60, 10, 600);
    static final ModConfigSpec.IntValue MINT_YIELD = CONFIG.defineInRange("coinsPerIngot", 4, 1, 64);
    static final ModConfigSpec.IntValue MINT_SECONDS = CONFIG.defineInRange("mintSeconds", 5, 1, 60);
    static final ModConfigSpec.DoubleValue TRADE_RATE = CONFIG.defineInRange("taoistPriceMultiplier", 1.0, .1, 10.0);
    static final ModConfigSpec.BooleanValue TAOIST_PLAYER_ATTACKS = CONFIG.translation("chinese_folklore.configuration.playersCanAttackTaoists")
            .comment("Allow player-attributed damage to young and elder Taoists, including projectiles and owned animals. Taoists retaliate when attacked.")
            .define("playersCanAttackTaoists", true);
    static final ModConfigSpec.BooleanValue FRIENDLY_FIRE = CONFIG.translation("chinese_folklore.configuration.firecrackerFriendlyFire").comment("Allow firecrackers to hurt players, tamed animals, villagers, friendly Taoists and protected procession targets. PvP rules still apply.").define("firecrackerFriendlyFire", false);
    static final ModConfigSpec.DoubleValue KING_HEALTH = CONFIG.defineInRange("corpseKingHealthMultiplier", 1.0, .1, 10.0);
    static final ModConfigSpec.BooleanValue SPRING_ENABLED = CONFIG.define("springFestival", true);
    static final ModConfigSpec.BooleanValue GHOST_ENABLED = CONFIG.define("ghostFestival", true);
    static final ModConfigSpec.DoubleValue NIAN_HEALTH = CONFIG.defineInRange("nianHealthMultiplier", 1.0, .1, 10.0);
    static { Trade.configure(CONFIG); }
    static final ModConfigSpec SPEC = CONFIG.build();
    static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "peach");

    static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> factory) {
        var block = BLOCKS.register(name, factory);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    static final DeferredItem<Item> CINNABAR = ITEMS.registerSimpleItem("cinnabar");
    static final DeferredBlock<RiceCrop> CROP = BLOCKS.register("glutinous_rice_crop", RiceCrop::new);
    static final DeferredItem<RiceCrop.Seed> RICE = ITEMS.register("glutinous_rice", () -> new RiceCrop.Seed(CROP.get(),
            new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.25f).build())));
    static final DeferredItem<Item> ASH = ITEMS.registerSimpleItem("incense_ash");
    static final DeferredBlock<Block> ORE = block("cinnabar_ore", () -> new Block(Properties.ofFullCopy(Blocks.IRON_ORE)));
    static final DeferredBlock<Block> DEEP_ORE = block("deepslate_cinnabar_ore", () -> new Block(Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    static final DeferredBlock<AmethystClusterBlock> CLUSTER = block("cinnabar_cluster", () ->
            new AmethystClusterBlock(10, 2, Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).lightLevel(s -> 0)));

    static final DeferredBlock<RotatedPillarBlock> STRIPPED_LOG = block("stripped_peach_log", () -> new RotatedPillarBlock(wood()));
    static final DeferredBlock<RotatedPillarBlock> STRIPPED_WOOD = block("stripped_peach_wood", () -> new RotatedPillarBlock(wood()));
    static final DeferredBlock<PeachLog> LOG = block("peach_log", () -> new PeachLog(STRIPPED_LOG));
    static final DeferredBlock<PeachLog> WOOD = block("peach_wood", () -> new PeachLog(STRIPPED_WOOD));
    static final DeferredBlock<Block> PLANKS = block("peach_planks", () -> new Block(Properties.ofFullCopy(Blocks.CHERRY_PLANKS)));
    static final DeferredBlock<LeavesBlock> LEAVES = block("peach_leaves", () -> new LeavesBlock(Properties.ofFullCopy(Blocks.CHERRY_LEAVES)));
    static final DeferredBlock<SaplingBlock> SAPLING = block("peach_sapling", () -> new SaplingBlock(new TreeGrower(
            ID + ":peach", Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, id("peach_tree"))),
            Optional.empty()), Properties.ofFullCopy(Blocks.CHERRY_SAPLING)));
    static final WoodType PEACH_WOOD = WoodType.register(new WoodType(ID + ":peach", BlockSetType.CHERRY));
    static final DeferredItem<BoatItem> BOAT = ITEMS.register("peach_boat", () -> PeachBoats.create(false));
    static final DeferredItem<BoatItem> CHEST_BOAT = ITEMS.register("peach_chest_boat", () -> PeachBoats.create(true));
    static final DeferredBlock<PeachLantern> LANTERN = block("peach_lantern", PeachLantern::new);
    static final DeferredBlock<StandingSignBlock> SIGN = BLOCKS.register("peach_sign", () -> new StandingSignBlock(PEACH_WOOD, Properties.ofFullCopy(Blocks.CHERRY_SIGN)));
    static final DeferredBlock<WallSignBlock> WALL_SIGN = BLOCKS.register("peach_wall_sign", () -> new WallSignBlock(PEACH_WOOD, Properties.ofFullCopy(Blocks.CHERRY_WALL_SIGN).lootFrom(SIGN)));
    static final DeferredBlock<CeilingHangingSignBlock> HANGING = BLOCKS.register("peach_hanging_sign", () -> new CeilingHangingSignBlock(PEACH_WOOD, Properties.ofFullCopy(Blocks.CHERRY_HANGING_SIGN)));
    static final DeferredBlock<WallHangingSignBlock> WALL_HANGING = BLOCKS.register("peach_wall_hanging_sign", () -> new WallHangingSignBlock(PEACH_WOOD, Properties.ofFullCopy(Blocks.CHERRY_WALL_HANGING_SIGN).lootFrom(HANGING)));
    static final DeferredBlock<IncenseBlock> INCENSE = BLOCKS.register("incense", () -> new IncenseBlock(0));
    static final DeferredBlock<IncenseBlock> ROUND = block("round_bronze_ding", () -> new IncenseBlock.Ding(3));
    static final DeferredBlock<IncenseBlock> SQUARE = block("square_bronze_ding", () -> new IncenseBlock.Ding(4));
    static final Supplier<BlockEntityType<IncenseEntity>> BURNER = ENTITIES.register("incense", () ->
            BlockEntityType.Builder.of(IncenseEntity::new, INCENSE.get(), ROUND.get(), SQUARE.get()).build(null));

    static Properties wood() { return Properties.ofFullCopy(Blocks.CHERRY_LOG); }

    private static void woodwork() {
        block("peach_fence", () -> new FenceBlock(Properties.ofFullCopy(Blocks.CHERRY_FENCE)));
        block("peach_fence_gate", () -> new FenceGateBlock(PEACH_WOOD, Properties.ofFullCopy(Blocks.CHERRY_FENCE_GATE)));
        block("peach_door", () -> new DoorBlock(BlockSetType.CHERRY, Properties.ofFullCopy(Blocks.CHERRY_DOOR)));
        block("peach_trapdoor", () -> new TrapDoorBlock(BlockSetType.CHERRY, Properties.ofFullCopy(Blocks.CHERRY_TRAPDOOR)));
        block("peach_button", () -> new ButtonBlock(BlockSetType.CHERRY, 30, Properties.ofFullCopy(Blocks.CHERRY_BUTTON)));
        block("peach_pressure_plate", () -> new PressurePlateBlock(BlockSetType.CHERRY, Properties.ofFullCopy(Blocks.CHERRY_PRESSURE_PLATE)));
        ITEMS.register("peach_sign", () -> new SignItem(new Item.Properties().stacksTo(16), SIGN.get(), WALL_SIGN.get()));
        ITEMS.register("peach_hanging_sign", () -> new HangingSignItem(HANGING.get(), WALL_HANGING.get(), new Item.Properties().stacksTo(16)));
        for (String material : WOODS) {
            for (String pattern : List.of("meander", "dragon")) {
                block(material + "_" + pattern + "_lattice", () -> new LatticeBlock(material));
            }
        }
    }

    private static void building() {
        for (String name : List.of("wet_blue_brick", "blue_brick", "unfired_tile", "roof_tile")) ITEMS.registerSimpleItem(name);
        for (String name : List.of("blue_bricks", "bluestone", "roof_tiles", "polished_bluestone", "lime_wall", "aged_lime_wall",
                "rammed_earth", "mossy_blue_bricks", "cracked_blue_bricks", "meander_stone_bricks", "cloud_stone_bricks")) {
            var base = block(name, () -> new Block(Properties.ofFullCopy(Blocks.STONE_BRICKS)));
            switch (name) {
                case "blue_bricks" -> family("blue_brick", base, true);
                case "bluestone" -> family("bluestone", base, true);
                case "roof_tiles" -> family("roof_tile", base, false);
            }
        }
        family("peach", PLANKS, false);
        Architecture.register();
    }

    private static void family(String name, DeferredBlock<Block> base, boolean wall) {
        block(name + "_stairs", () -> new StairBlock(base.get().defaultBlockState(), Properties.ofFullCopy(base.get())));
        block(name + "_slab", () -> new SlabBlock(Properties.ofFullCopy(base.get())));
        if (wall) block(name + "_wall", () -> new WallBlock(Properties.ofFullCopy(base.get())));
    }

    public ChineseFolklore(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
        Fuzhou.register(bus);
        Rites.register();
        Economy.register(bus);
        CoffinBlock.register();
        Revelation.register();
        Shrine.register();
        HouseWard.register();
        Taoist.register(bus);
        Swiftness.register();
        Cushion.register();
        Gravestone.register();
        GraveRelics.register();
        OfferingPlate.register();
        WeaponRack.register();
        DisplayTable.register();
        Seating.register();
        StorageFurniture.register(bus);
        CanopyBed.register();
        FoldingScreen.register();
        WallDecor.register(bus);
        Courtyard.register();
        Pottery.register();
        GardenDecor.register();
        CandleStand.register();
        FestiveHanging.register();
        WanderingGhost.register(bus);
        PaperDoll.register(bus);
        CorpseKing.register(bus);
        RitualWeapons.register();
        FieldTools.register();
        Wayfinding.register(bus);
        Ornament.register(bus);
        Wildlife.register(bus);
        Garments.register(bus);
        HouseholdLights.register();
        SpringCouplet.register(bus);
        FuPaper.register();
        RedPacket.register(bus);
        Firecrackers.register();
        Gong.register();
        DoorWards.register(bus);
        Nian.register(bus);
        GhostFestival.register();
        Charm.register();
        BLOCKS.register("temple_panel",TemplePanel::new);
        TaijiMural.register();
        BLOCKS.register("old_paper",OldPaper::new);
        EscortBell.SOUNDS.register(bus);
        woodwork();
        building();
        IncenseItem.register(bus);
        NaturalFeatures.register();
        TABS.register(ID, () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + ID))
                .icon(() -> ROUND.get().asItem().getDefaultInstance())
                .displayItems((params, output) -> ITEMS.getEntries().forEach(i -> {
                    if (i != RedPacket.FILLED) output.accept(i.get());
                })).build());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent e) -> {
            e.modify(BlockEntityType.SIGN, SIGN.get(), WALL_SIGN.get());
            e.modify(BlockEntityType.HANGING_SIGN, HANGING.get(), WALL_HANGING.get());
        });
    }
}
