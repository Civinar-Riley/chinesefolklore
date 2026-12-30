package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FoldingScreen.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class FoldingScreenTests {
    private static List<FoldingScreen> screens() {return List.of(PEACH.get(),DARK.get());}
    private static BlockState panel(GameTestHelper h,FoldingScreen b,BlockPos at,Direction face) {
        var w=h.getLevel();w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);var s=b.defaultBlockState().setValue(FACE,face);w.setBlock(at,s,3);b.setPlacedBy(w,at,w.getBlockState(at),null,new ItemStack(b));return w.getBlockState(at);
    }
    private static void clearDrops(GameTestHelper h) {h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(5)).forEach(Entity::discard);}
    private static long drops(GameTestHelper h,FoldingScreen b) {return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(5)).stream().filter(e->e.getItem().is(b.asItem())).mapToLong(e->e.getItem().getCount()).sum();}
    @GameTest(template="empty") public static void distinctNineSlotRecipes(GameTestHelper h) {
        var peach=FolkloreTests.craft(h,3,"minecraft:stick","minecraft:paper","minecraft:stick","minecraft:stick","minecraft:paper","minecraft:stick","minecraft:stick","minecraft:paper","minecraft:stick");
        var dark=FolkloreTests.craft(h,3,"minecraft:stick","minecraft:stick","minecraft:stick","minecraft:paper","minecraft:paper","minecraft:paper","minecraft:stick","minecraft:stick","minecraft:stick");
        h.assertTrue(peach.is(PEACH.get().asItem()) && peach.getCount()==2 && dark.is(DARK.get().asItem()) && dark.getCount()==2,"screen recipe or yield");h.succeed();
    }
    @GameTest(template="empty") public static void wrongArrangementDoesNotCraft(GameTestHelper h) {
        var input=CraftingInput.of(3,3,java.util.stream.IntStream.range(0,9).mapToObj(i->new ItemStack(i<3?Items.PAPER:Items.STICK)).toList());
        h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().noneMatch(r->r.value().matches(input,h.getLevel())),"wrong arrangement unexpectedly matched a recipe");h.succeed();
    }
    @GameTest(template="empty") public static void wholePlacementEveryFacing(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);var p=player(h);p.setPos(at.getCenter().add(4,0,4));w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);
        for(var b:screens())for(var facing:Direction.Plane.HORIZONTAL) {
            p.setYRot(facing.getOpposite().toYRot());p.setItemInHand(MAIN_HAND,new ItemStack(b,2));var ctx=new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false));
            h.assertTrue(((BlockItem)b.asItem()).place(ctx).consumesAction() && p.getMainHandItem().getCount()==1,"placement consumed wrong amount");
            h.assertTrue(w.getBlockState(at).is(b) && w.getBlockState(at).getValue(FACE)==facing && w.getBlockState(at.above()).is(b) && w.getBlockState(at.above()).getValue(HALF)==DoubleBlockHalf.UPPER,"whole panel or facing");w.removeBlock(at,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void blockedUpperPreservesItemAndWorld(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);var p=player(h);p.setPos(at.getCenter().add(4,0,4));w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);w.setBlock(at.above(),Blocks.STONE.defaultBlockState(),3);
        for(var b:screens()) {p.setItemInHand(MAIN_HAND,new ItemStack(b));var ctx=new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false));
            h.assertTrue(!((BlockItem)b.asItem()).place(ctx).consumesAction() && p.getMainHandItem().getCount()==1 && w.isEmptyBlock(at) && w.getBlockState(at.above()).is(Blocks.STONE),"blocked upper consumed or changed world");}h.succeed();
    }
    @GameTest(template="empty") public static void floorRequiredBeforeConsumption(GameTestHelper h) {
        var at=h.absolutePos(P);h.getLevel().removeBlock(at.below(),false);var p=player(h);p.setPos(at.getCenter().add(4,0,4));
        for(var b:screens()) {p.setItemInHand(MAIN_HAND,new ItemStack(b));var ctx=new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false));h.assertTrue(b.getStateForPlacement(ctx)==null && p.getMainHandItem().getCount()==1,"unsupported screen accepted");}h.succeed();
    }
    @GameTest(template="empty") public static void topWorldBoundaryPreservesItem(GameTestHelper h) {
        var w=h.getLevel();var at=new BlockPos(h.absolutePos(P).getX(),w.getMaxBuildHeight()-1,h.absolutePos(P).getZ());var p=player(h);p.setPos(at.getCenter().add(4,0,4));w.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);
        try {for(var b:screens()) {p.setItemInHand(MAIN_HAND,new ItemStack(b));var ctx=new BlockPlaceContext(p,MAIN_HAND,p.getMainHandItem(),new BlockHitResult(Vec3.atBottomCenterOf(at),Direction.UP,at.below(),false));h.assertTrue(!((BlockItem)b.asItem()).place(ctx).consumesAction() && p.getMainHandItem().getCount()==1 && w.isEmptyBlock(at),"upper outside world accepted");}}finally{w.removeBlock(at.below(),false);}h.succeed();
    }
    @GameTest(template="empty") public static void adjacentPanelsJoinBothHeightsEveryFacing(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);
        for(var b:screens())for(var facing:Direction.Plane.HORIZONTAL) {
            var right=at.relative(facing.getClockWise());panel(h,b,at,facing);panel(h,b,right,facing);
            for(int y=0;y<2;y++)h.assertTrue(w.getBlockState(at.above(y)).getValue(RIGHT) && !w.getBlockState(at.above(y)).getValue(LEFT) && w.getBlockState(right.above(y)).getValue(LEFT) && !w.getBlockState(right.above(y)).getValue(RIGHT),"hinge direction or upper connection");
            w.removeBlock(right,false);for(int y=0;y<2;y++)h.assertTrue(w.getBlockState(at.above(y)).is(b) && !w.getBlockState(at.above(y)).getValue(RIGHT),"neighbour removal damaged remaining panel");w.removeBlock(at,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void differentWoodAndFacingDoNotJoin(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);panel(h,PEACH.get(),at,Direction.NORTH);panel(h,DARK.get(),at.east(),Direction.NORTH);
        h.assertTrue(!w.getBlockState(at).getValue(RIGHT) && !w.getBlockState(at.east()).getValue(LEFT),"different woods joined");w.removeBlock(at.east(),false);panel(h,PEACH.get(),at.east(),Direction.SOUTH);
        h.assertTrue(!w.getBlockState(at).getValue(RIGHT) && !w.getBlockState(at.east()).getValue(RIGHT),"opposite facing joined");h.succeed();
    }
    @GameTest(template="empty") public static void removingMiddleOnlyRemovesOnePanel(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);for(var b:screens()) {panel(h,b,at.west(),Direction.NORTH);panel(h,b,at,Direction.NORTH);panel(h,b,at.east(),Direction.NORTH);
            h.assertTrue(w.getBlockState(at).getValue(LEFT) && w.getBlockState(at).getValue(RIGHT),"middle missing two joins");w.destroyBlock(at.above(),true);
            h.assertTrue(w.isEmptyBlock(at) && w.isEmptyBlock(at.above()) && w.getBlockState(at.west()).is(b) && w.getBlockState(at.east().above()).is(b) && drops(h,b)==1,"neighbours removed or drop duplicated");
            h.assertTrue(!w.getBlockState(at.west()).getValue(RIGHT) && !w.getBlockState(at.east()).getValue(LEFT),"stale connections");clearDrops(h);w.removeBlock(at.west(),false);w.removeBlock(at.east(),false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void eitherHalfReturnsExactlyOne(GameTestHelper h) {
        var at=h.absolutePos(P);var w=h.getLevel();for(var b:screens())for(var facing:Direction.Plane.HORIZONTAL)for(int half=0;half<2;half++) {panel(h,b,at,facing);w.destroyBlock(at.above(half),true);h.assertTrue(w.isEmptyBlock(at) && w.isEmptyBlock(at.above()) && drops(h,b)==1,"half drop count or orphan");clearDrops(h);}h.succeed();
    }
    @GameTest(template="empty") public static void removedFloorReturnsOne(GameTestHelper h) {
        var at=h.absolutePos(P);var w=h.getLevel();for(var b:screens()) {panel(h,b,at,Direction.NORTH);w.destroyBlock(at.below(),true);h.assertTrue(w.isEmptyBlock(at) && w.isEmptyBlock(at.above()) && drops(h,b)==1,"support orphan or duplicate");clearDrops(h);}h.succeed();
    }
    @GameTest(template="empty") public static void replacementDoesNotEraseDifferentBlock(GameTestHelper h) {
        var at=h.absolutePos(P);var w=h.getLevel();for(var b:screens()) {panel(h,b,at,Direction.NORTH);w.setBlock(at.above(),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);h.assertTrue(w.isEmptyBlock(at) && w.getBlockState(at.above()).is(Blocks.DIAMOND_BLOCK),"cleanup erased replacement");w.removeBlock(at.above(),false);}h.succeed();
    }
    @GameTest(template="empty") public static void transformsPreserveLocalConnections(GameTestHelper h) {
        for(var b:screens())for(var facing:Direction.Plane.HORIZONTAL) {var s=b.defaultBlockState().setValue(FACE,facing).setValue(LEFT,true);
            for(var rotation:Rotation.values()){var r=s.rotate(rotation);h.assertTrue(r.getValue(FACE)==rotation.rotate(facing) && r.getValue(LEFT) && !r.getValue(RIGHT),"rotation reversed hinges");}
            for(var mirror:Mirror.values()){var r=s.mirror(mirror);h.assertTrue(r.getValue(FACE)==mirror.mirror(facing) && r.getValue(LEFT)==(mirror==Mirror.NONE) && r.getValue(RIGHT)==(mirror!=Mirror.NONE),"mirror hinge handedness");}}h.succeed();
    }
    @GameTest(template="empty") public static void collisionIsThinAndNoIdleWork(GameTestHelper h) {
        var at=h.absolutePos(P);for(var b:screens())for(var face:Direction.Plane.HORIZONTAL)for(var half:DoubleBlockHalf.values()) {var s=b.defaultBlockState().setValue(FACE,face).setValue(HALF,half);var shape=s.getCollisionShape(h.getLevel(),at);
            var depth=face.getAxis()==Direction.Axis.Z?shape.bounds().getZsize():shape.bounds().getXsize();
            h.assertTrue(depth<=.57 && !s.hasBlockEntity() && !s.isRandomlyTicking() && s.getPistonPushReaction()==PushReaction.BLOCK,"full cube collision or idle work");}h.succeed();
    }
}
