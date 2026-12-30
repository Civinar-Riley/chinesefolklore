package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.FoldingScreen.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Real placement and break packets, followed by final screenshots in a disposable world. */
final class FoldingScreenPreview {
    private static int ticks;private static BlockPos base;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String msg) {if(!ok)throw new IllegalStateException(msg);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static BlockState block(String n) {return BuiltInRegistries.BLOCK.get(id(n)).defaultBlockState();}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);}
    private static void panel(ServerPlayer p,FoldingScreen b,int x,int z) {
        var w=p.serverLevel();var at=base.offset(x,0,z);var s=b.defaultBlockState().setValue(FACE,Direction.NORTH);w.setBlock(at,s,3);b.setPlacedBy(w,at,w.getBlockState(at),p,new ItemStack(b));
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(4000);w.getServer().setDifficulty(Difficulty.PEACEFUL,true);w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,w.getServer());p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();p.getAbilities().invulnerable=true;p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
        for(int x=-7;x<=9;x++)for(int z=-5;z<=7;z++)w.setBlock(base.offset(x,-1,z),block("polished_bluestone"),3);
        for(int x=-6;x<=8;x++)for(int y=0;y<=5;y++)w.setBlock(base.offset(x,y,5),block(x%4==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall"),3);
        for(int x:new int[]{-4,0,4,8})w.setBlock(base.offset(x,3,4),LANTERN.get().defaultBlockState(),3);
        for(int x:new int[]{-2,-1,1,2})panel(p,PEACH.get(),x,0);
        for(int x=4;x<=7;x++)panel(p,DARK.get(),x,2);
        w.setBlock(base.offset(-4,0,2),DisplayTable.PEACH.get().defaultBlockState(),3);
        var table=(DisplayTable.Contents)w.getBlockEntity(base.offset(-4,0,2));table.items.set(0,new ItemStack(Items.APPLE));table.items.set(3,new ItemStack(BuiltInRegistries.ITEM.get(id("peach_sword"))));table.sync();
        w.setBlock(base.offset(-5,0,2),Cushion.MAT.get().defaultBlockState(),3);
        p.setItemInHand(MAIN_HAND,new ItemStack(PEACH.get(),2));view(p,.5,.05,-2.1,0,34);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Screen preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(58);run(mc,FoldingScreenPreview::setup);}
            case 65->mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(Vec3.atBottomCenterOf(base),Direction.UP,base.below(),false));
            case 100->run(mc,p->{var w=p.serverLevel();check(w.getBlockState(base).is(PEACH.get()) && w.getBlockState(base.above()).is(PEACH.get()) && w.getBlockState(base).getValue(LEFT) && w.getBlockState(base).getValue(RIGHT) && p.getMainHandItem().getCount()==1,"network placement or connections");System.out.println("FOLKLORE_SCREENS_PLACE_OK packets=client_to_server parts=2 consumed=1 connections=both");p.setGameMode(GameType.CREATIVE);});
            case 145->mc.gameMode.startDestroyBlock(base.above(),Direction.NORTH);
            case 185->run(mc,p->{var w=p.serverLevel();check(w.isEmptyBlock(base) && w.isEmptyBlock(base.above()) && w.getBlockState(base.west()).is(PEACH.get()) && w.getBlockState(base.east().above()).is(PEACH.get()) && !w.getBlockState(base.west()).getValue(RIGHT),"network dismantle damaged neighbour");System.out.println("FOLKLORE_SCREENS_BREAK_OK packets=client_to_server clicked=upper neighbours=preserved");panel(p,PEACH.get(),0,0);p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);view(p,-5.5,2.1,-6.9,-40,7);});
            case 220->{mc.options.hideGui=true;mc.getToasts().clear();}
            case 265->{photo(mc,"screens_court.png");run(mc,p->view(p,5.7,1.1,-1.9,0,0));}
            case 310->photo(mc,"screens_detail.png");
            case 350->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("folding_screens"),0);}
            case 390->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"screen guide");photo(mc,"screens_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("folding_screens"),1);}
            case 435->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"screen recipes");photo(mc,"screens_recipes.png");System.out.println("FOLKLORE_SCREENS_CLIENT_OK models=2 guide=2 native_place_and_break=verified");mc.stop();}
        }
    }
}
