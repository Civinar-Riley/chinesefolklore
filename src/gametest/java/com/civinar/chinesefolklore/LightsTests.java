package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class LightsTests {
    private static final BlockPos P=new BlockPos(4,2,4);
    static List<PeachLantern> lamps() { return List.of(LANTERN.get(),HouseholdLights.RED.get(),HouseholdLights.WHITE.get(),
            HouseholdLights.PALACE.get(),HouseholdLights.SHADOW.get(),HouseholdLights.STRING.get()); }
    private static Item item(String n) { return BuiltInRegistries.ITEM.get(id(n)); }
    private static Block cut(String n) { return BuiltInRegistries.BLOCK.get(id(n)); }
    private static void output(GameTestHelper h,ItemStack stack,Item expected,int n) {
        h.assertTrue(stack.is(expected) && stack.getCount()==n,"wrong output "+stack);
    }
    @GameTest(template="empty") public static void paperLanternRecipes(GameTestHelper h) {
        for(String color:List.of("red","white")) {
            var stack=craft(h,3,"minecraft:paper","minecraft:paper","minecraft:paper","minecraft:paper","minecraft:stick","minecraft:stick","minecraft:torch","minecraft:"+color+"_dye","");
            output(h,stack,(color.equals("red")?HouseholdLights.RED:HouseholdLights.WHITE).get().asItem(),2);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void palaceWoodAlternatives(GameTestHelper h) {
        for(String wood:List.of("minecraft:oak_planks","minecraft:bamboo_planks","peach_planks"))
            output(h,craft(h,3,"minecraft:paper","minecraft:paper",wood,wood,wood,wood,"minecraft:gold_nugget","minecraft:gold_nugget","minecraft:lantern"),HouseholdLights.PALACE.get().asItem(),1);
        h.succeed();
    }
    @GameTest(template="empty") public static void shadowMixedCuts(GameTestHelper h) {
        for(String a:HouseholdLights.CUTS) for(String b:HouseholdLights.CUTS)
            output(h,craft(h,3,"palace_lantern",a,b),HouseholdLights.SHADOW.get().asItem(),1);
        h.succeed();
    }
    @GameTest(template="empty") public static void redStringRecipe(GameTestHelper h) {
        output(h,craft(h,2,"red_lantern","red_lantern","red_lantern","red_cord"),HouseholdLights.STRING.get().asItem(),1);h.succeed();
    }
    @GameTest(template="empty") public static void paperCutConversion(GameTestHelper h) {
        output(h,craft(h,2,"minecraft:paper","minecraft:red_dye"),item("red_papercut"),4);
        for(String from:HouseholdLights.CUTS) {
            var input=new SingleRecipeInput(new ItemStack(item(from)));
            var out=h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING).stream()
                    .filter(r->r.value().matches(input,h.getLevel())).map(r->r.value().assemble(input,h.getLevel().registryAccess())).toList();
            h.assertTrue(out.size()==3,"wrong conversion count "+from);
            for(String to:HouseholdLights.CUTS) if(!to.equals(from))
                h.assertTrue(out.stream().filter(s->s.is(item(to)) && s.getCount()==1).count()==1,"lossy or duplicated cut "+to);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void riverRecipe(GameTestHelper h) {
        output(h,craft(h,3,"minecraft:paper","minecraft:paper","minecraft:paper","minecraft:paper","peach_planks","minecraft:torch"),HouseholdLights.RIVER.get().asItem(),3);h.succeed();
    }
    @GameTest(template="empty") public static void switchesAndRedstone(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);int i=0;int[] lights={15,15,12,15,14,15};
        h.setBlock(P.above(),Blocks.STONE);
        for(var lamp:lamps()) {
            h.setBlock(P,lamp);var abs=h.absolutePos(P);
            h.assertTrue(h.getBlockState(P).getLightEmission(h.getLevel(),abs)==lights[i++],"default brightness");
            h.useBlock(P,p);h.assertTrue(!PeachLantern.isLit(h.getBlockState(P)),"manual off");
            h.setBlock(P.east(),Blocks.REDSTONE_BLOCK);h.assertTrue(PeachLantern.isLit(h.getBlockState(P)),"powered off state");
            h.useBlock(P,p);h.assertTrue(!h.getBlockState(P).getValue(PeachLantern.MANUAL),"powered click lost saved manual state");
            h.setBlock(P.east(),Blocks.AIR);h.assertTrue(!PeachLantern.isLit(h.getBlockState(P)),"off state was not restored");
            h.useBlock(P,p);h.setBlock(P.east(),Blocks.REDSTONE_BLOCK);h.setBlock(P.east(),Blocks.AIR);
            h.assertTrue(PeachLantern.isLit(h.getBlockState(P)),"on state was not restored");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void allAttachments(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        for(var lamp:BeamLanternTests.lanterns()) for(var support:Direction.values()) {
            if(support==Direction.DOWN)continue;
            var wall=P.relative(support);h.setBlock(wall,Blocks.STONE);
            var hit=new BlockHitResult(h.absolutePos(wall).getCenter(),support.getOpposite(),h.absolutePos(wall),false);
            var state=lamp.getStateForPlacement(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,new ItemStack(lamp),hit));
            h.assertTrue(state!=null && state.getValue(PeachLantern.SUPPORT)==PeachLantern.Mount.forSide(support),"placement side "+support);
            h.setBlock(P,state);h.assertTrue(state.canSurvive(h.getLevel(),h.absolutePos(P)),"cannot hang");
            h.setBlock(wall,Blocks.AIR);h.assertTrue(h.getBlockState(P).isAir(),"did not detach");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void noFloorPlacement(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);h.setBlock(P.below(),Blocks.STONE);
        for(var lamp:BeamLanternTests.lanterns()) {
            var hit=new BlockHitResult(h.absolutePos(P.below()).getCenter(),Direction.UP,h.absolutePos(P.below()),false);
            h.assertTrue(lamp.getStateForPlacement(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,new ItemStack(lamp),hit))==null,"floor placement");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void savedStatesAndRotation(GameTestHelper h) {
        for(var lamp:BeamLanternTests.lanterns()) for(var support:List.of(Direction.UP,Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST)) {
            var s=lamp.defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.forSide(support)).setValue(PeachLantern.MANUAL,false).setValue(PeachLantern.POWERED,true);
            var loaded=NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),NbtUtils.writeBlockState(s));
            h.assertTrue(loaded.equals(s),"saved manual and power state");
            h.assertTrue(s.rotate(Rotation.CLOCKWISE_90).getValue(PeachLantern.SUPPORT).side==Rotation.CLOCKWISE_90.rotate(support),"rotate");
            h.assertTrue(s.mirror(Mirror.FRONT_BACK).getValue(PeachLantern.SUPPORT).side==Mirror.FRONT_BACK.mirror(support),"mirror");
            h.assertTrue(!s.hasBlockEntity() && !s.isRandomlyTicking() && lamp.getStateDefinition().getPossibleStates().size()==24,"unexpected idle work");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void cutPaperMounts(GameTestHelper h) {
        for(String name:HouseholdLights.CUTS) for(var face:Direction.Plane.HORIZONTAL) {
            var support=P.relative(face.getOpposite());var block=cut(name);
            for(var wall:List.of(Blocks.STONE,Blocks.GLASS,Blocks.GLASS_PANE,lattice())) {
                h.setBlock(support,wall);var s=block.defaultBlockState().setValue(PaperCut.FACE,face);h.setBlock(P,s);
                h.assertTrue(s.canSurvive(h.getLevel(),h.absolutePos(P)) && s.getCollisionShape(h.getLevel(),h.absolutePos(P)).isEmpty(),"paper mounting "+name);
                h.setBlock(support,Blocks.AIR);h.assertTrue(h.getBlockState(P).isAir(),"cut paper left floating");
            }
        }
        h.succeed();
    }
    private static Block lattice() { return BuiltInRegistries.BLOCK.get(id("peach_meander_lattice")); }
    @GameTest(template="empty") public static void riverWaterRules(GameTestHelper h) {
        var lamp=HouseholdLights.RIVER.get();
        for(var support:List.of(Blocks.STONE.defaultBlockState(),Blocks.ICE.defaultBlockState(),Blocks.OAK_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED,true),Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL,3))) {
            h.setBlock(P.below(),support);h.assertTrue(!lamp.defaultBlockState().canSurvive(h.getLevel(),h.absolutePos(P)),"non-still water accepted");
        }
        h.setBlock(P.below(),Blocks.WATER);h.setBlock(P,lamp);
        h.assertTrue(h.getBlockState(P).canSurvive(h.getLevel(),h.absolutePos(P)) && h.getBlockState(P).getLightEmission(h.getLevel(),h.absolutePos(P))==12,"river light");
        h.runAfterDelay(30,()->{h.assertTrue(h.getBlockState(P).is(lamp),"river lantern drifted");h.succeed();});
    }
    @GameTest(template="empty") public static void riverPlacementFromHand(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);var water=h.absolutePos(P.below());h.setBlock(P.below(),Blocks.WATER);
        p.moveTo(water.getX()+.5,water.getY()+1.5,water.getZ()+.5,0,90);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(HouseholdLights.RIVER.get(),2));
        var result=HouseholdLights.RIVER.get().asItem().use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(result.getResult().consumesAction() && h.getBlockState(P).is(HouseholdLights.RIVER.get())
                && p.getMainHandItem().getCount()==1 && h.getBlockState(P.below()).is(Blocks.WATER),"right-click water placement");h.succeed();
    }
    @GameTest(template="empty") public static void riverDropsOnce(GameTestHelper h) {
        var lamp=HouseholdLights.RIVER.get();h.setBlock(P.below(),Blocks.WATER);h.setBlock(P,lamp);h.setBlock(P.below(),Blocks.AIR);
        h.setBlock(P.below(),Blocks.STONE);h.setBlock(P.below(),Blocks.AIR);
        h.runAfterDelay(3,()->{
            int count=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(1),e->e.getItem().is(lamp.asItem())).stream().mapToInt(e->e.getItem().getCount()).sum();
            h.assertTrue(h.getBlockState(P).isAir() && count==1,"river duplicate or missing drop "+count);h.succeed();
        });
    }
}
