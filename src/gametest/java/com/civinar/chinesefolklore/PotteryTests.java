package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.Pottery.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class PotteryTests {
    private static Player player(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(h.absolutePos(P).getCenter().add(0, 0, 2));
        return player;
    }
    private static Player setup(GameTestHelper h, Block block) {
        h.setBlock(P.below(), Blocks.STONE);
        h.setBlock(P, block);
        return player(h);
    }
    private static ItemStack water() { return PotionContents.createItemStack(Items.POTION, Potions.WATER); }
    private static BlockHitResult top(BlockPos pos) {
        return new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0, 1, 0), Direction.UP, pos, false);
    }
    private static ItemInteractionResult click(GameTestHelper h, Player p, InteractionHand hand) {
        return h.getBlockState(P).useItemOn(p.getItemInHand(hand), h.getLevel(), p, hand, top(h.absolutePos(P)));
    }
    private static void use(GameTestHelper h, Player p, ItemStack item) {
        p.setItemInHand(MAIN_HAND, item);
        click(h, p, MAIN_HAND);
    }
    private static int level(GameTestHelper h) { return h.getBlockState(P).getValue(WATER); }
    private static Plant plant(GameTestHelper h) { return (Plant) h.getLevel().getBlockEntity(h.absolutePos(P)); }
    private static List<ItemEntity> drops(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(P)).inflate(2));
    }
    private static ItemStack named(ItemLike item, int count) {
        var stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("西窗"));
        return stack;
    }

    @GameTest(template="empty") public static void potteryRecipes(GameTestHelper h) {
        String b = "minecraft:brick";
        var jar = craft(h, 3, b,"",b, b,"",b, b,b,b);
        h.assertTrue(jar.is(JAR.get().asItem()) && jar.getCount()==1, "seven bricks");
        for (var grid : List.of(new String[]{b,"",b, b,b,b, "","",""}, new String[]{"","","", b,"",b, b,b,b})) {
            var pot = craft(h, 3, grid);
            h.assertTrue(pot.is(PLANTER.get().asItem()) && pot.getCount()==1, "five bricks");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void needsFloorBeforePlacement(GameTestHelper h) {
        var p = player(h); var pos = h.absolutePos(P);
        for (var block : List.of(JAR.get(), PLANTER.get())) {
            h.setBlock(P.below(), Blocks.AIR); h.setBlock(P.north(), Blocks.STONE);
            p.setItemInHand(MAIN_HAND, new ItemStack(block));
            var side = new BlockHitResult(pos.getCenter().add(0,0,-.5), Direction.SOUTH, pos.north(), false);
            var result = block.asItem().useOn(new UseOnContext(p, MAIN_HAND, side));
            h.assertTrue(!result.consumesAction() && p.getMainHandItem().getCount()==1 && h.getBlockState(P).isAir(), "floating vessel");
            h.setBlock(P.below(), Blocks.STONE);
            block.asItem().useOn(new UseOnContext(p, MAIN_HAND, top(pos.below())));
            h.assertTrue(h.getBlockState(P).is(block) && p.getMainHandItem().isEmpty(), "placement cost");
            h.getLevel().removeBlock(pos, false);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void bucketRoundTrip(GameTestHelper h) {
        var p = setup(h, JAR.get());
        use(h, p, new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(level(h)==3 && p.getMainHandItem().is(Items.BUCKET), "bucket in");
        click(h, p, MAIN_HAND);
        h.assertTrue(level(h)==0 && p.getMainHandItem().is(Items.WATER_BUCKET) && drops(h).isEmpty(), "bucket out");
        h.succeed();
    }
    @GameTest(template="empty") public static void threeBottlesPerBucket(GameTestHelper h) {
        var p = setup(h, JAR.get());
        for (int i=1; i<=3; i++) {
            use(h, p, water());
            h.assertTrue(level(h)==i && p.getMainHandItem().is(Items.GLASS_BOTTLE), "water bottle in");
        }
        use(h, p, new ItemStack(Items.BUCKET));
        h.assertTrue(level(h)==0 && p.getMainHandItem().is(Items.WATER_BUCKET), "full jar expected");
        click(h, p, MAIN_HAND);
        use(h, p, new ItemStack(Items.GLASS_BOTTLE, 3));
        click(h, p, MAIN_HAND); click(h, p, MAIN_HAND);
        h.assertTrue(level(h)==0 && p.getInventory().countItem(Items.POTION)==3 && p.getInventory().countItem(Items.GLASS_BOTTLE)==0,
                "stacked bottle exchange");
        for (var stack : p.getInventory().items) if (!stack.isEmpty()) h.assertTrue(ItemStack.matches(stack, water()), "non-water output");
        h.succeed();
    }
    @GameTest(template="empty") public static void noSpillOrPartialBucket(GameTestHelper h) {
        var p = setup(h, JAR.get());
        for (int n=0; n<=3; n++) {
            h.setBlock(P, JAR.get().defaultBlockState().setValue(WATER,n));
            for (var stack : List.of(new ItemStack(Items.BUCKET), new ItemStack(Items.WATER_BUCKET), water(), new ItemStack(Items.GLASS_BOTTLE))) {
                if (stack.is(Items.BUCKET) && n==3 || stack.is(Items.WATER_BUCKET) && n==0
                        || stack.is(Items.POTION) && n<3 || stack.is(Items.GLASS_BOTTLE) && n>0) continue;
                p.setItemInHand(MAIN_HAND, stack.copy());
                h.assertTrue(click(h,p,MAIN_HAND).consumesAction() && level(h)==n && ItemStack.matches(stack,p.getMainHandItem()), "overflow or spill");
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void rejectOtherLiquids(GameTestHelper h) {
        var p = setup(h, JAR.get());
        for (var item : List.of(new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.COD_BUCKET), new ItemStack(Items.POWDER_SNOW_BUCKET), new ItemStack(Items.MILK_BUCKET),
                PotionContents.createItemStack(Items.POTION, Potions.HEALING), PotionContents.createItemStack(Items.SPLASH_POTION, Potions.WATER))) {
            p.setItemInHand(MAIN_HAND, item.copy());
            h.assertTrue(click(h,p,MAIN_HAND).consumesAction() && level(h)==0 && ItemStack.matches(item,p.getMainHandItem()), "wrong liquid " + item);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void offhandContainerAndStackedBuckets(GameTestHelper h) {
        var p = setup(h, JAR.get());
        p.setItemInHand(MAIN_HAND, new ItemStack(Items.STICK));
        p.setItemInHand(OFF_HAND, new ItemStack(Items.WATER_BUCKET));
        click(h,p,OFF_HAND);
        h.assertTrue(p.getOffhandItem().is(Items.BUCKET) && level(h)==3, "offhand return");
        p.setItemInHand(OFF_HAND, new ItemStack(Items.BUCKET,2));
        click(h,p,OFF_HAND);
        h.assertTrue(p.getOffhandItem().getCount()==1 && p.getInventory().countItem(Items.WATER_BUCKET)==1 && level(h)==0
                && p.getMainHandItem().is(Items.STICK), "stacked bucket return");
        h.succeed();
    }
    @GameTest(template="empty") public static void jarKeepsWaterWhenMoved(GameTestHelper h) {
        setup(h,JAR.get()); var p = player(h); var pos = h.absolutePos(P); var w = h.getLevel();
        for (int n=0; n<=3; n++) for (boolean floor : new boolean[]{false,true}) {
            h.setBlock(P,JAR.get().defaultBlockState().setValue(WATER,n));
            w.destroyBlock(floor ? pos.below() : pos, !floor);
            var items = drops(h);
            h.assertTrue(items.size()==1 && items.getFirst().getItem().is(JAR.get().asItem()) && w.isEmptyBlock(pos), "jar dropped twice");
            var stack = items.getFirst().getItem().copy(); items.getFirst().discard();
            if (n==0) h.assertTrue(ItemStack.matches(stack, new ItemStack(JAR.get())), "empty jar would not stack");
            h.setBlock(P.below(), Blocks.STONE); p.setItemInHand(MAIN_HAND, stack);
            stack.useOn(new UseOnContext(p, MAIN_HAND, top(pos.below())));
            h.assertTrue(level(h)==n && p.getMainHandItem().isEmpty(), "lost stored water " + n);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void bambooPeachAndFlowers(GameTestHelper h) {
        var p = setup(h, PLANTER.get());
        for (ItemLike item : List.of(Items.BAMBOO, SAPLING.get().asItem(), Items.POPPY, Items.ROSE_BUSH, Items.SUNFLOWER, Items.LILY_OF_THE_VALLEY)) {
            use(h,p,named(item,2));
            h.assertTrue(ItemStack.matches(plant(h).stack(),named(item,1)) && p.getMainHandItem().getCount()==1, "plant " + item);
            p.getInventory().clearContent(); click(h,p,MAIN_HAND);
            h.assertTrue(plant(h).stack().isEmpty() && p.getInventory().countItem(item.asItem())==1
                    && p.getInventory().items.stream().anyMatch(s->ItemStack.matches(s,named(item,1))), "take " + item);
            p.getInventory().clearContent(); click(h,p,MAIN_HAND);
            h.assertTrue(p.getInventory().isEmpty() && drops(h).isEmpty(), "repeated harvest");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void rejectInvalidPlantAndFertilizer(GameTestHelper h) {
        var p = setup(h, PLANTER.get());
        for (var item : List.of(Items.OAK_SAPLING, Items.DIRT, Items.APPLE, Items.BONE_MEAL)) {
            use(h,p,new ItemStack(item));
            h.assertTrue(plant(h).stack().isEmpty() && p.getMainHandItem().is(item), "invalid plant " + item);
        }
        use(h,p,new ItemStack(SAPLING.get()));
        use(h,p,new ItemStack(Items.BONE_MEAL));
        h.assertTrue(plant(h).stack().is(SAPLING.get().asItem()) && p.getMainHandItem().is(Items.BONE_MEAL) && h.getBlockState(P.above()).isAir(), "growth");
        h.succeed();
    }
    @GameTest(template="empty") public static void twoGardenersShareOnePlant(GameTestHelper h) {
        var p = setup(h, PLANTER.get()); var other = player(h);
        p.setItemInHand(OFF_HAND, named(Items.BAMBOO, 1)); click(h,p,OFF_HAND);
        use(h,other,new ItemStack(Items.POPPY));
        h.assertTrue(p.getOffhandItem().isEmpty() && other.getMainHandItem().is(Items.POPPY)
                && ItemStack.matches(plant(h).stack(), named(Items.BAMBOO,1)), "occupied pot replaced");
        use(h,other,ItemStack.EMPTY); click(h,p,MAIN_HAND);
        h.assertTrue(other.getInventory().countItem(Items.BAMBOO)==1 && p.getInventory().isEmpty() && plant(h).stack().isEmpty(), "two players took plant");
        h.succeed();
    }
    @GameTest(template="empty") public static void plantSurvivesSaveAndClientUpdate(GameTestHelper h) {
        var p = setup(h, PLANTER.get()); use(h,p,named(Items.ROSE_BUSH,1));
        var plant = plant(h); var r = h.getLevel().registryAccess();
        var copy = (Plant) BlockEntity.loadStatic(plant.getBlockPos(), h.getBlockState(P), plant.saveWithFullMetadata(r), r);
        h.assertTrue(copy!=null && ItemStack.matches(copy.stack(),named(Items.ROSE_BUSH,1)) && plant.getUpdatePacket()!=null, "world save");
        click(h,p,MAIN_HAND); copy.loadWithComponents(plant.getUpdateTag(r),r);
        h.assertTrue(copy.stack().isEmpty(), "stale plant on client");
        use(h,p,named(Items.BAMBOO,1)); copy.loadWithComponents(plant.getUpdateTag(r),r);
        h.assertTrue(ItemStack.matches(copy.stack(),named(Items.BAMBOO,1)), "plant update lost name");
        h.succeed();
    }
    @GameTest(template="empty") public static void sanitizePlantData(GameTestHelper h) {
        setup(h, PLANTER.get()); var r = h.getLevel().registryAccess(); var data = new CompoundTag();
        data.put("Plant", named(Items.BAMBOO, 64).save(r)); plant(h).loadWithComponents(data,r);
        h.assertTrue(ItemStack.matches(plant(h).stack(), named(Items.BAMBOO,1)), "unexpected plant count");
        data.put("Plant", new ItemStack(Items.DIAMOND).save(r)); plant(h).loadWithComponents(data,r);
        h.assertTrue(plant(h).stack().isEmpty(), "invalid item accepted"); h.succeed();
    }
    @GameTest(template="empty") public static void potAndContentsDropOnce(GameTestHelper h) {
        for (boolean floor : new boolean[]{false,true}) {
            var p = setup(h,PLANTER.get()); var pos = h.absolutePos(P); var w = h.getLevel();
            use(h,p,named(SAPLING.get(),1));
            w.destroyBlock(floor ? pos.below() : pos, !floor); w.destroyBlock(pos,true);
            var items = drops(h);
            h.assertTrue(items.size()==2 && items.stream().anyMatch(e->ItemStack.matches(e.getItem(), named(SAPLING.get(),1)))
                    && items.stream().anyMatch(e->ItemStack.matches(e.getItem(), new ItemStack(PLANTER.get())))
                    && w.getBlockEntity(pos)==null && w.isEmptyBlock(pos), "pot or plant lost/duplicated");
            items.forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void permissionsProtectBothVessels(GameTestHelper h) {
        var p = setup(h,JAR.get()); p.getAbilities().mayBuild=false;
        var spectator = h.makeMockPlayer(GameType.SPECTATOR); spectator.setPos(p.position());
        for (var denied : List.of(p,spectator)) {
            use(h,denied,water());
            h.assertTrue(ItemStack.matches(water(),denied.getMainHandItem()) && level(h)==0, "denied fill");
        }
        var owner = setup(h,PLANTER.get());
        for (var denied : List.of(p,spectator)) {
            use(h,denied,new ItemStack(Items.DANDELION));
            h.assertTrue(denied.getMainHandItem().is(Items.DANDELION) && plant(h).stack().isEmpty(), "denied insert");
        }
        use(h,owner,new ItemStack(Items.POPPY));
        for (var denied : List.of(p,spectator)) {
            use(h,denied,ItemStack.EMPTY);
            h.assertTrue(denied.getInventory().isEmpty() && plant(h).stack().is(Items.POPPY), "denied retrieval");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void creativeInputsStayInHand(GameTestHelper h) {
        var p = setup(h,JAR.get()); p.getAbilities().instabuild=true;
        use(h,p,new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(level(h)==3 && p.getMainHandItem().is(Items.WATER_BUCKET), "creative bucket consumed");
        h.setBlock(P,PLANTER.get()); use(h,p,new ItemStack(Items.PEONY));
        h.assertTrue(plant(h).stack().is(Items.PEONY) && p.getMainHandItem().is(Items.PEONY), "creative flower consumed");
        h.succeed();
    }
    @GameTest(template="empty") public static void potteryShapesAndIdleCost(GameTestHelper h) {
        var p = setup(h,JAR.get()); var w = h.getLevel(); var pos = h.absolutePos(P);
        for (var block : List.of(JAR.get(),PLANTER.get())) for (var s : block.getStateDefinition().getPossibleStates()) {
            h.assertTrue(s.is(BlockTags.MINEABLE_WITH_PICKAXE) && s.requiresCorrectToolForDrops() && !s.isRandomlyTicking()
                    && s.getPistonPushReaction()==PushReaction.BLOCK && s.hasBlockEntity()==s.is(PLANTER.get()), "tool or idle cost");
        }
        h.setBlock(P,PLANTER.get()); var state = h.getBlockState(P);
        var shape = state.getShape(w,pos); use(h,p,new ItemStack(Items.BAMBOO));
        h.assertTrue(state.getShape(w,pos).max(Direction.Axis.Y)>shape.max(Direction.Axis.Y)
                && state.getCollisionShape(w,pos).max(Direction.Axis.Y)==shape.max(Direction.Axis.Y)
                && PLANTER.get().getTicker(w,state,PLANT.get())==null, "plant collision or ticker");
        h.succeed();
    }
}
