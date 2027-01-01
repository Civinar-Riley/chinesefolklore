package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import static com.civinar.chinesefolklore.JoineryTests.block;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class ArchitectureTests {
    static final List<String> WOOD=List.of("peach","dark_oak","vermilion");
    static final List<String> POSTS=List.of("pillar","capital","dougong");
    static BooleanProperty link(Direction d) {return switch(d) {
        case NORTH->NORTH;case EAST->EAST;case SOUTH->SOUTH;case WEST->WEST;case UP->UP;case DOWN->DOWN;};}
    static boolean contact(BlockState a,BlockState b,Direction side,GameTestHelper h) {
        return Shapes.joinIsNotEmpty(a.getCollisionShape(h.getLevel(),h.absolutePos(P)).getFaceShape(side),
                b.getCollisionShape(h.getLevel(),h.absolutePos(P)).getFaceShape(side.getOpposite()),BooleanOp.AND);
    }
    @GameTest(template="empty") public static void survivalBeamToPostBothOrders(GameTestHelper h) {
        var player=player(h);player.setPos(h.absolutePos(P.above(5)).getCenter());
        int cases=0;
        for(var wood:WOOD) for(var post:POSTS) for(var beam:List.of("beam","carved_beam"))
            for(var side:Direction.Plane.HORIZONTAL) for(boolean postFirst:List.of(true,false)) {
                var cell=P.relative(side);h.setBlock(P,Blocks.AIR);h.setBlock(cell,Blocks.AIR);
                h.setBlock(P.below(),Blocks.STONE);h.setBlock(cell.below(),Blocks.STONE);
                var pb=block(wood+"_"+post);var bb=block(wood+"_"+beam);
                if(postFirst) {h.assertTrue(place(h,player,pb,P.below(),Direction.UP),"place post");
                    h.assertTrue(place(h,player,bb,cell.below(),Direction.UP),"place beam");}
                else {h.assertTrue(place(h,player,bb,cell.below(),Direction.UP),"place beam first");
                    h.assertTrue(place(h,player,pb,P.below(),Direction.UP),"place post second");}
                var a=h.getBlockState(P);var b=h.getBlockState(cell);
                h.assertTrue(player.getMainHandItem().isEmpty() && a.getValue(link(side)) && b.getValue(link(side.getOpposite())),"joint state "+wood+post+beam+side+postFirst);
                h.assertTrue(contact(a,b,side,h),"air seam "+a+b);
                h.setBlock(cell,Blocks.AIR);h.assertFalse(h.getBlockState(P).getValue(link(side)),"stale tenon");
                h.setBlock(P,Blocks.AIR);cases++;
            }
        System.out.println("FOLKLORE_TIMBER_JOINTS_OK survival_cases="+cases);h.succeed();
    }
    @GameTest(template="empty") public static void verticalBeamSeatsAndRoofSupport(GameTestHelper h) {
        for(var wood:WOOD) for(var beam:List.of("beam","carved_beam")) for(var post:POSTS) {
            h.setBlock(P,block(wood+"_"+beam));
            for(var side:List.of(Direction.UP,Direction.DOWN)) {
                h.setBlock(P.relative(side),block(wood+"_"+post));var a=h.getBlockState(P);var b=h.getBlockState(P.relative(side));
                h.assertTrue(a.getValue(link(side)) && contact(a,b,side,h),"vertical seam "+wood+beam+post+side);
                h.setBlock(P.relative(side),Blocks.AIR);h.assertFalse(h.getBlockState(P).getValue(link(side)),"stale seat");
            }
        }
        h.setBlock(P,block("vermilion_carved_beam"));h.setBlock(P.above(),block("roof_tile_stairs"));
        h.assertTrue(h.getBlockState(P).getValue(UP) && contact(h.getBlockState(P),h.getBlockState(P.above()),Direction.UP,h),"roof seat");h.succeed();
    }
    @GameTest(template="empty") public static void noCrossTimberTenons(GameTestHelper h) {
        for(var wood:WOOD) for(var other:WOOD) if(!wood.equals(other)) {
            h.setBlock(P,block(wood+"_pillar"));h.setBlock(P.east(),block(other+"_carved_beam"));
            h.assertFalse(h.getBlockState(P).getValue(EAST) || h.getBlockState(P.east()).getValue(WEST),"mixed timber joint");
            h.setBlock(P.east(),Blocks.AIR);
        }h.succeed();
    }
    @GameTest(template="empty") public static void basesTouchColumns(GameTestHelper h) {
        for(var base:List.of("round_base","square_base")) for(var wood:WOOD) for(var face:Direction.Plane.HORIZONTAL) {
            var a=block(base).defaultBlockState();var b=block(wood+"_pillar").defaultBlockState().setValue(HORIZONTAL_FACING,face);
            h.assertTrue(contact(a,b,Direction.UP,h),"floating column "+base+wood+face);
        }h.succeed();
    }
    @GameTest(template="empty") public static void roofFlashingEavesAndFinials(GameTestHelper h) {
        var player=player(h);player.setPos(h.absolutePos(P.above(5)).getCenter());
        for(var face:Direction.Plane.HORIZONTAL) {
            var ridge=block("sloping_ridge").defaultBlockState().setValue(HORIZONTAL_FACING,face);
            var stairs=block("roof_tile_stairs").defaultBlockState().setValue(HORIZONTAL_FACING,face.getOpposite());
            h.assertTrue(contact(ridge,stairs,face.getClockWise(),h),"ridge to stair "+face);
            var eave=block("eave_tile").defaultBlockState().setValue(HORIZONTAL_FACING,face);
            var upturn=block("upturned_eave").defaultBlockState().setValue(HORIZONTAL_FACING,face);
            h.assertTrue(contact(eave,upturn,face.getClockWise(),h),"eave corner "+face);
            h.assertTrue(contact(upturn,ridge,face.getOpposite(),h),"eave to slope "+face);
            h.setBlock(P,block("chiwen").defaultBlockState().setValue(HORIZONTAL_FACING,face));
            h.setBlock(P.relative(face).below(),Blocks.STONE);
            h.assertTrue(place(h,player,block("ridge"),P.relative(face).below(),Direction.UP),"place ridge next to chiwen");
            var run=h.getBlockState(P.relative(face));
            h.assertTrue(run.getValue(link(face.getOpposite())) && contact(h.getBlockState(P),run,face,h),"chiwen socket "+face);
            h.setBlock(P.relative(face),Blocks.AIR);h.setBlock(P,Blocks.AIR);
        }h.succeed();
    }
    @GameTest(template="empty") public static void supportStatesRotateMirrorAndSave(GameTestHelper h) {
        int states=0;
        for(var wood:WOOD) for(var post:POSTS) for(var s:block(wood+"_"+post).getStateDefinition().getPossibleStates()) {
            h.assertTrue(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),NbtUtils.writeBlockState(s))==s,"post save");
            h.assertTrue(s.rotate(Rotation.CLOCKWISE_90).rotate(Rotation.COUNTERCLOCKWISE_90)==s,"post rotation");
            for(var d:Direction.Plane.HORIZONTAL) {
                h.assertTrue(s.rotate(Rotation.CLOCKWISE_90).getValue(link(d.getClockWise()))==s.getValue(link(d)),"turned tenon");
                h.assertTrue(s.mirror(Mirror.LEFT_RIGHT).getValue(link(Mirror.LEFT_RIGHT.mirror(d)))==s.getValue(link(d)),"mirrored tenon");
            }states++;
        }System.out.println("FOLKLORE_SUPPORT_STATES_OK states="+states);h.succeed();
    }
    @GameTest(template="empty") public static void templeBasesStandOnIntactFloor(GameTestHelper h) {
        var template=h.getLevel().getStructureManager().get(id("taoist_temple/courtyard")).orElseThrow();
        var data=template.save(new CompoundTag());var palette=data.getList("palette",Tag.TAG_COMPOUND);
        Map<BlockPos,BlockState> cells=new HashMap<>();
        for(var entry:data.getList("blocks",Tag.TAG_COMPOUND)) {
            var n=(CompoundTag)entry;var xyz=n.getList("pos",Tag.TAG_INT);
            cells.put(new BlockPos(xyz.getInt(0),xyz.getInt(1),xyz.getInt(2)),
                NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),palette.getCompound(n.getInt("state"))));
        }
        int bases=0;
        for(var e:cells.entrySet()) if(e.getValue().is(block("round_base"))) {
            var pos=e.getKey();h.assertTrue(pos.getY()==2 && cells.get(pos.below()).is(block("polished_bluestone"))
                    && cells.get(pos.above()).is(block("vermilion_pillar")),"buried temple base "+pos);bases++;
        }
        h.assertTrue(bases==36,"missing temple bases: "+bases);
        System.out.println("FOLKLORE_TEMPLE_BASES_OK bases="+bases+" floor=1 base=2 column=3");h.succeed();
    }
    @GameTest(template="empty") public static void oldSavedConnectionsRefreshWithoutMovingBlocks(GameTestHelper h) {
        var w=h.getLevel();var p=h.absolutePos(P);
        var pillar=block("vermilion_pillar").defaultBlockState();var beam=block("vermilion_carved_beam").defaultBlockState();
        // Known shapes suppress placement updates, reproducing states read directly from an old chunk.
        w.setBlock(p,pillar,18);w.setBlock(p.east(),beam,18);w.setBlock(p.east().above(),block("roof_tile_stairs").defaultBlockState(),18);
        h.assertFalse(w.getBlockState(p).getValue(EAST) || w.getBlockState(p.east()).getValue(WEST),"legacy premise");
        long start=System.nanoTime();ArchitectureConnections.refresh(w,w.getChunkAt(p),null);
        ArchitectureConnections.refresh(w,w.getChunkAt(p.east()),Direction.WEST);long elapsed=System.nanoTime()-start;
        h.assertTrue(w.getBlockState(p).is(pillar.getBlock()) && w.getBlockState(p).getValue(EAST)
                && w.getBlockState(p.east()).is(beam.getBlock()) && w.getBlockState(p.east()).getValue(WEST)
                && w.getBlockState(p.east()).getValue(UP),"legacy joints not refreshed");
        h.assertTrue(ArchitectureConnections.refresh(w,w.getChunkAt(p),null)==0,"unchanged blocks rewritten");
        System.out.println("FOLKLORE_ARCHITECTURE_OLD_STATES_OK moved=0 repeat_writes=0 elapsed_ns="+elapsed);h.succeed();
    }
}
