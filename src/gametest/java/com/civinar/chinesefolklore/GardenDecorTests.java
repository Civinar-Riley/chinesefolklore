package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.GardenDecor.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class GardenDecorTests {
    static Player player(GameTestHelper h) {
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setPos(h.absolutePos(P).getCenter().add(0,0,2));
        return p;
    }
    static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(pos.getCenter().relative(face,.5), face, pos, false);
    }
    static boolean place(GameTestHelper h, Player p, Block block, BlockPos base, Direction face) {
        p.setItemInHand(MAIN_HAND, new ItemStack(block));
        var click = hit(h.absolutePos(base), face);
        return p.getMainHandItem().useOn(new UseOnContext(p, MAIN_HAND, click)).consumesAction();
    }
    static List<ItemEntity> drops(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(P)).inflate(3));
    }
    static int count(GameTestHelper h, net.minecraft.world.level.ItemLike item) {
        return drops(h).stream().map(ItemEntity::getItem).filter(s -> s.is(item.asItem())).mapToInt(ItemStack::getCount).sum();
    }
    @GameTest(template="empty") public static void fiveRecipes(GameTestHelper h) {
        String c="minecraft:copper_ingot", s="minecraft:string", b="minecraft:bamboo";
        h.assertTrue(ItemStack.matches(craft(h,3,s,s,s,b,b,b,b,b,b),new ItemStack(BLIND.get(),2)),"two blinds");
        h.assertTrue(ItemStack.matches(craft(h,3,c,"minecraft:gold_nugget",c,c,"",c,c,"",c),new ItemStack(BELL.get())),"bell");
        h.assertTrue(ItemStack.matches(craft(h,3,c,s,c,"",s,"","","minecraft:paper",""),new ItemStack(CHIME.get())),"chime");
        h.assertTrue(ItemStack.matches(craft(h,3,"",c,"",c,"minecraft:mossy_cobblestone",c,"",c,""),new ItemStack(CENSER.get())),"censer");
        for (String wood : List.of("peach_planks","minecraft:dark_oak_planks","minecraft:bamboo_planks"))
            h.assertTrue(ItemStack.matches(craft(h,3,"","minecraft:stick","",wood,wood,wood,"",wood,""),new ItemStack(FISH.get())),"fish " + wood);
        h.succeed();
    }
    @GameTest(template="empty") public static void modBeamsSupportAllHangingFittings(GameTestHelper h) {
        var p = player(h);
        for (var wood : List.of("peach", "dark_oak", "vermilion")) for (var part : List.of("_beam", "_carved_beam")) {
            var beam = BuiltInRegistries.BLOCK.get(id(wood + part));
            for (Direction facing : Direction.Plane.HORIZONTAL) for (var fitting : List.of(BLIND.get(),BELL.get(),CHIME.get())) {
                h.setBlock(P.above(),beam.defaultBlockState().setValue(FACE,facing));
                h.assertTrue(place(h,p,fitting,P.above(),Direction.DOWN) && h.getBlockState(P).is(fitting)
                        && h.getBlockState(P).getValue(BEAM) && p.getMainHandItem().isEmpty(), fitting + " cannot hang under " + beam + " " + facing);
                h.getLevel().destroyBlock(h.absolutePos(P.above()),false);
                h.assertTrue(h.getBlockState(P).isAir() && count(h,fitting)==1,"support removal " + fitting);
                drops(h).forEach(Entity::discard);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void adaptHookWhenSupportChanges(GameTestHelper h) {
        var p=player(h); h.setBlock(P.above(),Blocks.STONE);
        h.assertTrue(place(h,p,BLIND.get(),P.above(),Direction.DOWN),"initial placement"); h.useBlock(P,p);
        h.setBlock(P.above(),BuiltInRegistries.BLOCK.get(id("vermilion_carved_beam")));
        h.assertTrue(h.getBlockState(P).getValue(BEAM) && h.getBlockState(P).getValue(OPEN),"lost hook or roll");
        h.setBlock(P.above(),Blocks.DARK_OAK_PLANKS);
        h.assertTrue(!h.getBlockState(P).getValue(BEAM) && h.getBlockState(P).getValue(OPEN) && drops(h).isEmpty(),"stale hook");
        h.succeed();
    }
    @GameTest(template="empty") public static void noFloatingFittings(GameTestHelper h) {
        var p = player(h);
        h.setBlock(P.north(),Blocks.STONE);
        for (var block : List.of(BLIND.get(),BELL.get(),CHIME.get(),FISH.get(),CENSER.get())) {
            h.assertTrue(!place(h,p,block,P.north(),Direction.SOUTH) && h.getBlockState(P).isAir()
                    && p.getMainHandItem().is(block.asItem()),"floating " + block);
        }
        h.setBlock(P.above(),Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,
                net.minecraft.world.level.block.state.properties.SlabType.TOP));
        h.assertTrue(!place(h,p,BELL.get(),P.above(),Direction.DOWN),"unsupported upper slab");
        h.succeed();
    }
    @GameTest(template="empty") public static void hangingDirectionAndRecovery(GameTestHelper h) {
        var p = player(h); var w = h.getLevel(); var pos = h.absolutePos(P);
        for (var block : List.of(BLIND.get(),BELL.get(),CHIME.get())) for (var facing : Direction.Plane.HORIZONTAL) {
            h.setBlock(P.above(),Blocks.OAK_PLANKS);
            p.setYRot(facing.getOpposite().toYRot());
            h.assertTrue(place(h,p,block,P.above(),Direction.DOWN) && p.getMainHandItem().isEmpty(),"placement");
            var s = h.getBlockState(P);
            h.assertTrue(!s.getValue(BEAM) && s.getValue(FACE)==facing && s.rotate(Rotation.CLOCKWISE_90).getValue(FACE)==facing.getClockWise()
                    && s.mirror(Mirror.FRONT_BACK).getValue(FACE)==Mirror.FRONT_BACK.mirror(facing),"orientation " + facing);
            w.destroyBlock(pos.above(),false); w.destroyBlock(pos,true);
            h.assertTrue(w.isEmptyBlock(pos) && drops(h).size()==1 && count(h,block)==1,"lost or doubled fitting");
            drops(h).forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void neighbouringBlindsOperateIndependently(GameTestHelper h) {
        var p = player(h); var w = h.getLevel(); var pos = h.absolutePos(P);
        for (var at : List.of(P,P.east())) { h.setBlock(at.above(),Blocks.STONE); h.setBlock(at,BLIND.get()); }
        var closed = h.getBlockState(P);
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK)); h.useBlock(P,p);
        h.assertTrue(h.getBlockState(P)==closed && closed.getCollisionShape(w,pos).isEmpty(),"stick toggled blind or solid cloth");
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY); h.useBlock(P,p);
        var roll = h.getBlockState(P);
        h.assertTrue(roll.getValue(OPEN) && roll.getShape(w,pos).min(Direction.Axis.Y)==.75 && roll.getCollisionShape(w,pos).isEmpty()
                && h.getBlockState(P.east())==closed,"roll or neighbour");
        h.useBlock(P,p); h.assertTrue(h.getBlockState(P)==closed,"lower blind");
        h.succeed();
    }
    @GameTest(template="empty") public static void strikeAndRecover(GameTestHelper h) {
        var p = player(h); var w = h.getLevel();
        var instruments = List.of(BELL.get(),CHIME.get(),FISH.get());
        for (int i=0;i<3;i++) {
            var block=instruments.get(i); var at=P.offset(i-1,0,0); var pos=h.absolutePos(at);
            h.setBlock(block==FISH.get()?at.below():at.above(),Blocks.STONE); h.setBlock(at,block);
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.PAPER)); h.useBlock(at,p);
            h.assertTrue(!h.getBlockState(at).getValue(RINGING),"wrong striker");
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,3)); h.useBlock(at,p);
            h.assertTrue(h.getBlockState(at).getValue(RINGING) && p.getMainHandItem().getCount()==3
                    && w.getBlockTicks().hasScheduledTick(pos,block),"missed strike " + block);
            h.runAfterDelay(block.cooldown-2,()->{
                p.setItemInHand(MAIN_HAND,ItemStack.EMPTY); h.useBlock(at,p);
                h.assertTrue(h.getBlockState(at).getValue(RINGING),"premature return " + block);
            });
            h.runAfterDelay(block.cooldown+1,()->{
                h.assertTrue(!h.getBlockState(at).getValue(RINGING),"repeat extended cooldown " + block);
                p.setItemInHand(MAIN_HAND,ItemStack.EMPTY); h.useBlock(at,p);
                h.assertTrue(h.getBlockState(at).getValue(RINGING),"empty hand " + block);
            });
        }
        h.runAfterDelay(27,h::succeed);
    }
    @GameTest(template="empty") public static void toolsCollisionAndIdleCost(GameTestHelper h) {
        var w=h.getLevel(); var pos=h.absolutePos(P);
        for (var b : List.of(BLIND.get(),BELL.get(),CHIME.get(),FISH.get(),CENSER.get())) {
            boolean wood=b==FISH.get() || b==BLIND.get();
            for (var s : b.getStateDefinition().getPossibleStates()) {
                h.assertTrue(s.is(wood?BlockTags.MINEABLE_WITH_AXE:BlockTags.MINEABLE_WITH_PICKAXE)
                        && s.requiresCorrectToolForDrops()!=wood && !s.isRandomlyTicking() && s.hasBlockEntity()==(b==CENSER.get())
                        && s.getPistonPushReaction()==PushReaction.BLOCK,"tool or ticking " + s);
                h.assertTrue(s.getCollisionShape(w,pos).isEmpty()==(b==BLIND.get() || b==CHIME.get()),"collision " + s);
                if (b==CENSER.get()) {
                    var shape=s.getShape(w,pos); boolean stick=s.getValue(TableCenser.STAGE)==TableCenser.LIT || s.getValue(TableCenser.STAGE)==TableCenser.READY;
                    h.assertTrue((shape.max(Direction.Axis.Y)>s.getCollisionShape(w,pos).max(Direction.Axis.Y))==stick
                            && shape.max(Direction.Axis.X)-shape.min(Direction.Axis.X)==(s.getValue(FACE).getAxis()==Direction.Axis.Z?.75:.625), "stick shape " + s);
                    h.assertTrue(CENSER.get().getTicker(w,s,INCENSE_HOLDER.get())==null,"idle censer ticker");
                }
            }
        }
        h.succeed();
    }
}
