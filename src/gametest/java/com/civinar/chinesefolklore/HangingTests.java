package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.FestiveHanging.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.GardenDecor.FACE;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class HangingTests {
    private static List<FestiveHanging> pieces() { return List.of(KNOT.get(), SILK.get(), STREAMERS.get()); }
    private static void recovered(GameTestHelper h, FestiveHanging piece) {
        var w = h.getLevel();
        h.assertTrue(h.getBlockState(P).isAir(), "still present: " + piece);
        w.destroyBlock(h.absolutePos(P), true);
        h.assertTrue(drops(h).size() == 1 && count(h,piece) == 1, "recovery: " + piece);
        drops(h).forEach(Entity::discard);
    }
    @GameTest(template="empty") public static void cordClothAndThreePatterns(GameTestHelper h) {
        var r = "red_cord";
        var string = "minecraft:string";
        var cloth = BuiltInRegistries.ITEM.get(id("scarlet_cloth"));
        h.assertTrue(ItemStack.matches(craft(h,2,string,"minecraft:red_dye"),new ItemStack(Rites.CORD.get(),4)), "cord");
        h.assertTrue(ItemStack.matches(craft(h,3,"minecraft:red_wool",string,"minecraft:red_wool"),new ItemStack(cloth,4)), "cloth");
        h.assertTrue(ItemStack.matches(craft(h,3,"",r,"",r,r,r,"",r,""),new ItemStack(KNOT.get(),2)), "knots");
        for (var out : List.of(craft(h,2,r,"scarlet_cloth"),craft(h,1,"scarlet_cloth",r)))
            h.assertTrue(ItemStack.matches(out,new ItemStack(SILK.get(),4)), "silk");
        h.assertTrue(ItemStack.matches(craft(h,3,"red_silk",string,"red_silk"),new ItemStack(STREAMERS.get(),2)), "streamers");
        h.succeed();
    }
    @GameTest(template="empty") public static void wallUsesClickedSide(GameTestHelper h) {
        var p = player(h);
        for (var face : Direction.Plane.HORIZONTAL) for (var piece : pieces()) {
            var wall = P.relative(face.getOpposite());
            h.setBlock(wall, Blocks.BRICKS);
            p.setYRot(face.toYRot());
            h.assertTrue(place(h,p,piece,wall,face) && p.getMainHandItem().isEmpty(), "wall placement");
            var s = h.getBlockState(P);
            h.assertTrue(s.is(piece) && s.getValue(FACE) == face && s.getValue(MOUNT) == Mount.WALL, "face " + face);
            var bounds = s.getShape(h.getLevel(),h.absolutePos(P)).bounds();
            var axis = face.getAxis();
            h.assertTrue(face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? bounds.min(axis) == 0 : bounds.max(axis) == 1,
                    "outline detached from wall " + face);
            h.getLevel().destroyBlock(h.absolutePos(wall),false);
            recovered(h,piece);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void allSixBeamsAndBothAxes(GameTestHelper h) {
        var p = player(h);
        for (String wood : List.of("peach","dark_oak","vermilion")) for (String suffix : List.of("_beam","_carved_beam")) {
            var beam = BuiltInRegistries.BLOCK.get(id(wood+suffix));
            for (var face : Direction.Plane.HORIZONTAL) for (var piece : pieces()) {
                h.setBlock(P.above(),beam.defaultBlockState().setValue(FACE,face));
                p.setYRot(face.getOpposite().toYRot());
                h.assertTrue(place(h,p,piece,P.above(),Direction.DOWN),"beam placement");
                var s = h.getBlockState(P);
                h.assertTrue(s.is(piece) && s.getValue(MOUNT) == Mount.BEAM && s.getValue(FACE) == face, "anchor " + s);
                h.getLevel().destroyBlock(h.absolutePos(P.above()),false);
                recovered(h,piece);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void hookFollowsBeamReplacement(GameTestHelper h) {
        var p = player(h);
        for (var piece : pieces()) {
            h.setBlock(P.above(),Blocks.STONE);
            h.assertTrue(place(h,p,piece,P.above(),Direction.DOWN),"solid ceiling");
            var s = h.getBlockState(P);
            h.assertTrue(s.getValue(MOUNT) == Mount.CEILING, "unexpected hook");
            h.setBlock(P.above(),BuiltInRegistries.BLOCK.get(id("vermilion_carved_beam")));
            h.assertTrue(h.getBlockState(P) == s.setValue(MOUNT,Mount.BEAM), "missing hook");
            h.setBlock(P.above(),Blocks.OAK_PLANKS);
            h.assertTrue(h.getBlockState(P) == s && drops(h).isEmpty(), "stale hook or early drop");
            h.getLevel().destroyBlock(h.absolutePos(P),true);
            recovered(h,piece);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void noFloorOrInadequateSupport(GameTestHelper h) {
        var p = player(h);
        h.setBlock(P.below(),Blocks.STONE);
        h.setBlock(P.above(),Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
        h.setBlock(P.north(),Blocks.OAK_FENCE);
        for (var side : List.of(Direction.UP,Direction.DOWN,Direction.SOUTH)) for (var piece : pieces()) {
            h.assertTrue(!place(h,p,piece,P.relative(side.getOpposite()),side) && h.getBlockState(P).isAir()
                    && p.getMainHandItem().is(piece.asItem()) && drops(h).isEmpty(), "invalid anchor " + side);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void wallAndCeilingDoNotStealEachOthersAnchor(GameTestHelper h) {
        var p = player(h);
        for (var piece : pieces()) {
            h.setBlock(P.above(),Blocks.STONE); h.setBlock(P.north(),Blocks.BRICKS);
            h.assertTrue(place(h,p,piece,P.north(),Direction.SOUTH),"wall first");
            h.setBlock(P.above(),Blocks.OAK_PLANKS);
            h.assertTrue(h.getBlockState(P).getValue(MOUNT) == Mount.WALL, "ceiling took wall piece");
            h.getLevel().destroyBlock(h.absolutePos(P.north()),false);
            recovered(h,piece);
            h.assertTrue(place(h,p,piece,P.above(),Direction.DOWN),"ceiling first");
            h.setBlock(P.north(),Blocks.BRICKS);
            h.assertTrue(h.getBlockState(P).getValue(MOUNT) == Mount.CEILING, "wall took ceiling piece");
            h.getLevel().destroyBlock(h.absolutePos(P.above()),false);
            recovered(h,piece);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void contiguousRowsRecoverIndividually(GameTestHelper h) {
        var p = player(h); var w = h.getLevel();
        for (var piece : List.of(SILK.get(),STREAMERS.get())) {
            var row = List.of(P.west(),P,P.east());
            for (var pos : row) {
                h.setBlock(pos.above(),Blocks.OAK_PLANKS);
                h.assertTrue(place(h,p,piece,pos.above(),Direction.DOWN),"row " + pos);
            }
            w.destroyBlock(h.absolutePos(P.above()),false);
            h.assertTrue(h.getBlockState(P.east()).is(piece) && h.getBlockState(P.west()).is(piece),"neighbour lost");
            recovered(h,piece);
            for (var pos : row) w.destroyBlock(h.absolutePos(pos),true);
            h.assertTrue(count(h,piece)==2 && drops(h).size()==2, "row returned wrong count");
            drops(h).forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void offhandAndCreativePlacement(GameTestHelper h) {
        h.setBlock(P.north(),Blocks.BRICKS);
        for (var mode : List.of(GameType.SURVIVAL,GameType.CREATIVE)) {
            var p = h.makeMockPlayer(mode);
            // makeMockPlayer overrides isCreative(), but does not set the ability used by ItemStack.consume.
            mode.updatePlayerAbilities(p.getAbilities());
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK));
            for (var piece : pieces()) {
                p.setItemInHand(OFF_HAND,new ItemStack(piece,2));
                var click = hit(h.absolutePos(P.north()),Direction.SOUTH);
                var result = p.getOffhandItem().useOn(new UseOnContext(p,OFF_HAND,click));
                h.assertTrue(result.consumesAction() && h.getBlockState(P).is(piece), "offhand placement " + mode + piece);
                h.assertTrue(ItemStack.matches(p.getMainHandItem(),new ItemStack(Items.STICK)), "main hand changed " + mode);
                h.assertTrue(ItemStack.matches(p.getOffhandItem(),new ItemStack(piece,mode.isCreative()?2:1)),
                        "offhand cost " + mode + " got " + p.getOffhandItem());
                h.getLevel().destroyBlock(h.absolutePos(P),false);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void mountRotationAndNoFestivalCredit(GameTestHelper h) {
        for (var piece : pieces()) for (var s : piece.getStateDefinition().getPossibleStates()) {
            var face = s.getValue(FACE);
            var mount = s.getValue(MOUNT);
            for (var r : Rotation.values()) h.assertTrue(s.rotate(r) == s.setValue(FACE,r.rotate(face)),"rotation " + s);
            for (var m : Mirror.values()) h.assertTrue(s.mirror(m) == s.setValue(FACE,m.mirror(face)),"mirror " + s);
            h.assertTrue(s.getCollisionShape(h.getLevel(),h.absolutePos(P)).isEmpty() && !s.hasBlockEntity()
                    && !s.isRandomlyTicking() && s.getPistonPushReaction()==PushReaction.DESTROY, "non-solid fitting " + mount);
            h.assertTrue(SpringFestival.lamp(s)==0 && Rites.litCandles(s)==0, "decoration counted as ritual light");
        }
        h.succeed();
    }
}
