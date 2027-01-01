package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import static net.neoforged.neoforge.client.model.IQuadTransformer.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Real floor/wall rendering and selection checks in a disposable client world. */
final class WorkstationPreview {
    private static int ticks;private static BlockPos base;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch(Throwable problem){failure=problem;}finally{pending=false;}
        });
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
    }
    private static void setup(ServerPlayer p) {
        var world=p.serverLevel();base=new BlockPos((p.getBlockX()&~15)+6,-60,(p.getBlockZ()&~15)+6);
        p.setGameMode(GameType.SPECTATOR);world.setDayTime(4000);world.setWeatherParameters(20000,0,false,false);
        for(int x=-4;x<=11;x++)for(int z=-4;z<=5;z++) {
            world.setBlock(base.offset(x,-2,z),Blocks.MAGENTA_CONCRETE.defaultBlockState(),3);
            world.setBlock(base.offset(x,-1,z),Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);
            for(int y=0;y<4;y++)world.setBlock(base.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        for(int x=-3;x<=10;x++)for(int y=0;y<3;y++)
            world.setBlock(base.offset(x,y,-1),(y==0?Blocks.DARK_OAK_PLANKS:Blocks.CALCITE).defaultBlockState(),3);
        world.setBlock(base,Fuzhou.TABLE.get().defaultBlockState(),3);
        world.setBlock(base.offset(5,0,0),Economy.MINT.get().defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH),3);
        world.setBlock(base.offset(7,0,0),Economy.MINT.get().defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH).setValue(LIT,true),3);
        var mint=(Mint)world.getBlockEntity(base.offset(7,0,0));
        mint.setItem(Mint.COPPER,new ItemStack(Items.COPPER_INGOT,64));
        mint.setItem(Mint.FUEL,new ItemStack(Items.COAL,4));
        mint.setItem(Mint.DIE,new ItemStack(Economy.MOLD.get()));
        view(p,2.25,.45,2.55,139,30);
    }
    private static void models(Minecraft mc) {
        int states=0,vertices=0;
        for(var block:WorkstationTests.stations())for(var state:block.getStateDefinition().getPossibleStates()) {
            var pos=base;var model=mc.getBlockRenderer().getBlockModel(state);
            double[] low={Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY};
            double[] high={Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY};
            for(int side=0;side<7;side++)for(var q:model.getQuads(state,side==6?null:Direction.values()[side],mc.level.random,ModelData.EMPTY,null)) {
                var data=q.getVertices();
                for(int offset=POSITION;offset<data.length;offset+=STRIDE) {
                    for(int axis=0;axis<3;axis++) {double n=Float.intBitsToFloat(data[offset+axis]);low[axis]=Math.min(low[axis],n);high[axis]=Math.max(high[axis],n);}
                    vertices++;
                }
            }
            var b=state.getShape(mc.level,pos).bounds();
            double[] expectedLow={b.minX,b.minY,b.minZ},expectedHigh={b.maxX,b.maxY,b.maxZ};
            for(int axis=0;axis<3;axis++)check(Math.abs(low[axis]-expectedLow[axis])<.00001 && Math.abs(high[axis]-expectedHigh[axis])<.00001,"baked model/outline bounds "+state);
            WorkstationTests.visibleNeighbours(state,mc.level,pos);states++;
        }
        check(!mc.getBlockRenderer().getBlockModel(Blocks.DARK_OAK_PLANKS.defaultBlockState())
                .getQuads(Blocks.DARK_OAK_PLANKS.defaultBlockState(),Direction.UP,mc.level.random,ModelData.EMPTY,null).isEmpty(),"missing floor top geometry");
        System.out.println("FOLKLORE_WORKSTATION_CLIENT_MODELS_OK states="+states+" vertices="+vertices+" floor_and_walls=visible baked_bounds=matched");
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Workstation preview failed",failure);if(pending)return;
        switch(++ticks) {
            case 12->{mc.options.fov().set(45);run(mc,WorkstationPreview::setup);}
            case 100->{models(mc);mc.options.hideGui=true;mc.getToasts().clear();}
            case 150->photo(mc,"workstation_table.png");
            case 170->run(mc,p->view(p,8.8,.65,3.75,148,21));
            case 250->photo(mc,"workstation_mints.png");
            case 270->{System.out.println("FOLKLORE_WORKSTATION_CLIENT_OK screenshots=2");mc.stop();}
        }
    }
}
