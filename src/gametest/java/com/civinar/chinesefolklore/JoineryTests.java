package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class JoineryTests {
    static final List<String> RUNS = List.of("courtyard_wall","wall_cap","ridge", "peach_beam","peach_carved_beam",
            "dark_oak_beam","dark_oak_carved_beam","vermilion_beam","vermilion_carved_beam");
    static final Direction[] SIDES = {Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    static Block block(String name) {return BuiltInRegistries.BLOCK.getOptional(id(name)).orElseThrow();}

    @GameTest(template="empty") public static void survivalJunctions(GameTestHelper h) {
        var player=player(h);
        var world=h.getLevel();
        for (String name : RUNS) {
            Block b=block(name);
            h.setBlock(P.below(), Blocks.STONE);
            h.assertTrue(place(h,player,b,P.below(),Direction.UP) && player.getMainHandItem().isEmpty(), "place "+name);
            var original=h.getBlockState(P);
            for (int i=0;i<4;i++) {
                var d=SIDES[i];var cell=P.relative(d);
                h.setBlock(cell.below(), Blocks.STONE);
                h.assertTrue(place(h,player,b,cell.below(),Direction.UP) && player.getMainHandItem().isEmpty(), "cost "+name+d);
                var s=h.getBlockState(P);var adj=h.getBlockState(cell);
                h.assertTrue(JoinedRun.arms(s)==new int[]{5,3,7,15}[i],"join "+s);
                h.assertTrue(s.skipRendering(adj,d) && adj.skipRendering(s,d.getOpposite()),"inner faces "+s);
                h.assertTrue(!s.skipRendering(Blocks.AIR.defaultBlockState(),d),"missing exposed end "+s);
            }
            for (int i=0;i<4;i++) {
                var at=P.relative(SIDES[i]);world.destroyBlock(h.absolutePos(at),true,player);
                h.assertTrue(count(h,b)==i+1,"single drop "+name);
                if (i<3) h.assertTrue(JoinedRun.arms(h.getBlockState(P))==new int[]{14,12,10}[i],"stale joint "+name);
            }
            h.assertTrue(original==h.getBlockState(P),"free-end facing "+name);
            world.destroyBlock(h.absolutePos(P),true,player);
            h.assertTrue(count(h,b)==5,"lost or duplicated pieces "+name);
            drops(h).forEach(e->e.discard());
        }
        h.succeed();
    }

    @GameTest(template="empty") public static void geometryAndSaves(GameTestHelper h) {
        for (String name : RUNS) {
            var b=block(name);
            for (Direction face : SIDES) {
                var legacy=new CompoundTag(); var props=new CompoundTag();
                legacy.putString("Name",id(name).toString());props.putString("facing",face.getSerializedName());legacy.put("Properties",props);
                var loaded=NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),legacy);
                h.assertTrue(loaded==b.defaultBlockState().setValue(HORIZONTAL_FACING,face),"legacy "+legacy);
            }
            for (var s : b.getStateDefinition().getPossibleStates()) {
                var saved=NbtUtils.writeBlockState(s);
                h.assertTrue(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),saved)==s,"round trip "+s);
                VoxelShape shape=s.getCollisionShape(h.getLevel(),h.absolutePos(P));
                h.assertTrue(!shape.isEmpty() && !Shapes.joinIsNotEmpty(shape,s.getShape(h.getLevel(),h.absolutePos(P)),BooleanOp.NOT_SAME),"outline "+s);
                int mask=JoinedRun.arms(s);
                int y=name.equals("wall_cap")?6:name.equals("ridge")?5:8;
                for(int i=0;i<4;i++) {
                    var d=SIDES[i];int x=7+(d.getStepX()==0?0:d.getStepX()>0?8:-7);
                    int z=7+(d.getStepZ()==0?0:d.getStepZ()>0?8:-7);
                    boolean reaches=Shapes.joinIsNotEmpty(shape,Block.box(x,y,z,x+1,y+1,z+1),BooleanOp.AND);
                    h.assertTrue(reaches==((mask & 1<<i)!=0),"gap or phantom arm "+d+s);
                }
                h.assertTrue(JoinedRun.arms(s.rotate(Rotation.CLOCKWISE_90))==((mask<<1 | mask>>3)&15),"rotation "+s);
                h.assertTrue(JoinedRun.arms(s.mirror(Mirror.LEFT_RIGHT))==((mask&10) | (mask&1)<<2 | (mask&4)>>2),"mirror "+s);
                h.assertTrue(s.rotate(Rotation.CLOCKWISE_90).rotate(Rotation.COUNTERCLOCKWISE_90)==s &&
                        s.mirror(Mirror.FRONT_BACK).mirror(Mirror.FRONT_BACK)==s,"non-invertible "+s);
            }
        }
        h.succeed();
    }

    @GameTest(template="empty") public static void separateCoursesAndSuspendedLantern(GameTestHelper h) {
        var player=player(h);var w=h.getLevel();var center=P.above();
        for (String name : RUNS) {
            var b=block(name);h.setBlock(center,b);
            var original=h.getBlockState(center);
            for (String other : RUNS) if (!other.equals(name)) {
                h.setBlock(center.north(),block(other));
                h.assertTrue(h.getBlockState(center)==original,"cross-material joint "+name+" / "+other);
            }
            h.setBlock(center.north(),Blocks.AIR);
            if (!name.endsWith("beam")) continue;
            h.assertTrue(place(h,player,LANTERN.get(),center,Direction.DOWN),"hang "+name);
            var lamp=h.getBlockState(P);
            h.setBlock(center.north(),b);h.setBlock(center.east(),b);
            h.assertTrue(JoinedRun.arms(h.getBlockState(center))==3 && h.getBlockState(P)==lamp,"corner changed hook "+name);
            h.setBlock(center.north(),Blocks.AIR);h.setBlock(center.east(),Blocks.AIR);
            h.assertTrue(h.getBlockState(P)==lamp && drops(h).isEmpty(),"premature release "+name);
            w.destroyBlock(h.absolutePos(center),false);
            h.assertTrue(h.getBlockState(P).isAir() && count(h,LANTERN.get())==1,"support removed "+name);
            drops(h).forEach(e->e.discard());
        }
        h.succeed();
    }
}
