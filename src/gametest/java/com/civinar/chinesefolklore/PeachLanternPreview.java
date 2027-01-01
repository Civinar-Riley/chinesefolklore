package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import java.nio.file.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Explicit opt-in inspection of the baked lantern states, absent from release jars. */
final class PeachLanternPreview {
    private static int ticks;
    private static BlockPos base;
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static final StringBuilder report = new StringBuilder();
    private static void check(boolean ok,String why) { if(!ok)throw new IllegalStateException(why); }
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try {action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch(Throwable problem) {failure=problem;} finally {pending=false;}
        });
    }
    private static BlockState block(String name) {return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState();}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());
        p.setGameMode(GameType.SPECTATOR);w.setDayTime(4500);w.setWeatherParameters(24000,0,false,false);
        for(int x=-7;x<=7;x++)for(int z=-5;z<=7;z++) {
            w.setBlock(base.offset(x,-1,z),block(z%3==0?"polished_bluestone":"bluestone"),3);
            for(int y=0;y<=6;y++)w.setBlock(base.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        for(int x=-7;x<=7;x++) {
            for(int y=0;y<=4;y++)w.setBlock(base.offset(x,y,-3),block(y==0?"blue_bricks":"lime_wall"),3);
            for(int z=-3;z<=0;z++)w.setBlock(base.offset(x,5,z),block("roof_tiles"),3);
            w.setBlock(base.offset(x,4,0),block("peach_carved_beam"),3);
            if(Math.abs(x)==4)for(int y=0;y<=3;y++)w.setBlock(base.offset(x,y,0),block(y==0?"square_base":"peach_pillar"),3);
        }
        w.setBlock(base.offset(-2,3,0),LANTERN.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM),3);
        w.setBlock(base.offset(0,3,0),LANTERN.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.BEAM).setValue(PeachLantern.MANUAL,false),3);
        w.setBlock(base.offset(2,3,-2),LANTERN.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH),3);
        p.getInventory().clearContent();
        view(p,1.8,1.4,4.0,166,-7);
    }
    private static void models(Minecraft mc) throws Exception {
        int count=0;
        for(var state:LANTERN.get().getStateDefinition().getPossibleStates()) {
            var model=mc.getBlockRenderer().getBlockModel(state);
            var quads=model.getQuads(state,null,mc.level.random);
            int expected=state.getValue(PeachLantern.SUPPORT)==PeachLantern.Mount.UP?52:64;
            check(quads.size()==expected,"lantern geometry "+state+" quads="+quads.size());
            var atlas=id("block/peach_lantern_"+(PeachLantern.isLit(state)?"on":"off"));
            int faces=0;
            for(var q:quads) {
                var name=q.getSprite().contents().name();
                check(!name.getPath().equals("missingno"),"missing texture "+state);
                if(name.equals(atlas))faces++;
            }
            check(faces==52,"wrong atlas or incomplete body "+state+" faces="+faces);
            report.append(state+" quads="+quads.size()+" body="+faces+"\n");count++;
        }
        check(count==24,"state count "+count);
        var item=mc.getItemRenderer().getModel(new ItemStack(LANTERN.get()),mc.level,mc.player,0);
        check(item.getQuads(null,null,mc.level.random).size()==52,"inventory model");
        Files.writeString(Path.of("peach-lantern-models.txt"),report.toString());
        System.out.println("FOLKLORE_PEACH_LANTERN_MODELS_OK states="+count+" body_quads=52 mounted_quads=64");
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Peach lantern preview failed",failure);
        if(pending)return;
        switch(++ticks) {
            case 12->{models(mc);mc.options.fov().set(48);run(mc,PeachLanternPreview::setup);}
            case 130->{mc.getToasts().clear();photo(mc,"peach-lantern-day.png");}
            case 145->run(mc,p->{
                p.setGameMode(GameType.CREATIVE);
                var pos=base.offset(0,3,0);var w=p.serverLevel();
                LANTERN.get().useWithoutItem(w.getBlockState(pos),w,pos,p,new BlockHitResult(pos.getCenter(),Direction.SOUTH,pos,false));
                check(PeachLantern.isLit(w.getBlockState(pos)),"manual on");
            });
            case 160->{
                check(PeachLantern.isLit(mc.level.getBlockState(base.offset(0,3,0))),"client manual on");
                run(mc,p->{var w=p.serverLevel();var pos=base.offset(0,3,0);
                    LANTERN.get().useWithoutItem(w.getBlockState(pos),w,pos,p,new BlockHitResult(pos.getCenter(),Direction.SOUTH,pos,false));
                    w.setBlock(pos.east(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
                    check(PeachLantern.isLit(w.getBlockState(pos)),"redstone on");});
            }
            case 175->{
                check(PeachLantern.isLit(mc.level.getBlockState(base.offset(0,3,0))),"client redstone on");
                run(mc,p->{var w=p.serverLevel();var pos=base.offset(0,3,0);
                    w.setBlock(pos.east(),Blocks.AIR.defaultBlockState(),3);
                    check(!PeachLantern.isLit(w.getBlockState(pos)),"manual off restored");
                    p.setGameMode(GameType.SPECTATOR);w.setDayTime(15000);view(p,1.8,1.4,4.0,166,-7);});
            }
            case 245->{
                check(!PeachLantern.isLit(mc.level.getBlockState(base.offset(0,3,0))),"client manual off restored");
                check(mc.level.getBlockEntity(base.offset(-2,3,0))==null,"lantern must be a static block");
                photo(mc,"peach-lantern-night.png");
            }
            case 260->{
                Files.writeString(Path.of("peach-lantern-client-ok.txt"),"states=24 body_quads=52 mounted_quads=64 screenshots=2 manual_and_redstone_sync=passed static_block=true\n"+report);
                System.out.println("FOLKLORE_PEACH_LANTERN_CLIENT_OK");mc.stop();
            }
        }
    }
}
