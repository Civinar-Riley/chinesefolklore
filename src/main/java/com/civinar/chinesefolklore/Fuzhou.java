package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;

final class Fuzhou {
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, ID);
    static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);
    static final Supplier<DataComponentType<Integer>> PORTIONS = COMPONENTS.registerComponentType("blood_portions",
            b -> b.persistent(Codec.intRange(1, 3)).networkSynchronized(ByteBufCodecs.VAR_INT));
    static final DeferredItem<Item> PAPER = ITEMS.registerSimpleItem("talisman_paper");
    static final DeferredItem<Item> COIN = ITEMS.registerSimpleItem("copper_coin");
    static final DeferredItem<Item> INK = ITEMS.registerSimpleItem("spirit_ink");
    static final DeferredItem<Item> BRUSH = ITEMS.register("talisman_brush", () -> new Item(new Item.Properties().durability(200)) {
        @Override public boolean isValidRepairItem(ItemStack brush, ItemStack repair) { return repair.is(Items.INK_SAC); }
        @Override public boolean isEnchantable(ItemStack stack) { return false; }
    });
    static final DeferredItem<Item> CHICKEN_BLOOD = ITEMS.registerSimpleItem("chicken_blood", new Item.Properties().craftRemainder(Items.GLASS_BOTTLE));
    static final DeferredItem<Item> DOG_BLOOD = ITEMS.register("black_dog_blood", () -> new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE)) {
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(msg("portions", portions(stack)));
        }
    });
    static final DeferredItem<Talisman> SEAL = ITEMS.register("sealing_talisman", () -> new Talisman(false));
    static final DeferredItem<Talisman> BLAST = ITEMS.register("explosive_talisman", () -> new Talisman(true));
    static final DeferredBlock<Block> TABLE = block("talisman_table", Table::new);
    static final Supplier<MenuType<FuzhouMenu>> MENU = MENUS.register("talisman_table", () -> new MenuType<>(FuzhouMenu::new, FeatureFlags.DEFAULT_FLAGS));
    static final Supplier<RecipeType<FuzhouRecipe>> RECIPE = RECIPES.register("fuzhou_crafting", () -> RecipeType.simple(id("fuzhou_crafting")));
    static final Supplier<RecipeSerializer<FuzhouRecipe>> SERIALIZER = SERIALIZERS.register("fuzhou_crafting", FuzhouRecipe.Serializer::new);
    static final Supplier<EntityType<BlackDog>> DOG = TYPES.register("black_dog", () -> EntityType.Builder.<BlackDog>of(BlackDog::new, MobCategory.CREATURE)
            .sized(.6f, .85f).eyeHeight(.68f).clientTrackingRange(10).build(id("black_dog").toString()));
    static final Supplier<EntityType<TalismanFlight>> FLIGHT = TYPES.register("talisman_projectile", () -> EntityType.Builder.<TalismanFlight>of(TalismanFlight::new, MobCategory.MISC)
            .sized(.25f, .25f).clientTrackingRange(4).updateInterval(2).build(id("talisman_projectile").toString()));

    static final Supplier<EntityType<QingZombie>> QING = TYPES.register("qing_zombie", () -> EntityType.Builder.<QingZombie>of(QingZombie::new, MobCategory.MONSTER)
            .sized(.65f, 2.05f).eyeHeight(1.62f).clientTrackingRange(8).build(id("qing_zombie").toString()));

    static void register(IEventBus bus) {
        ITEMS.register("qing_zombie_spawn_egg", () -> new DeferredSpawnEggItem(QING, 0x172f44, 0xffd144, new Item.Properties()));
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(QING.get(), QingZombie.attributes().build()));
        bus.addListener((RegisterSpawnPlacementsEvent e) -> e.register(QING.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, QingZombie::spawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        ITEMS.register("black_dog_spawn_egg", () -> new DeferredSpawnEggItem(DOG, 0x22232a, 0xb07b45, new Item.Properties()));
        Sealing.register();
        TYPES.register(bus);
        MENUS.register(bus);
        COMPONENTS.register(bus);
        RECIPES.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(DOG.get(), BlackDog.attributes().build()));
        bus.addListener((RegisterSpawnPlacementsEvent e) -> e.register(DOG.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((RegisterPayloadHandlersEvent e) -> Trace.register(e.registrar("1")));
    }
    static int portions(ItemStack stack) { return stack.getOrDefault(PORTIONS.get(), 4); }
    static Component msg(String key, Object... args) { return Component.translatable("fuzhou." + ID + "." + key, args); }

    static class Table extends Block {
        Table() { super(Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion()); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return WorkstationShapes.TABLE;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer p) {
                p.openMenu(new SimpleMenuProvider((n, inventory, user) ->
                        new FuzhouMenu(n, inventory, ContainerLevelAccess.create(level, pos)), getName()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
