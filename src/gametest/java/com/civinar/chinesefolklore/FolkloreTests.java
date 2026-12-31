package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class FolkloreTests {
    private static final BlockPos P = new BlockPos(4, 2, 4);
    private static Item item(String n) {
        return BuiltInRegistries.ITEM.getOptional(n.contains(":") ? ResourceLocation.parse(n) : id(n)).orElseThrow();
    }
    static ItemStack craft(GameTestHelper h, int width, String... names) {
        var grid = Arrays.stream(names).map(n -> n.isEmpty() ? ItemStack.EMPTY : new ItemStack(item(n))).toList();
        var input = CraftingInput.of(width, names.length / width, grid);
        var world = h.getLevel();
        var matches = world.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().filter(r -> r.value().matches(input, world)).toList();
        h.assertTrue(matches.size() == 1, "Ambiguous or missing recipe for " + Arrays.toString(names) + " -> " + matches);
        return matches.getFirst().value().assemble(input, world.registryAccess());
    }
    @GameTest(template = "empty") public static void windows(GameTestHelper h) {
        String s = "minecraft:stick";
        for (String wood : WOODS) {
            String p = (wood.equals("peach") ? "" : "minecraft:") + wood + "_planks";
            String m = wood + "_meander_lattice", d = wood + "_dragon_lattice";
            ItemStack out = craft(h, 3, s,p,s,"",s,"",s,p,s);
            h.assertTrue(out.is(item(m)) && out.getCount() == 4, m);
            for (String from : List.of(m,d)) {
                ItemStack swap = craft(h, 1, from);
                h.assertTrue(swap.is(item(from.equals(m) ? d : m)) && swap.getCount() == 1, from);
            }
            var panel = (LatticeBlock) BuiltInRegistries.BLOCK.get(id(m));
            h.assertTrue(panel.connects(BuiltInRegistries.BLOCK.get(id(d)).defaultBlockState()), "pattern joint " + d);
            h.assertTrue(panel.connects(Block.byItem(item(p)).defaultBlockState()), "plank joint " + d);
            h.assertTrue(!panel.connects(Blocks.STONE.defaultBlockState()), "stone joint " + d);
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void building(GameTestHelper h) {
        String c = "minecraft:clay_ball";
        h.assertTrue(craft(h,3,c,c,c,"",c,"").is(item("wet_blue_brick")), "wet clay");
        h.assertTrue(craft(h,2,c,c,c,c).is(Items.CLAY), "vanilla clay");
        h.assertTrue(craft(h,3,c,c,c).getCount()==6, "tile blanks");
        h.assertTrue(craft(h,1,"stripped_peach_log").getCount()==4, "planks");
        for (String material : List.of("roof_tiles", "peach_pillar", "vermilion_pillar", "dark_oak_pillar")) {
            var in = new SingleRecipeInput(new ItemStack(item(material)));
            var results = h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING).stream()
                    .filter(r -> r.value().matches(in,h.getLevel())).map(r -> r.value().assemble(in,h.getLevel().registryAccess())).toList();
            int total = results.stream().mapToInt(ItemStack::getCount).sum();
            h.assertTrue(material.equals("roof_tiles") ? results.size()==10 && total==19 : results.size()==5 && total==8, material+" -> "+results);
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void dingTemplates(GameTestHelper h) {
        var manager = h.getLevel().getStructureManager();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        var sites = List.of("earth_shrine/wayside", "taoist_temple/courtyard", "mortuary/west", "mortuary/west_rear",
                "mortuary/pond", "mortuary/pond_rear", "mortuary/gallery", "mortuary/gallery_rear");
        for (var site : sites) {
            var template = manager.get(id(site)).orElseThrow();
            boolean shrine = site.startsWith("earth_shrine/"), temple = site.startsWith("taoist_temple/");
            var altar = shrine ? Shrine.TABLET.get() : temple ? Rites.PEACH_ALTAR.get() : Rites.DARK_ALTAR.get();
            var center = template.filterBlocks(P, settings, altar).stream()
                    .filter(b -> shrine || b.state().getValue(OfferingTable.PART) == 1).findFirst().orElseThrow();
            var entrance = center.state().getValue(shrine ? Shrine.FACE : OfferingTable.FACE);
            var dings = template.filterBlocks(P, settings, temple ? SQUARE.get() : ROUND.get());
            h.assertTrue(dings.size() == 1, "one ding in " + site);
            var ding = dings.getFirst();
            var expected = shrine ? center.pos().relative(entrance).below() : center.pos().relative(entrance, 2);
            h.assertTrue(ding.pos().equals(expected) && ding.state().getValue(IncenseBlock.Ding.FACING) == entrance,
                    "ding must face the entrance in " + site);
            h.assertTrue(ding.state().getValue(IncenseBlock.ASH_LAYER) == (temple || shrine), "initial ash in " + site);
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void dingPlacement(GameTestHelper h) {
        var world = h.getLevel();
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = h.absolutePos(P);
        var facing = IncenseBlock.Ding.FACING;
        h.setBlock(P.below(), Blocks.STONE);
        var hit = new BlockHitResult(pos.getBottomCenter(), Direction.UP, pos.below(), false);
        h.assertTrue(!INCENSE.get().defaultBlockState().hasProperty(facing), "loose incense has no facing");
        for (var block : List.of(ROUND.get(), SQUARE.get())) {
            var filled = block.defaultBlockState().setValue(IncenseBlock.STICKS, 2)
                    .setValue(IncenseBlock.BURNING, 1).setValue(IncenseBlock.ASH_LAYER, true);
            var legacy = NbtUtils.writeBlockState(filled);
            legacy.getCompound("Properties").remove("facing");
            h.assertTrue(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), legacy) == filled,
                    "legacy ding should keep incense and use its original north orientation");
            for (var look : Direction.Plane.HORIZONTAL) {
                player.setYRot(look.toYRot());
                var stack = new ItemStack(block);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                var ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
                h.assertTrue(((BlockItem) stack.getItem()).place(ctx).consumesAction(), "placement failed " + look);
                var state = world.getBlockState(pos);
                var front = look.getOpposite();
                h.assertTrue(state.is(block) && state.getValue(facing) == front, "wrong front " + look);
                var shape = state.getShape(world, pos).toAabbs();
                for (var d : Direction.Plane.HORIZONTAL) {
                    boolean ear = shape.stream().anyMatch(a -> a.contains(.5 + .375 * d.getStepX(), .9, .5 + .375 * d.getStepZ()));
                    h.assertTrue(ear == (d.getAxis() != look.getAxis()), "ear outline " + look + " / " + d);
                }
                for (var rotation : Rotation.values())
                    h.assertTrue(state.rotate(rotation).getValue(facing) == rotation.rotate(front), "rotation " + rotation);
                for (var mirror : Mirror.values())
                    h.assertTrue(state.mirror(mirror).getValue(facing) == mirror.mirror(front), "mirror " + mirror);
                IncenseEntity burner = h.getBlockEntity(P);
                burner.addAsh();
                burner.insert();
                h.assertTrue(burner.ignite(world) && h.getBlockState(P).getValue(facing) == front, "lighting changed facing");
                var lit = h.getBlockState(P);
                h.assertTrue(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), NbtUtils.writeBlockState(lit)) == lit,
                        "burning ding failed to round-trip " + look);
                h.assertTrue(burner.spend(world, 1) && h.getBlockState(P).getValue(facing) == front, "spending changed facing");
                h.setBlock(P, Blocks.AIR);
            }
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void incense(GameTestHelper h) {
        var world = h.getLevel();
        for (var block : List.of(ROUND.get(), SQUARE.get())) {
            h.setBlock(P, block);
            IncenseEntity be = h.getBlockEntity(P);
            h.assertTrue("need_ash".equals(be.insert()), "empty ding accepted incense");
            h.assertTrue(be.addAsh()==null && be.insert()==null && be.ignite(world), "could not light first stick");
            h.assertTrue(!be.ignite(world), "double ignition");
            for (int i=1;i<block.capacity;i++) h.assertTrue(be.insert()==null,"early full");
            h.assertTrue(be.insert()!=null && be.ignite(world), "overfilled");
            var tag=be.saveCustomOnly(world.registryAccess());
            long[] times=tag.getLongArray("Expires");
            h.assertTrue(times[0]==world.getGameTime()+12000, "wrong duration");
            times[0]=world.getGameTime();
            tag.putLongArray("Expires",times);
            be.loadCustomOnly(tag,world.registryAccess());
            be.settle(world);
            h.assertTrue(be.ashes()==2 && be.getBlockState().getValue(IncenseBlock.BURNING)==block.capacity-1,"lost staggered batch");
            Arrays.fill(times,world.getGameTime()-1);tag.putLongArray("Expires",times);
            be.loadCustomOnly(tag,world.registryAccess());be.settle(world);be.settle(world);
            h.assertTrue(be.ashes()==block.capacity && be.addAsh()!=null && !be.active(world.getGameTime()), "ash overflow");
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void firstAsh(GameTestHelper h) {
        var world = h.getLevel();
        h.setBlock(P.below(),Blocks.STONE);
        h.setBlock(P,INCENSE.get());
        IncenseEntity be=h.getBlockEntity(P);
        h.assertTrue(be.ignite(world),"ground incense");
        var tag=be.saveCustomOnly(world.registryAccess());
        tag.putLongArray("Expires",new long[]{world.getGameTime()-1});
        be.loadCustomOnly(tag,world.registryAccess());
        be.pulse(world);
        h.assertTrue(h.getBlockState(P).isAir(),"burned stick remained");
        h.assertItemEntityCountIs(ASH.get(),P,2,1);
        h.succeed();
    }
    @GameTest(template = "empty") public static void rice(GameTestHelper h) {
        var world=h.getLevel();var player=h.makeMockPlayer(GameType.SURVIVAL);
        var stack=new ItemStack(RICE.get(),4);
        var soil=h.absolutePos(P.below());
        var hit=new BlockHitResult(soil.getCenter(),Direction.UP,soil,false);
        h.setBlock(P.below(),Blocks.FARMLAND);
        h.assertTrue(!RICE.get().place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit)).consumesAction(),"dry farmland");
        h.setBlock(P.below(),Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE,7));
        h.assertTrue(RICE.get().place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit)).consumesAction(),"wet farmland");
        for (int i=0;i<8;i++) {
            BlockState state=CROP.get().getStateForAge(i);
            var loot=Block.getDrops(state,world,h.absolutePos(P),null);
            int count=loot.stream().filter(v -> v.is(RICE.get())).mapToInt(ItemStack::getCount).sum();
            h.assertTrue(i==7 ? count>=2 && count<=4 : count==1,"rice yield at age "+i);
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void ore(GameTestHelper h) {
        var w=h.getLevel();var ench=w.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        for (Block b : List.of(ORE.get(), DEEP_ORE.get(), CLUSTER.get())) {
            var silk=new ItemStack(Items.DIAMOND_PICKAXE);silk.enchant(ench.getHolderOrThrow(Enchantments.SILK_TOUCH),1);
            var loot=Block.getDrops(b.defaultBlockState(),w,h.absolutePos(P),null,null,silk);
            h.assertTrue(loot.size()==1 && loot.getFirst().is(b.asItem()),"silk touch "+b);
            for(int i=0;i<=3;i++) {
                var pick=new ItemStack(Items.IRON_PICKAXE);
                if(i>0)pick.enchant(ench.getHolderOrThrow(Enchantments.FORTUNE),i);
                for(int j=0;j<12;j++) {
                    var result=Block.getDrops(b.defaultBlockState(),w,h.absolutePos(P),null,null,pick);
                    int count=result.getFirst().getCount();
                    h.assertTrue(result.getFirst().is(CINNABAR.get()) && (b==CLUSTER.get()?count>=2 && count<=4:count==i+1 || count==i+2), "ore count "+count);
                }
            }
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void peachBoats(GameTestHelper h) {
        var world=h.getLevel();
        var type=net.minecraft.world.entity.vehicle.Boat.Type.byName("chinese_folklore:peach");
        h.assertTrue(type.getPlanks()==PLANKS.get(),"wrong hull");
        var boat=new net.minecraft.world.entity.vehicle.Boat(world,0,0,0);
        var chest=new net.minecraft.world.entity.vehicle.ChestBoat(world,0,0,0);
        boat.setVariant(type);chest.setVariant(type);
        h.assertTrue(boat.getDropItem()==BOAT.get() && chest.getDropItem()==CHEST_BOAT.get(),"boat pickup");
        h.assertTrue(craft(h,2,"peach_boat","minecraft:chest").is(CHEST_BOAT.get()),"boat recipe");
        String p="peach_planks";
        h.assertTrue(craft(h,3,p,"",p,p,p,p).is(BOAT.get()),"hull recipe");
        chest.setItem(0,new ItemStack(RICE.get(),6));
        var reloaded=new net.minecraft.world.entity.vehicle.ChestBoat(world,0,0,0);
        reloaded.load(chest.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(reloaded.getVariant()==type && reloaded.getItem(0).is(RICE.get()) && reloaded.getItem(0).getCount()==6,"lost boat cargo or material");
        for (var vessel : List.of(boat,reloaded)) {
            int seats=vessel==boat ? 2 : 1;
            for(int i=0;i<seats;i++) h.assertTrue(h.makeMockPlayer(GameType.SURVIVAL).startRiding(vessel),"seat missing");
            h.assertTrue(!h.makeMockPlayer(GameType.SURVIVAL).startRiding(vessel),"extra seat");
            vessel.ejectPassengers();
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void lantern(GameTestHelper h) {
        String p="peach_planks";
        var lanterns=craft(h,3,p,p,p,p,"minecraft:lantern","");
        h.assertTrue(lanterns.is(LANTERN.get().asItem()) && lanterns.getCount()==2,"lantern recipe");
        h.setBlock(P.above(),Blocks.STONE);
        h.setBlock(P,LANTERN.get());
        h.assertTrue(h.getBlockState(P).getLightEmission(h.getLevel(),h.absolutePos(P))==15,"default light");
        h.useBlock(P,h.makeMockPlayer(GameType.SURVIVAL));
        h.assertTrue(h.getBlockState(P).getLightEmission(h.getLevel(),h.absolutePos(P))==0,"manual switch");
        h.setBlock(P.east(),Blocks.REDSTONE_BLOCK);
        h.assertTrue(PeachLantern.isLit(h.getBlockState(P)),"redstone override");
        h.setBlock(P.east(),Blocks.AIR);
        h.assertTrue(!PeachLantern.isLit(h.getBlockState(P)),"manual state lost");
        h.setBlock(P.above(),Blocks.AIR);
        h.assertTrue(h.getBlockState(P).isAir(),"unsupported lantern");
        for(Direction side:Direction.Plane.HORIZONTAL) {
            h.setBlock(P.relative(side), Blocks.STONE);
            h.setBlock(P,LANTERN.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.forSide(side)));
            h.assertTrue(h.getBlockState(P).canSurvive(h.getLevel(),h.absolutePos(P)),"invalid wall mount "+side);
            h.setBlock(P.relative(side),Blocks.AIR);
            h.assertTrue(h.getBlockState(P).isAir(),"detached wall mount "+side);
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void kiln(GameTestHelper h) {
        var w=h.getLevel();
        for (var pair:Map.of("wet_blue_brick","blue_brick","unfired_tile","roof_tile","blue_bricks","cracked_blue_bricks").entrySet()) {
            var input=new SingleRecipeInput(new ItemStack(item(pair.getKey())));
            var recipe=w.getRecipeManager().getRecipeFor(RecipeType.SMELTING,input,w).orElseThrow().value();
            var output=recipe.assemble(input,w.registryAccess());
            h.assertTrue(output.is(item(pair.getValue())) && output.getCount()==1,"smelting "+pair);
        }
        for(String material:List.of("blue_brick","roof_tile")) {
            var stack=craft(h,2,material,material,material,material);
            h.assertTrue(stack.is(item(material+"s")) && stack.getCount()==1,"block yield "+material);
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void miningTools(GameTestHelper h) {
        for(var b:List.of(ORE.get(),DEEP_ORE.get())) {
            var state=b.defaultBlockState();
            h.assertTrue(state.requiresCorrectToolForDrops(),"harvestable by hand");
            h.assertTrue(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state),"stone pick too strong");
            h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state),"iron pick too weak");
        }
        h.succeed();
    }
    @GameTest(template = "empty") public static void survivalIncense(GameTestHelper h) {
        var w=h.getLevel();
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        var hand=InteractionHand.MAIN_HAND;
        var bundle=craft(h,3,"minecraft:paper","minecraft:stick","minecraft:stick");
        h.assertTrue(bundle.is(INCENSE.get().asItem()) && bundle.getCount()==4,"incense recipe");
        String m="minecraft:mossy_cobblestone", c="minecraft:copper_block", i="minecraft:copper_ingot";
        h.assertTrue(craft(h,3,"",m,"",m,c,m,"",m,"").is(ROUND.get().asItem()),"round recipe");
        h.assertTrue(craft(h,3,i,m,i,m,c,m,i,m,i).is(SQUARE.get().asItem()),"square recipe");
        h.setBlock(P,ROUND.get());
        player.setItemInHand(hand,bundle);
        h.useBlock(P,player);
        h.assertTrue(bundle.getCount()==4 && h.getBlockState(P).getValue(IncenseBlock.STICKS)==0,"empty vessel took a stick");
        var ash=new ItemStack(ASH.get(),2);
        player.setItemInHand(hand,ash);
        h.useBlock(P,player);
        h.assertTrue(ash.getCount()==1 && h.getBlockState(P).getValue(IncenseBlock.ASH_LAYER),"first ash");
        player.setItemInHand(hand,bundle);
        h.useBlock(P,player);
        h.assertTrue(bundle.getCount()==3,"stick cost");
        var fuel=new ItemStack(Items.FIRE_CHARGE,2);
        player.setItemInHand(InteractionHand.OFF_HAND,fuel);
        var lit=bundle.getItem().use(w,player,hand).getObject();
        player.setItemInHand(hand,lit);
        h.assertTrue(IncenseItem.active(lit,w) && fuel.getCount()==1 && player.getInventory().countItem(INCENSE.get().asItem())==2,"handheld ignition");
        h.useBlock(P,player);
        h.assertTrue(h.getBlockState(P).getValue(IncenseBlock.BURNING)==1 && IncenseItem.active(lit,w),"handheld transfer");
        w.destroyBlock(h.absolutePos(P),true,player);
        h.assertItemEntityCountIs(ROUND.get().asItem(),P,2,1);
        h.assertItemEntityCountIs(ASH.get(),P,2,1);
        h.assertItemEntityNotPresent(INCENSE.get().asItem(),P,2);
        h.succeed();
    }
    @GameTest(template = "empty") public static void latticeCorner(GameTestHelper h) {
        var panel=Block.byItem(item("peach_dragon_lattice"));
        h.setBlock(P,panel);
        h.setBlock(P.north(),LOG.get());
        h.setBlock(P.east(),Block.byItem(item("peach_meander_lattice")));
        h.setBlock(P.south(),Blocks.OAK_PLANKS);
        var s=h.getBlockState(P);
        h.assertTrue(s.getValue(LatticeBlock.NORTH) && s.getValue(LatticeBlock.EAST) && !s.getValue(LatticeBlock.SOUTH),"corner joints");
        h.assertTrue(s.getLightBlock(h.getLevel(),h.absolutePos(P))==0 && s.propagatesSkylightDown(h.getLevel(),h.absolutePos(P)),"blocked light");
        var shape=s.getCollisionShape(h.getLevel(),h.absolutePos(P));
        h.assertTrue(shape.min(Direction.Axis.Z)==0 && shape.max(Direction.Axis.X)==1,"corner collision");
        h.setBlock(P.north(),Blocks.AIR);
        h.assertTrue(!h.getBlockState(P).getValue(LatticeBlock.NORTH),"stale connection");
        h.succeed();
    }
    @GameTest(template = "empty") public static void peachTree(GameTestHelper h) {
        var w=h.getLevel();var pos=h.absolutePos(P);
        h.setBlock(P.below(),Blocks.DIRT);
        h.setBlock(P,SAPLING.get());
        SAPLING.get().advanceTree(w,pos,h.getBlockState(P),w.random);
        SAPLING.get().advanceTree(w,pos,h.getBlockState(P),w.random);
        h.assertTrue(w.getBlockState(pos).is(LOG.get()),"missing trunk");
        h.succeed();
    }
}
