package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Disposable courtyard, real use-item packets and final gameplay captures. */
final class FirecrackerPreview {
    static int ticks;static BlockPos base;static volatile boolean pending;static volatile Throwable failure;
    static void require(boolean ok,String why) {if(!ok)throw new IllegalStateException(why);}
    static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
        server.execute(()->{try{action.accept(server.getPlayerList().getPlayer(uuid));}catch(Throwable t){failure=t;}finally{pending=false;}});
    }
    static BlockPos pos(int x,int z) {return base.offset(x,0,z);}
    static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    static BlockHitResult hit(BlockPos p) {return new BlockHitResult(p.getCenter(),Direction.SOUTH,p,false);}
    static void court(ServerPlayer p) {
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());SpringPreview.court(p);
        var w=p.serverLevel();p.setGameMode(GameType.SURVIVAL);
        w.setBlock(pos(-2,1),Firecrackers.SINGLE.get().defaultBlockState(),3);
        w.setBlock(pos(0,1),Firecrackers.SMALL.get().defaultBlockState(),3);
        w.setBlock(pos(2,1),Firecrackers.STRING.get().defaultBlockState(),3);
        w.setBlock(pos(4,0),Gong.BLOCK.get().defaultBlockState().setValue(Gong.FACE,Direction.SOUTH),3);
        view(p,.5,.25,6.2,180,18);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Firecracker preview failed",failure);if(pending)return;
        int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(58);run(mc,FirecrackerPreview::court);}
            case 100->photo(mc,"crackers_court.png");
            case 108->run(mc,p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));view(p,4,.05,3,180,18);});
            case 132->{require(mc.getSoundManager().getSoundEvent(Gong.SOUND.get().getLocation())!=null,"gong sound missing");mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit(pos(4,0)));}
            case 137->run(mc,p->require(p.serverLevel().getBlockState(pos(4,0)).getValue(Gong.RINGING),"gong use packet did not ring"));
            case 152->{photo(mc,"crackers_gong.png");run(mc,p->{require(!p.serverLevel().getBlockState(pos(4,0)).getValue(Gong.RINGING),"gong reset failed");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Firecrackers.ITEM.get(),2));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL));view(p,-4,.1,6,180,35);});}
            case 178->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            case 188->run(mc,p->{var flights=p.serverLevel().getEntitiesOfClass(FirecrackerFlight.class,new AABB(base).inflate(16));require(flights.size()==1 && flights.get(0).remaining>10,"throw packet failed");require(p.getMainHandItem().getCount()==1 && p.getOffhandItem().getDamageValue()==1,"throw transaction");});
            case 252->run(mc,p->{require(p.serverLevel().getEntitiesOfClass(FirecrackerFlight.class,new AABB(base).inflate(25)).isEmpty(),"thrown fuse never resolved");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);view(p,1,.2,4,180,24);});
            case 276->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit(pos(2,1)));
            case 289->run(mc,p->{require(p.serverLevel().getBlockState(pos(2,1)).getValue(Firecrackers.LIT),"ground ignition packet failed");require(p.getMainHandItem().getDamageValue()==1,"ground ignition tool wear");p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);});
            case 332->photo(mc,"crackers_burst.png");
            case 420->run(mc,p->{require(p.serverLevel().getBlockState(pos(2,1)).isAir(),"full string did not finish");require(p.getHealth()==20,"friendly player damaged");require(!p.serverLevel().getBlockState(pos(0,1)).getValue(Firecrackers.LIT),"nonadjacent bunch ignited");require(p.serverLevel().getBlockState(pos(2,1).below()).getBlock()!=Blocks.AIR,"floor damaged");});
            case 430->vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("firecrackers"),0);
            case 454->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"handbook intro");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("firecrackers"),2);}
            case 480->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"handbook recipes");photo(mc,"crackers_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("firecrackers"),4);}
            case 504->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"handbook protection");System.out.println("FOLKLORE_CRACKERS_OK gong_packet=ok gong_sound=loaded throw_packet=ok tool_wear=ok fuse=ok string_packet=ok string_finished=ok book=6");mc.stop();}
        }
    }
}
