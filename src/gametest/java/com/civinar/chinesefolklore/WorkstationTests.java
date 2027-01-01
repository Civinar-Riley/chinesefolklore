package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class WorkstationTests {
    static List<Block> stations() {return List.of(Fuzhou.TABLE.get(),Economy.MINT.get());}
    static void visibleNeighbours(BlockState state,net.minecraft.world.level.Level level,BlockPos pos) {
        for(var side:Direction.values()) {
            var neighbour=pos.relative(side);
            if(!Block.shouldRenderFace(Blocks.DARK_OAK_PLANKS.defaultBlockState(),level,neighbour,side.getOpposite(),pos))
                throw new IllegalStateException("Workstation hid neighbouring face: "+state+" "+side);
        }
    }
    @GameTest(template="empty") public static void placedStationsKeepFloorAndWallsVisible(GameTestHelper h) {
        var p=player(h);p.setPos(h.absolutePos(P.above(4)).getCenter());int cases=0;
        for(var block:stations()) for(var facing:Direction.Plane.HORIZONTAL) {
            h.setBlock(P,Blocks.AIR);h.setBlock(P.below(),Blocks.DARK_OAK_PLANKS);
            p.setYRot(facing.getOpposite().toYRot());
            h.assertTrue(place(h,p,block,P.below(),Direction.UP) && p.getMainHandItem().isEmpty(),"survival placement "+block);
            for(var state:block.getStateDefinition().getPossibleStates()) {
                h.setBlock(P,state);
                visibleNeighbours(state,h.getLevel(),h.absolutePos(P));cases++;
            }
        }
        System.out.println("FOLKLORE_WORKSTATION_FACES_OK placed_states="+cases+" adjacent_faces="+(cases*6));h.succeed();
    }
    private static VoxelShape model(String name,int turns) throws Exception {
        try(var input=ChineseFolklore.class.getResourceAsStream("/assets/"+ID+"/models/block/"+name+".json");
            var reader=new InputStreamReader(input,StandardCharsets.UTF_8)) {
            var elements=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements");
            var result=Shapes.empty();
            for(var element:elements) {
                var object=element.getAsJsonObject();var a=object.getAsJsonArray("from");var b=object.getAsJsonArray("to");
                double x=a.get(0).getAsDouble(),z=a.get(2).getAsDouble(),X=b.get(0).getAsDouble(),Z=b.get(2).getAsDouble();
                for(int t=0;t<turns;t++) {double next=16-Z,end=16-z;z=x;Z=X;x=next;X=end;}
                result=Shapes.or(result,Block.box(x,a.get(1).getAsDouble(),z,X,b.get(1).getAsDouble(),Z));
            }
            return result;
        }
    }
    @GameTest(template="empty") public static void collisionAndSelectionMatchModelResources(GameTestHelper h) throws Exception {
        int states=0;
        for(var block:stations()) for(var state:block.getStateDefinition().getPossibleStates()) {
            h.setBlock(P,state);
            int turn=state.hasProperty(HORIZONTAL_FACING)?switch(state.getValue(HORIZONTAL_FACING)) {
                case EAST->1;case SOUTH->2;case WEST->3;default->0;}:0;
            String name=block==Fuzhou.TABLE.get()?"talisman_table":"coin_mint"+(state.getValue(LIT)?"_lit":"");
            var expected=model(name,turn);var world=h.getLevel();var pos=h.absolutePos(P);
            h.assertFalse(Shapes.joinIsNotEmpty(expected,state.getShape(world,pos),BooleanOp.NOT_SAME),"selection/model mismatch "+state);
            h.assertFalse(Shapes.joinIsNotEmpty(expected,state.getCollisionShape(world,pos),BooleanOp.NOT_SAME),"collision/model mismatch "+state);
            states++;
        }
        System.out.println("FOLKLORE_WORKSTATION_SHAPES_OK states="+states+" model_resources=matched");h.succeed();
    }
    @GameTest(template="empty") public static void raysReachRecessedSurfaces(GameTestHelper h) {
        var table=Fuzhou.TABLE.get().defaultBlockState();var mint=Economy.MINT.get().defaultBlockState();
        var pos=h.absolutePos(P);var origin=net.minecraft.world.phys.Vec3.atLowerCornerOf(pos);
        var hit=table.getShape(h.getLevel(),pos).clip(origin.add(.5,.5,-1),origin.add(.5,.5,2),pos);
        h.assertTrue(hit!=null && Math.abs(hit.getLocation().z-pos.getZ()-2/16.)<.00001,"table body hit must follow the stone, not the full cube");
        var top=mint.getShape(h.getLevel(),pos).clip(origin.add(.5,2,.5),origin.add(.5,0,.5),pos);
        h.assertTrue(top!=null && Math.abs(top.getLocation().y-pos.getY()-15.26/16.)<.00001,"mint centre must select the recessed top");
        var rim=mint.getShape(h.getLevel(),pos).clip(origin.add(6.2/16.,2,.5),origin.add(6.2/16.,0,.5),pos);
        h.assertTrue(rim!=null && Math.abs(rim.getLocation().y-pos.getY()-15.58/16.)<.00001,"mint rim height");
        h.succeed();
    }
}
