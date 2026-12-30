package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Courtyard.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static net.minecraft.world.InteractionHand.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class CourtyardTests {
    private static List<Block> stonework() {return List.of(LEFT.get(),RIGHT.get(),LAMP.get(),STOOL.get(),DisplayTable.STONE.get());}
    private static Player player(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);p.setPos(h.absolutePos(P).getCenter().add(0,0,3));return p;
    }
    private static void fill(Player p) {
        for(int i=0;i<p.getInventory().items.size();i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
    }
    private static int count(Player p,ItemLike item) {return p.getInventory().countItem(item.asItem());}
    private static boolean open(Player p,InteractionHand hand) {return SET.get().use(p.level(),p,hand).getResult().consumesAction();}
    private static boolean pair(Player p) {return count(p,LEFT.get())==1 && count(p,RIGHT.get())==1;}
    private static BlockHitResult top(BlockPos p) {return new BlockHitResult(Vec3.atBottomCenterOf(p).add(0,1,0),Direction.UP,p,false);}
    private static List<ItemEntity> drops(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(2));
    }
    private static boolean sit(GameTestHelper h,Player p) {
        var pos=h.absolutePos(P);return h.getBlockState(P).useWithoutItem(h.getLevel(),p,top(pos)).consumesAction();
    }
    private static void stool(GameTestHelper h) {h.setBlock(P.below(),Blocks.STONE);h.setBlock(P,STOOL.get());}

    @GameTest(template="empty") public static void tableAndPolishInEveryPosition(GameTestHelper h) {
        String b="bluestone";
        for(int row=0;row<2;row++) {
            var grid=new String[9];Arrays.fill(grid,"");Arrays.fill(grid,row*3,row*3+3,b);grid[row*3+4]=b;
            var table=craft(h,3,grid);
            h.assertTrue(table.is(DisplayTable.STONE.get().asItem()) && table.getCount()==1,"T must make a table");
            for(int col=0;col<2;col++) {
                Arrays.fill(grid,"");for(int k:new int[]{0,1,3,4})grid[row*3+col+k]=b;
                var polish=craft(h,3,grid);
                h.assertTrue(polish.is(BuiltInRegistries.ITEM.get(id("polished_bluestone"))) && polish.getCount()==4,"square must polish");
            }
        }h.succeed();
    }
    @GameTest(template="empty") public static void fourBlocksDoNotMakeTableInOtherShapes(GameTestHelper h) {
        var item=BuiltInRegistries.ITEM.get(id("bluestone"));var w=h.getLevel();
        var table=w.getRecipeManager().byKey(id("stone_table")).orElseThrow();
        for(int mask=0;mask<512;mask++)if(Integer.bitCount(mask)==4) {
            var grid=new ArrayList<ItemStack>();
            for(int i=0;i<9;i++)grid.add((mask&(1<<i))==0?ItemStack.EMPTY:new ItemStack(item));
            boolean valid=((CraftingRecipe)table.value()).matches(CraftingInput.of(3,3,grid),w);
            h.assertTrue(valid==(mask==23 || mask==184),"unexpected table pattern "+mask);
        }h.succeed();
    }
    @GameTest(template="empty") public static void kitLampAndStoolSurvivalRecipes(GameTestHelper h) {
        String b="bluestone",s="minecraft:stone_bricks";
        var kit=craft(h,3,s,s,s,s,"",s,s,s,s);var lamp=craft(h,3,"",b,"",b,"minecraft:torch",b,"",b,"");
        var stools=craft(h,2,"",b,"",b);
        h.assertTrue(kit.is(SET.get()) && kit.getCount()==1 && lamp.is(LAMP.get().asItem()) && lamp.getCount()==1 &&
                stools.is(STOOL.get().asItem()) && stools.getCount()==2,"stonework yields");h.succeed();
    }
    @GameTest(template="empty") public static void useKitAndRejectRepeatedRequest(GameTestHelper h) {
        var p=player(h);p.getInventory().selected=5;p.setItemInHand(MAIN_HAND,new ItemStack(SET.get()));
        h.assertTrue(open(p,MAIN_HAND) && pair(p) && count(p,SET.get())==0,"kit was not split");
        h.assertTrue(!open(p,MAIN_HAND) && pair(p) && drops(h).isEmpty(),"duplicate or dropped lion");h.succeed();
    }
    @GameTest(template="empty") public static void packedInventoryIsAtomic(GameTestHelper h) {
        var p=player(h);fill(p);p.setItemInHand(MAIN_HAND,new ItemStack(SET.get(),2));p.getInventory().setItem(23,ItemStack.EMPTY);
        h.assertTrue(!open(p,MAIN_HAND) && count(p,SET.get())==2 && p.getInventory().getItem(23).isEmpty() && drops(h).isEmpty(),"one free slot gave half a pair");
        p.setItemInHand(MAIN_HAND,new ItemStack(SET.get()));
        h.assertTrue(open(p,MAIN_HAND) && pair(p) && count(p,Items.STONE)==34*64,"last kit should free its own slot");h.succeed();
    }
    @GameTest(template="empty") public static void stackingRespectsNamesAndCapacity(GameTestHelper h) {
        var p=player(h);fill(p);p.setItemInHand(MAIN_HAND,new ItemStack(SET.get(),2));
        var named=new ItemStack(LEFT.get(),63);named.set(DataComponents.CUSTOM_NAME,Component.literal("守院"));
        p.getInventory().setItem(10,named);p.getInventory().setItem(11,new ItemStack(RIGHT.get(),63));
        h.assertTrue(!open(p,MAIN_HAND) && count(p,RIGHT.get())==63 && count(p,SET.get())==2,"merged named stack");
        p.getInventory().setItem(12,new ItemStack(LEFT.get(),63));
        h.assertTrue(open(p,MAIN_HAND) && p.getInventory().getItem(12).getCount()==64 && count(p,RIGHT.get())==64
                && p.getInventory().getItem(10)==named && count(p,SET.get())==1,"wrong merge or inventory mutation");
        h.assertFalse(open(p,MAIN_HAND),"overflowed full stacks");h.succeed();
    }
    @GameTest(template="empty") public static void offhandNeedsTwoRealSlots(GameTestHelper h) {
        var p=player(h);fill(p);p.setItemInHand(OFF_HAND,new ItemStack(SET.get()));p.getInventory().setItem(17,ItemStack.EMPTY);
        h.assertTrue(!open(p,OFF_HAND) && p.getOffhandItem().is(SET.get()) && p.getInventory().getItem(17).isEmpty(),"offhand partially unpacked");
        p.getInventory().setItem(18,ItemStack.EMPTY);
        h.assertTrue(open(p,OFF_HAND) && pair(p) && p.getOffhandItem().isEmpty() && p.getMainHandItem().getCount()==64,"offhand handoff");h.succeed();
    }
    @GameTest(template="empty") public static void creativeAndSpectatorKitRules(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.CREATIVE);p.getAbilities().instabuild=true;p.setItemInHand(MAIN_HAND,new ItemStack(SET.get()));
        h.assertTrue(open(p,MAIN_HAND) && pair(p) && count(p,SET.get())==1,"creative kit consumed");
        var viewer=h.makeMockPlayer(GameType.SPECTATOR);viewer.setItemInHand(MAIN_HAND,new ItemStack(SET.get()));
        h.assertTrue(!open(viewer,MAIN_HAND) && count(viewer,SET.get())==1 && count(viewer,LEFT.get())==0 && count(viewer,RIGHT.get())==0,"spectator unpacked");h.succeed();
    }
    @GameTest(template="empty") public static void fiveBlocksAllFacings(GameTestHelper h) {
        var p=player(h);var pos=h.absolutePos(P);h.setBlock(P.below(),Blocks.STONE);
        for(var b:stonework())for(var face:Direction.Plane.HORIZONTAL) {
            p.setYRot(face.getOpposite().toYRot());p.setItemInHand(MAIN_HAND,new ItemStack(b,2));
            var result=b.asItem().useOn(new UseOnContext(p,MAIN_HAND,top(pos.below())));
            var s=h.getBlockState(P);
            h.assertTrue(result.consumesAction() && s.is(b) && s.getValue(HORIZONTAL_FACING)==face && p.getMainHandItem().getCount()==1,"place "+b+face);
            h.assertTrue(s.rotate(Rotation.CLOCKWISE_90).getValue(HORIZONTAL_FACING)==face.getClockWise() && s.mirror(Mirror.FRONT_BACK).getValue(HORIZONTAL_FACING)==Mirror.FRONT_BACK.mirror(face),"structure transform");
            h.getLevel().removeBlock(pos,false);
        }h.succeed();
    }
    @GameTest(template="empty") public static void noSupportNoCharge(GameTestHelper h) {
        var p=player(h);var pos=h.absolutePos(P);h.setBlock(P.below(),Blocks.AIR);h.setBlock(P.north(),Blocks.STONE);
        for(var b:stonework()) {
            p.setItemInHand(MAIN_HAND,new ItemStack(b));var hit=new BlockHitResult(pos.getCenter().add(0,0,-.5),Direction.SOUTH,pos.north(),false);
            var result=b.asItem().useOn(new UseOnContext(p,MAIN_HAND,hit));
            h.assertTrue(!result.consumesAction() && h.getLevel().isEmptyBlock(pos) && p.getMainHandItem().is(b.asItem()),"wall held up "+b);
        }h.succeed();
    }
    @GameTest(template="empty") public static void singleRecoveryFromFloorOrBlock(GameTestHelper h) {
        var w=h.getLevel();var pos=h.absolutePos(P);
        for(var b:stonework())for(boolean floor:new boolean[]{false,true}) {
            h.setBlock(P.below(),Blocks.STONE);h.setBlock(P,b);w.destroyBlock(floor?pos.below():pos,!floor);w.destroyBlock(pos,true);
            var items=drops(h);h.assertTrue(w.isEmptyBlock(pos) && items.size()==1 && items.getFirst().getItem().is(b.asItem()) && items.getFirst().getItem().getCount()==1,"wrong drop "+b);
            items.forEach(Entity::discard);
        }h.succeed();
    }
    @GameTest(template="empty") public static void lionsRemainIndependent(GameTestHelper h) {
        h.setBlock(P.below(),Blocks.STONE);h.setBlock(P.east().below(),Blocks.STONE);h.setBlock(P,LEFT.get());h.setBlock(P.east(),RIGHT.get());
        h.getLevel().destroyBlock(h.absolutePos(P).below(),false);
        h.assertTrue(h.getBlockState(P.east()).is(RIGHT.get()) && drops(h).size()==1 && drops(h).getFirst().getItem().is(LEFT.get().asItem()),"lost second lion or recovered kit");h.succeed();
    }
    @GameTest(template="empty") public static void occupiedStoolAndBreakingWhileSeated(GameTestHelper h) {
        stool(h);var first=player(h);var other=player(h);var pos=h.absolutePos(P);
        h.assertTrue(sit(h,first) && !sit(h,other) && !other.isPassenger(),"shared a one-person stool");
        var seat=first.getVehicle();seat.tick();h.assertTrue(first.isPassenger() && !seat.save(new CompoundTag()),"seat expired or saved");
        h.getLevel().destroyBlock(pos.below(),false);
        h.assertTrue(!first.isPassenger() && seat.isRemoved() && drops(h).size()==1,"removed stool retained its rider");h.succeed();
    }
    @GameTest(template="empty") public static void stoolHasNoStaleOccupants(GameTestHelper h) {
        stool(h);var p=player(h);var other=player(h);h.assertTrue(sit(h,p),"could not sit");
        var seat=p.getVehicle();p.stopRiding();seat.tick();h.assertTrue(seat.isRemoved() && sit(h,other),"dismount left place reserved");
        var next=other.getVehicle();other.setHealth(0);next.tick();h.assertTrue(next.isRemoved() && !other.isPassenger(),"dead rider kept place");h.succeed();
    }
    @GameTest(template="empty") public static void stoolRejectsObstructionsAndSpectators(GameTestHelper h) {
        stool(h);var p=player(h);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));h.assertFalse(sit(h,p),"held item");
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.setShiftKeyDown(true);h.assertFalse(sit(h,p),"sneaking");p.setShiftKeyDown(false);
        h.assertFalse(sit(h,h.makeMockPlayer(GameType.SPECTATOR)),"spectator");h.setBlock(P.above(),Blocks.STONE);
        h.assertTrue(!sit(h,p) && h.getLevel().getEntitiesOfClass(Seating.Seat.class,new AABB(h.absolutePos(P))).isEmpty(),"low headroom");h.succeed();
    }
    @GameTest(template="empty") public static void pickaxeLightAndIdleCost(GameTestHelper h) {
        var w=h.getLevel();var pos=h.absolutePos(P);h.setBlock(P.below(),Blocks.STONE);
        for(var b:stonework()) {
            h.setBlock(P,b);var s=h.getBlockState(P);
            h.assertTrue(s.is(BlockTags.MINEABLE_WITH_PICKAXE) && !s.is(BlockTags.MINEABLE_WITH_AXE) && s.requiresCorrectToolForDrops(),"stone tool tag");
            h.assertTrue(s.getLightEmission(w,pos)==(b==LAMP.get()?14:0) && SpringFestival.lamp(s)==0,"light or festival credit");
            h.assertTrue(!s.isRandomlyTicking() && s.getPistonPushReaction()==PushReaction.BLOCK && s.hasBlockEntity()==(b==DisplayTable.STONE.get()),"unnecessary idle work");
        }
        h.assertTrue(DisplayTable.STONE.get().getTicker(w,h.getBlockState(P),DisplayTable.CONTENTS.get())==null,"idle table ticker");h.succeed();
    }
}
