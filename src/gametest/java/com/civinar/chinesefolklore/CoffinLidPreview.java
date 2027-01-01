package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/** Opt-in real-client checks and final captures; excluded from release jars. */
final class CoffinLidPreview {
    private static int ticks;
    private static BlockPos base, royal;
    private static final List<BlockPos> coffins=new ArrayList<>();
    private static final List<CoffinBlock> kinds=new ArrayList<>();
    private static volatile boolean pending;
    private static volatile Throwable failure;
    private static final StringBuilder report=new StringBuilder();
    private static boolean openingSeen,closingSeen;
    private static float previous;
    private static long sampleTime;
    private static void check(boolean ok,String why) { if(!ok) throw new IllegalStateException(why); }
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var id=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try { action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)); }
            catch(Throwable problem) { failure=problem; } finally { pending=false; }
        });
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.setGameMode(GameType.SPECTATOR);
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
    }
    private static void place(ServerPlayer p,CoffinBlock block,BlockPos at,boolean up,Direction face) {
        var state=block.defaultBlockState().setValue(UP,up).setValue(FACE,face);
        p.serverLevel().setBlock(at,state,3);block.setPlacedBy(p.serverLevel(),at,state,null,ItemStack.EMPTY);
        coffins.add(at);
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-60,p.getBlockZ());
        w.setDayTime(5500);w.setWeatherParameters(24000,0,false,false);
        kinds.addAll(List.of(WOOD.get(),BLACK.get(),RED.get(),WARD.get()));
        for(int x=-14;x<=17;x++)for(int z=-10;z<=42;z++) {
            w.setBlock(base.offset(x,-1,z),net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                    id((x+z)%4==0?"polished_bluestone":"bluestone")).defaultBlockState(),3);
            for(int y=0;y<=5;y++)w.setBlock(base.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        }
        for(int i=0;i<4;i++)for(boolean up:List.of(false,true))
            place(p,kinds.get(i),base.offset(-6+i*4,0,up?-5:1),up,Direction.NORTH);
        for(int kind=0;kind<4;kind++)for(int d=0;d<4;d++)for(boolean up:List.of(false,true))
            place(p,kinds.get(kind),base.offset(-9+d*6,0,12+kind*7+(up?3:0)),up,Direction.from2DDataValue(d));
        royal=base.offset(10,0,-5);
        var s=ROYAL.get().defaultBlockState().setValue(UP,true).setValue(PAPER,1);
        w.setBlock(royal,s,3);ROYAL.get().setPlacedBy(w,royal,s,null,ItemStack.EMPTY);
        p.getInventory().clearContent();view(p,1.2,.98,6,152,19.5f);
    }
    private static void toggle(ServerPlayer p,boolean useHead) {
        p.setGameMode(GameType.CREATIVE);p.setShiftKeyDown(false);
        for(var foot:coffins) {
            var w=p.serverLevel();var s=w.getBlockState(foot);
            var at=useHead?foot.relative(axis(s)):foot;
            ((CoffinBlock)s.getBlock()).useItemOn(ItemStack.EMPTY,w.getBlockState(at),w,at,p,InteractionHand.MAIN_HAND,
                    new BlockHitResult(at.getCenter(),Direction.UP,at,false));
            check(w.getBlockState(foot).getValue(OPEN)==w.getBlockState(foot.relative(axis(s))).getValue(OPEN),
                    "server pair mismatch "+foot);
        }
        p.setGameMode(GameType.SPECTATOR);
    }
    private static Coffin coffin(Minecraft mc,BlockPos at) {
        check(mc.level.getBlockEntity(at) instanceof Coffin,"missing coffin block entity "+at);
        return (Coffin)mc.level.getBlockEntity(at);
    }
    private static void settled(Minecraft mc,boolean open) {
        for(var pos:coffins) {
            var c=coffin(mc,pos);var s=c.getBlockState();
            check(s.getValue(OPEN)==open && Math.abs(c.lid(1)-(open?1:0))<.001,"unsettled lid "+pos+" "+c.lid(1));
            check(mc.level.getBlockEntity(pos.relative(axis(s)))==null,"duplicate head renderer");
            check(mc.level.getBlockState(pos.relative(axis(s))).getValue(OPEN)==open,"client pair mismatch");
            check(new Coffin(pos,s).lid(1)==(open?1:0),"initial loaded state");
        }
        report.append("settled="+open+" coffins="+coffins.size()+"\n");
    }
    private static void sample(Minecraft mc,boolean open) {
        float value=coffin(mc,coffins.getFirst()).lid(1);
        check(value>=0 && value<=1,"animation overshoot");
        check(open?value>=previous-.001:value<=previous+.001,"animation reversed unexpectedly");
        long now=mc.level.getGameTime();
        check(Math.abs(value-previous)<=.101*Math.max(1,now-sampleTime),"animation snapped "+previous+" -> "+value);
        if(value>0 && value<.999) { if(open)openingSeen=true;else closingSeen=true; }
        report.append("tick="+ticks+" progress="+value+"\n");previous=value;sampleTime=now;
    }
    private static void models(Minecraft mc) {
        int loaded=0;
        for(String kind:List.of("wooden_coffin","black_coffin","vermilion_coffin","warded_coffin"))
            for(String end:List.of("foot","head")) {
                var key=ModelResourceLocation.standalone(id("block/"+kind+"_lid_"+end));
                var model=mc.getModelManager().getModel(key);
                check(model!=mc.getModelManager().getMissingModel(),"missing lid "+key);
                var quads=model.getQuads(null,null,mc.level.random);
                check(!quads.isEmpty(),"empty lid "+key);
                for(var q:quads)check(!q.getSprite().contents().name().getPath().equals("missingno"),"missing lid texture");
                loaded++;
            }
        report.append("loaded_lid_models="+loaded+"\n");
    }
    private static void motion() throws Exception {
        var writer=javax.imageio.ImageIO.getImageWritersByFormatName("gif").next();
        try(var out=javax.imageio.ImageIO.createImageOutputStream(new java.io.File("coffin-lid-motion.gif"))) {
            writer.setOutput(out);writer.prepareWriteSequence(null);
            for(int i=0;i<=20;i++) {
                var source=javax.imageio.ImageIO.read(new java.io.File(String.format(java.util.Locale.ROOT,"coffin-motion-%02d.png",i)));
                var frame=new java.awt.image.BufferedImage(750,600,java.awt.image.BufferedImage.TYPE_INT_RGB);
                var graphics=frame.createGraphics();
                graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                graphics.drawImage(source,0,0,750,600,280,100,1180,820,null);graphics.dispose();
                var metadata=writer.getDefaultImageMetadata(javax.imageio.ImageTypeSpecifier.createFromRenderedImage(frame),writer.getDefaultWriteParam());
                String format=metadata.getNativeMetadataFormatName();
                var tree=(javax.imageio.metadata.IIOMetadataNode)metadata.getAsTree(format);
                var control=(javax.imageio.metadata.IIOMetadataNode)tree.getElementsByTagName("GraphicControlExtension").item(0);
                control.setAttribute("disposalMethod","none");control.setAttribute("userInputFlag","FALSE");
                control.setAttribute("transparentColorFlag","FALSE");control.setAttribute("transparentColorIndex","0");
                control.setAttribute("delayTime",i==0 || i==20?"30":"10");
                if(i==0) {
                    var extensions=new javax.imageio.metadata.IIOMetadataNode("ApplicationExtensions");
                    var loop=new javax.imageio.metadata.IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");
                    loop.setUserObject(new byte[]{1,0,0});extensions.appendChild(loop);tree.appendChild(extensions);
                }
                metadata.setFromTree(format,tree);
                writer.writeToSequence(new javax.imageio.IIOImage(frame,null,metadata),writer.getDefaultWriteParam());
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Coffin lid preview failed",failure);
        if(pending)return;
        ticks++;
        if(ticks>=51 && ticks<=75)sample(mc,true);
        if(ticks>=79 && ticks<=105)sample(mc,false);
        if(ticks>=117 && ticks<=132) {
            float value=coffin(mc,coffins.getFirst()).lid(1);
            check(Math.abs(value-previous)<=.101,"rapid reversal snapped");previous=value;
        }
        if(ticks>=50 && ticks<=90 && ticks%2==0)photo(mc,String.format(java.util.Locale.ROOT,"coffin-motion-%02d.png",(ticks-50)/2));
        switch(ticks) {
            case 12->{models(mc);mc.options.fov().set(48);run(mc,CoffinLidPreview::setup);}
            case 50->{settled(mc,false);previous=0;sampleTime=mc.level.getGameTime();run(mc,p->toggle(p,true));}
            case 78->{settled(mc,true);check(openingSeen,"no intermediate opening frames");previous=1;sampleTime=mc.level.getGameTime();run(mc,p->toggle(p,false));}
            case 108->{settled(mc,false);check(closingSeen,"no intermediate closing frames");run(mc,p->toggle(p,false));}
            case 116->{previous=coffin(mc,coffins.getFirst()).lid(1);run(mc,p->toggle(p,true));}
            case 140->{settled(mc,false);run(mc,p->KingRitual.setStep(p.serverLevel(),royal,3));}
            case 162->{check(coffin(mc,royal).lid(1)==0,"chain-only stage opened lid");run(mc,p->{
                KingRitual.setStep(p.serverLevel(),royal,4);toggle(p,true);view(p,1.2,.98,6,152,19.5f);});}
            case 195->{settled(mc,true);check(coffin(mc,royal).lid(1)==1,"unlocked royal lid failed");
                mc.getToasts().clear();photo(mc,"coffin-horizontal-open.png");}
            case 203->run(mc,p->view(p,1.2,.08,-.6,145,8));
            case 235->photo(mc,"coffin-upright-open.png");
            case 242->run(mc,p->{toggle(p,false);KingRitual.setStep(p.serverLevel(),royal,0);});
            case 270->{settled(mc,false);check(coffin(mc,royal).lid(1)==0,"royal reset failed");
                motion();
                Files.writeString(Path.of("coffin-lid-client-ok.txt"),"PASS: 40 coffins, four materials, four directions, horizontal/upright, both halves, continuous reversal, royal chain lock and reset\n"+report);
                System.out.println("FOLKLORE_COFFIN_LID_CLIENT_OK");mc.stop();}
        }
    }
}
