package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.DoorWards.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.FirecrackerPreview.require;
import static com.civinar.chinesefolklore.FirecrackerPreview.run;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;

/** Real kit/attachment/opening/retrieval packets in a disposable courtyard. */
final class DoorWardPreview {
    static int ticks;static BlockPos base;
    static BlockPos left() {return base.offset(0,0,-3);}
    static BlockPos right() {return left().east();}
    static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    static void hold(ServerPlayer p,ItemStack stack) {p.setItemInHand(InteractionHand.MAIN_HAND,stack);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);}
    static void click(Minecraft mc,BlockPos at,Direction face,boolean sneak) {
        mc.options.keyShift.setDown(sneak);mc.player.setShiftKeyDown(sneak);
        mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player,sneak?ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY:ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY));
        mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(at.getCenter(),face,at,false));
    }
    static void court(ServerPlayer p) {
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());SpringPreview.court(p);p.setGameMode(GameType.SURVIVAL);
        for(int i=0;i<2;i++) {
            var at=base.offset(5+i,0,1);var s=(i==0?Blocks.SPRUCE_DOOR:Blocks.OAK_DOOR).defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH).setValue(DoorBlock.HINGE,i==0?DoorHingeSide.LEFT:DoorHingeSide.RIGHT);
            p.serverLevel().setBlock(at,s,3);p.serverLevel().setBlock(at.above(),s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),3);
            p.setShiftKeyDown(true);hold(p,new ItemStack((i==0?FuPaper.UPRIGHT:FuPaper.INVERTED).get()));
            interact(p.serverLevel(),at,p,InteractionHand.MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));
            hold(p,new ItemStack(i==0?HouseWard.PAPER.get():Rites.NAIL.get()));interact(p.serverLevel(),at,p,InteractionHand.MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));
        }
        p.setShiftKeyDown(false);hold(p,new ItemStack(SET.get()));view(p,.5,.05,.6,180,0);
    }
    static void tick(Minecraft mc) throws Exception {
        if(FirecrackerPreview.failure!=null)throw new IllegalStateException("Door ward preview failed",FirecrackerPreview.failure);if(FirecrackerPreview.pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(53);run(mc,DoorWardPreview::court);}
            case 70->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            case 88->run(mc,p->{require(p.getInventory().countItem(QIN_ITEM.get())==1 && p.getInventory().countItem(YUCHI_ITEM.get())==1,"kit use packet");hold(p,new ItemStack(QIN_ITEM.get(),2));});
            case 108->click(mc,left().above(),Direction.SOUTH,true);
            case 123->run(mc,p->{require(get(p.serverLevel(),left())!=null && get(p.serverLevel(),left()).art()==QIN && p.getMainHandItem().getCount()==1,"Qin placement packet");hold(p,new ItemStack(YUCHI_ITEM.get()));});
            case 142->click(mc,right().above(),Direction.SOUTH,true);
            case 158->run(mc,p->{require(paired(p.serverLevel(),left(),get(p.serverLevel(),left())),"paired placement packet");hold(p,new ItemStack(HouseWard.PAPER.get()));});
            case 177->click(mc,left(),Direction.SOUTH,true);
            case 193->run(mc,p->{require(get(p.serverLevel(),left()).ward(),"ward placement packet");hold(p,new ItemStack(Rites.NAIL.get()));});
            case 211->click(mc,right(),Direction.SOUTH,true);
            case 228->{mc.options.keyShift.setDown(false);run(mc,p->{require(get(p.serverLevel(),right()).nailed(),"nail placement packet");hold(p,ItemStack.EMPTY);p.setShiftKeyDown(false);view(p,.5,.08,4.6,180,-1);});}
            case 282->{require(get(mc.level,left())!=null && get(mc.level,left()).art()==QIN && get(mc.level,right()).art()==YUCHI && get(mc.level,left()).ward() && get(mc.level,right()).nailed(),"client chunk sync");photo(mc,"doors_guardians.png");run(mc,p->view(p,.5,.05,.5,180,0));}
            case 310->click(mc,left().above(),Direction.SOUTH,false);
            case 328->run(mc,p->{require(p.serverLevel().getBlockState(left()).getValue(DoorBlock.OPEN) && get(p.serverLevel(),left()).art()==QIN,"manual opening packet");view(p,-2.6,.25,1.1,-145,1);});
            case 378->{require(mc.level.getBlockState(left()).getValue(DoorBlock.OPEN) && get(mc.level,left()).ward(),"open client sync");photo(mc,"doors_open.png");run(mc,p->{p.serverLevel().setBlock(right().below(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);view(p,5.5,.1,4.5,180,12);});}
            case 408->run(mc,p->{require(p.serverLevel().getBlockState(right()).getValue(DoorBlock.OPEN) && get(p.serverLevel(),right()).nailed(),"redstone opening");p.serverLevel().setBlock(right().below(),Blocks.STONE.defaultBlockState(),3);require(!p.serverLevel().getBlockState(right()).getValue(DoorBlock.OPEN),"redstone closing");});
            case 445->{require(get(mc.level,base.offset(5,0,1)).art()==FU && get(mc.level,base.offset(6,0,1)).art()==INVERTED_FU,"Fu client sync");photo(mc,"doors_fu.png");run(mc,p->view(p,-1.6,.05,-2.4,-90,0));}
            case 471->click(mc,left(),Direction.WEST,true);
            case 488->{mc.options.keyShift.setDown(false);run(mc,p->{require(!get(p.serverLevel(),left()).ward() && p.getInventory().countItem(HouseWard.PAPER.get())==1,"ward retrieval packet");});}
            case 510->{require(!get(mc.level,left()).ward(),"retrieval client sync");run(mc,p->view(p,512,.05,4.5,180,0));}
            case 570->{require(!CLIENT.containsKey(ChunkPos.asLong(left())),"unwatched door chunk retained on client");run(mc,p->view(p,.5,.1,4.6,180,0));}
            case 630->{require(get(mc.level,left())!=null && get(mc.level,left()).art()==QIN && !get(mc.level,left()).ward() && get(mc.level,right()).nailed(),"door chunk rewatch snapshot");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("door_wards"),0);}
            case 660->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"door guide opening");photo(mc,"doors_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("door_wards"),2);}
            case 686->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"door guide protection page");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("door_wards"),4);}
            case 710->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"door guide reinforcement page");System.out.println("FOLKLORE_DOORS_OK kit_packet=ok paired_packet=ok ward_packet=ok nail_packet=ok manual_open=ok redstone=ok client_sync=ok retrieve_packet=ok chunk_reload=ok book=5");mc.stop();}
        }
    }
}
