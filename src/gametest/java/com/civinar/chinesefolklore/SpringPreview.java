package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.SpringCouplet.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;

/** Uses a disposable world, the real editor and its save packet; never a player save. */
final class SpringPreview {
    private static int ticks;private static BlockPos base;private static volatile boolean pending;private static volatile Throwable failure;
    private static void require(boolean ok,String what) {if(!ok)throw new IllegalStateException(what);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
        server.execute(()->{try{action.accept(server.getPlayerList().getPlayer(uuid));}catch(Throwable t){failure=t;}finally{pending=false;}});
    }
    private static Block block(String n) {return BuiltInRegistries.BLOCK.get(id(n));}
    private static void put(ServerLevel w,int x,int y,int z,Block b) {put(w,x,y,z,b.defaultBlockState());}
    private static void put(ServerLevel w,int x,int y,int z,BlockState s) {w.setBlock(base.offset(x,y,z),s,3);}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    private static BlockPos writingPos() {return base.offset(3,0,-2);}
    private static Writing writing(ServerPlayer p) {return (Writing)p.serverLevel().getBlockEntity(writingPos());}
    private static void couplet(ServerLevel w,int x,int y,SpringCouplet b) {
        var pos=base.offset(x,y,-2);var s=b.defaultBlockState().setValue(FACE,Direction.SOUTH);w.setBlock(pos,s,3);b.setPlacedBy(w,pos,s,null,new ItemStack(b));
    }
    private static void open(ServerPlayer p) {
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        var at=writingPos().above();var s=p.serverLevel().getBlockState(at);
        UPPER.get().useWithoutItem(s,p.serverLevel(),at,p,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));
    }
    static void court(ServerPlayer p) {
        var w=p.serverLevel();p.setGameMode(GameType.CREATIVE);w.setDayTime(5000);w.setWeatherParameters(20000,0,false,false);
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());
        for(int x=-9;x<=10;x++)for(int z=-5;z<=12;z++) {put(w,x,-2,z,Blocks.STONE);put(w,x,-1,z,block(x%3==0?"polished_bluestone":"bluestone"));}
        for(int x=-7;x<=8;x++) {
            for(int y=0;y<=3;y++)put(w,x,y,-3,block(x==-1 || x==2?"vermilion_pillar":y==0?"blue_bricks":y==3?"dark_oak_carved_beam":"lime_wall"));
            put(w,x,4,-3,block("roof_tiles"));put(w,x,3,-2,block("eave_tile").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
        }
        for(int x=0;x<=1;x++) {
            var d=block("peach_door").defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH).setValue(DoorBlock.HINGE,x==0?DoorHingeSide.LEFT:DoorHingeSide.RIGHT);
            put(w,x,0,-3,d);put(w,x,1,-3,d.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
        couplet(w,3,0,UPPER.get());couplet(w,-2,0,LOWER.get());couplet(w,0,2,HEADER.get());
        for(int x:new int[]{-5,6}) {
            put(w,x,1,-2,(x<0?FuPaper.UPRIGHT:FuPaper.INVERTED).get().defaultBlockState().setValue(PaperCut.FACE,Direction.SOUTH));
            put(w,x,0,0,Blocks.POLISHED_ANDESITE);put(w,x,1,0,Blocks.POTTED_BAMBOO);
        }
        for(int x:new int[]{-3,4})put(w,x,3,-2,HouseholdLights.RED.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH));
        view(p,.5,.2,10.5,180,0);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Spring preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(55);run(mc,SpringPreview::court);}
            case 105->photo(mc,"spring_gate.png");
            case 108->run(mc,p->{view(p,2.3,.1,2.5,180,0);open(p);});
            case 132->{require(mc.screen instanceof SpringClient.PaperScreen,"editor did not open from second half");var screen=(SpringClient.PaperScreen)mc.screen;screen.input.setValue("取消测试");screen.onClose();}
            case 148->run(mc,p->{require(writing(p).text.equals(PRESETS[0][0]),"cancel edited text");open(p);});
            case 170->{require(mc.screen instanceof SpringClient.PaperScreen,"editor did not reopen");var screen=(SpringClient.PaperScreen)mc.screen;screen.input.setValue("岁岁平安添百福");screen.color.onPress();require(!screen.gold,"ink button");}
            case 190->photo(mc,"spring_editor.png");
            case 195->{require(mc.screen instanceof SpringClient.PaperScreen,"editor closed early");((SpringClient.PaperScreen)mc.screen).save.onPress();}
            case 218-> {
                require(mc.level.getBlockEntity(writingPos()) instanceof Writing text && text.text.equals("岁岁平安添百福") && !text.gold,"client did not receive saved writing");
                run(mc,p->{
                    var text=writing(p);require(text.text.equals("岁岁平安添百福") && !text.gold,"save packet failed");
                    var at=writingPos();var w=p.serverLevel();var honey=new ItemStack(Items.HONEYCOMB,2);p.setItemInHand(InteractionHand.MAIN_HAND,honey);
                    UPPER.get().useItemOn(honey,w.getBlockState(at),w,at,p,InteractionHand.MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));
                    require(text.waxed,"seal failed");open(p);require(!(p.containerMenu instanceof Editor),"sealed editor reopened");
                    p.setGameMode(GameType.SPECTATOR);view(p,1.1,.15,3.4,180,-2);
                });
            }
            case 240->{require(mc.level.getBlockEntity(writingPos()) instanceof Writing text && text.waxed && !text.gold,"client seal sync");mc.options.fov().set(62);}
            case 285->photo(mc,"spring_writing.png");
            case 290->vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("spring_paper"),0);
            case 315->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"book intro");photo(mc,"spring_book.png");}
            case 318->vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("spring_paper"),2);
            case 340->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"book editing instructions");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("spring_paper"),4);}
            case 362->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"book Fu instructions");System.out.println("FOLKLORE_SPRING_OK pieces=3 halves=6 presets=3 fu=2 cancel=ok save_packet=ok ink=black wax=ok book=5");mc.stop();}
        }
    }
}
