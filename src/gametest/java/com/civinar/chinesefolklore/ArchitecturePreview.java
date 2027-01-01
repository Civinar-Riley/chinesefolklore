package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import static net.neoforged.neoforge.client.model.IQuadTransformer.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Inspect the actual generated temple, not a hand-built substitute for the template. */
final class ArchitecturePreview {
    private static int ticks;private static BlockPos base;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch(Throwable e){failure=e;}finally{pending=false;}
        });
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos((p.getBlockX()&~15)-1,-60,(p.getBlockZ()&~15)-1);
        w.setDayTime(4500);w.setWeatherParameters(20000,0,false,false);p.setGameMode(GameType.SPECTATOR);
        var template=w.getStructureManager().get(id("taoist_temple/courtyard")).orElseThrow();
        check(template.placeInWorld(w,base,base,new StructurePlaceSettings(),w.random,2),"temple template placement");
        check(w.getBlockState(base.offset(13,1,12)).is(BuiltInRegistries.BLOCK.get(id("polished_bluestone"))),"floor under base");
        check(w.getBlockState(base.offset(13,2,12)).is(BuiltInRegistries.BLOCK.get(id("round_base"))),"base height");
        check(w.getBlockState(base.offset(13,7,12)).getValue(EAST),"bracket-to-beam tenon");
        check(w.getBlockState(base.offset(14,7,12)).getValue(UP),"beam-to-roof seat");
        view(p,15.3,1.6,15.5,149,9);
        System.out.println("FOLKLORE_ARCHITECTURE_TEMPLATE_OK base_above_floor=true bracket_tenon=true roof_seat=true");
    }
    private static void roofUvs(Minecraft mc) {
        int vertices=0;
        for(String name:new String[]{"sloping_ridge","sloping_tile","upturned_eave","eave_tile","chiwen"})
            for(var state:BuiltInRegistries.BLOCK.get(id(name)).getStateDefinition().getPossibleStates()) {
                var model=mc.getBlockRenderer().getBlockModel(state);
                for(int side=0;side<7;side++)for(var quad:model.getQuads(state,side==6?null:Direction.values()[side],mc.level.random,ModelData.EMPTY,null)) {
                    var sprite=quad.getSprite();var data=quad.getVertices();
                    for(int v=UV0;v<data.length;v+=STRIDE) {
                        float u=sprite.getUOffset(Float.intBitsToFloat(data[v]));
                        float t=sprite.getVOffset(Float.intBitsToFloat(data[v+1]));
                        check(u>=-.0001 && u<=1.0001 && t>=-.0001 && t<=1.0001,"roof atlas bleed "+name+" u="+u+" v="+t);vertices++;
                    }
                }
            }
        System.out.println("FOLKLORE_ARCHITECTURE_UV_OK vertices="+vertices+" atlas_bounds=inside");
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Architecture preview failed",failure);if(pending)return;
        switch(++ticks) {
            case 12->{mc.options.fov().set(50);run(mc,ArchitecturePreview::setup);}
            case 100->{roofUvs(mc);mc.options.hideGui=true;mc.getToasts().clear();}
            case 150->photo(mc,"architecture_base.png");
            case 170->run(mc,p->view(p,15.8,5.8,17.4,158,0));
            case 230->photo(mc,"architecture_timber.png");
            case 250->run(mc,p->view(p,30,12,18.5,140,10));
            case 310->photo(mc,"architecture_roof.png");
            case 330->run(mc,p->view(p,20.5,13.3,12,214,2));
            case 390->photo(mc,"architecture_chiwen.png");
            case 410->{System.out.println("FOLKLORE_ARCHITECTURE_CLIENT_OK screenshots=4 actual_template=true");mc.stop();}
        }
    }
}
