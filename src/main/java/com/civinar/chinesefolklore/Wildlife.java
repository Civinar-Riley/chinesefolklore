package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.world.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.*;

final class Wildlife {
    static final Supplier<EntityType<Deer>> DEER = Fuzhou.TYPES.register("deer", () ->
            EntityType.Builder.of(Deer::new, MobCategory.CREATURE).sized(.82f, 1.55f).eyeHeight(1.39f)
                    .clientTrackingRange(10).build(id("deer").toString()));
    static final Supplier<EntityType<Crocodile>> CROC = Fuzhou.TYPES.register("crocodile", () ->
            EntityType.Builder.of(Crocodile::new, MobCategory.CREATURE).sized(1.18f, .65f).eyeHeight(.51f)
                    .clientTrackingRange(10).build(id("crocodile").toString()));
    static final DeferredItem<Item> VELVET = ITEMS.registerSimpleItem("deer_velvet");
    static final DeferredItem<Item> BLOOD = ITEMS.registerSimpleItem("deer_blood", new Item.Properties().craftRemainder(Items.GLASS_BOTTLE));
    static final DeferredItem<Item> HIDE = ITEMS.registerSimpleItem("crocodile_hide");
    static final DeferredBlock<CrocodileHead> HEAD = block("crocodile_head", CrocodileHead::new);
    static final DeferredItem<Item> SOUP = ITEMS.register("tonic_soup", () -> new Item(new Item.Properties().stacksTo(16).food(
            new FoodProperties.Builder().nutrition(10).saturationModifier(.6f).usingConvertsTo(Items.BOWL)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 1200), 1).build())) {
        @Override public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity eater) {
            ItemStack result = super.finishUsingItem(stack, world, eater);
            if (!world.isClientSide && eater instanceof Player player) CorpsePoison.reduce(player);
            return result;
        }
    });
    private static void food(String name, int nutrition, float saturation) {
        var spec = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (name.equals("raw_crocodile")) spec.effect(() -> new MobEffectInstance(MobEffects.POISON, 160), .3f);
        if (name.equals("tangyuan")) spec.usingConvertsTo(Items.BOWL);
        ITEMS.registerSimpleItem(name, new Item.Properties().food(spec.build()));
    }
    static void register(IEventBus bus) {
        ITEMS.registerSimpleItem("deer_hide");
        food("venison", 2, .3f);
        food("cooked_venison", 8, .8f);
        food("raw_crocodile", 2, .2f);
        food("cooked_crocodile", 6, .6f);
        food("baozi", 7, .6f);
        food("tangyuan", 5, .6f);
        food("nian_gao", 6, .6f);
        food("tanghulu", 4, .6f);
        ITEMS.register("deer_spawn_egg", () -> new DeferredSpawnEggItem(DEER, 0xac6235, 0xffe3b0, new Item.Properties()));
        ITEMS.register("crocodile_spawn_egg", () -> new DeferredSpawnEggItem(CROC, 0x425634, 0xd8bd72, new Item.Properties()));
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(DEER.get(), Deer.attributes().build());
            e.put(CROC.get(), Crocodile.attributes().build());
        });
        bus.addListener((RegisterSpawnPlacementsEvent e) -> {
            e.register(DEER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            e.register(CROC.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Crocodile::spawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        var codecs = DeferredRegister.create(NeoForgeRegistries.BIOME_MODIFIER_SERIALIZERS, ID);
        codecs.register("wildlife", () -> Spawns.CODEC);
        codecs.register(bus);
    }

    // Apply the server multiplier once, before vanilla chooses groups for new chunks and later natural spawns.
    record Spawns(HolderSet<Biome> biomes, SpawnerData group) implements BiomeModifier {
        static final MapCodec<Spawns> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Biome.LIST_CODEC.fieldOf("biomes").forGetter(Spawns::biomes),
                SpawnerData.CODEC.fieldOf("group").forGetter(Spawns::group)).apply(i, Spawns::new));
        @Override public MapCodec<Spawns> codec() { return CODEC; }
        @Override public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            if (phase != Phase.ADD || !biomes.contains(biome)) return;
            int weight = (int)Math.round(group.getWeight().asInt() * ANIMAL_RATE.get());
            if (weight > 0) builder.getMobSpawnSettings().addSpawn(group.type.getCategory(),
                    new SpawnerData(group.type, weight, group.minCount, group.maxCount));
        }
    }
}
