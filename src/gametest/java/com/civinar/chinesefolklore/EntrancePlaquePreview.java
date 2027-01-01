package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.WallDecor.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

/** Checks generated entrances and records three final views in a disposable world. */
final class EntrancePlaquePreview {
    private static final String[] SITES={"mortuary/west","mortuary/west_rear","mortuary/pond","mortuary/pond_rear",
            "mortuary/gallery","mortuary/gallery_rear","taoist_temple/courtyard","earth_shrine/wayside"};
    private static int ticks;private static BlockPos base,previous;private static String previousText;
    private static Direction previousFace;private static volatile boolean pending;private static volatile Throwable failure;
    private static String text(int index) {return index<6?"义庄":index==6?"道观":"土地庙";}
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try {action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch(Throwable e) {failure=e;}finally {pending=false;}
        });
    }
    private static void inspect(ServerPlayer p,BlockPos at,String label,Direction face) {
        var w=p.serverLevel();var state=w.getBlockState(at);
        check(state.is(PLAQUE.get()) && state.getValue(FACE)==face && state.canSurvive(w,at),"entrance support/facing: "+label);
        check(w.getBlockEntity(at) instanceof Writing t && t.text.equals(label) && t.gold && t.waxed,"entrance writing: "+label);
        var writing=(Writing)w.getBlockEntity(at);var restored=new Writing(at,state);
        restored.loadWithComponents(writing.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
        check(restored.text.equals(label) && restored.gold && restored.waxed,"entrance saved writing: "+label);
    }
    private static BlockPos place(ServerPlayer p,int index,Rotation rotation,BlockPos origin) {
        var w=p.serverLevel();var template=w.getStructureManager().get(id(SITES[index])).orElseThrow();
        var settings=new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true);
        var plaques=template.filterBlocks(origin,settings,PLAQUE.get());check(plaques.size()==1,"entrance count: "+SITES[index]);
        check(template.placeInWorld(w,origin,origin,settings,w.random,2),"structure placement: "+SITES[index]);
        var at=plaques.getFirst().pos();var face=rotation.rotate(Direction.SOUTH);inspect(p,at,text(index),face);
        var support=at.relative(face.getOpposite());w.updateNeighborsAt(support,w.getBlockState(support).getBlock());
        previous=at;previousText=text(index);previousFace=face;return at;
    }
    private static void scene(ServerPlayer p,int index) {
        var at=place(p,index,Rotation.NONE,base.offset(index==2?-48:index==6?0:48,0,0));
        p.connection.teleport(at.getX()+.5,at.getY()-2.5,at.getZ()+10.5,180,-9);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Entrance plaque preview failed",failure);if(pending)return;int n=++ticks;
        if(n>=24 && n<408 && (n-24)%12==0) {
            int sample=(n-24)/12;run(mc,p->{
                if(previous!=null)inspect(p,previous,previousText,previousFace);
                place(p,sample/4,Rotation.values()[sample%4],base.offset(0,0,-48));
            });
        }
        switch(n) {
            case 12->{
                check(WallDecorClient.plaqueText("义庄").getStyle().getFont().equals(id("entrance_pixel")),"original pixel font selection");
                check(mc.font.width(WallDecorClient.plaqueText("义庄"))==18
                        && mc.font.width(WallDecorClient.plaqueText("土地庙"))==27,"pixel glyph loading/metrics");
                mc.options.fov().set(52);run(mc,p->{
                base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());var w=p.serverLevel();
                w.setDayTime(4500);w.setWeatherParameters(20000,0,false,false);p.setGameMode(GameType.SPECTATOR);
            });}
            case 410->run(mc,p->{inspect(p,previous,previousText,previousFace);
                System.out.println("FOLKLORE_ENTRANCE_PLAQUES_OK templates=8 rotations=4 supported=32 neighbor_updates=32 saved_writing=32");scene(p,2);});
            case 490->{mc.options.hideGui=true;mc.getToasts().clear();photo(mc,"entrance_mortuary.png");}
            case 510->run(mc,p->scene(p,6));
            case 590->photo(mc,"entrance_temple.png");
            case 610->run(mc,p->scene(p,7));
            case 690->{
                check(mc.level.getBlockEntity(previous) instanceof Writing t && t.text.equals("土地庙") && t.waxed,"client plaque synchronization");
                photo(mc,"entrance_shrine.png");
            }
            case 715->{System.out.println("FOLKLORE_ENTRANCE_CLIENT_OK screenshots=3 font=original_pixel");mc.stop();}
        }
    }
}
