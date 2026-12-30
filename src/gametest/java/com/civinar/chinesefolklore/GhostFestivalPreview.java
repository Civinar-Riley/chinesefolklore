package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.FirecrackerPreview.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Real water placement, registration, reveal and ten-second ritual packets. */
final class GhostFestivalPreview {
    static int ticks;static BlockPos base,site;static UUID selected;
    static BlockPos pos(int x,int y,int z) {return base.offset(x,y,z);}
    static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    static OfferingPlate.Contents plate(ServerPlayer p) {return (OfferingPlate.Contents)p.serverLevel().getBlockEntity(site.south(2));}
    static void papers(ServerPlayer p) {
        var slots=GhostFestival.inspect(p.serverLevel(),site,p).slots();for(int i=0;i<3;i++) {var slot=slots.get(i);slot.tray().items.set(slot.index(),new ItemStack(Gravestone.MONEY.get()));slot.tray().donors[slot.index()]=p.getUUID();slot.tray().sync();}
    }
    static void setup(ServerPlayer p) {
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());SpringPreview.court(p);var w=p.serverLevel();site=pos(0,0,4);p.setGameMode(GameType.CREATIVE);w.setDayTime(13800);
        for(int x=-10;x<=12;x++)for(int z=0;z<=14;z++) {w.setBlock(pos(x,-1,z),PLANKS.get().defaultBlockState(),3);for(int y=0;y<=3;y++)w.setBlock(pos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
        for(int x=4;x<=8;x++)for(int z=3;z<=7;z++) {w.setBlock(pos(x,-2,z),Blocks.CLAY.defaultBlockState(),3);w.setBlock(pos(x,-1,z),Blocks.WATER.defaultBlockState(),3);}
        for(int x=3;x<=9;x++)for(int z=2;z<=8;z++)if(x==3 || x==9 || z==2 || z==8)w.setBlock(pos(x,-1,z),net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id("polished_bluestone")).defaultBlockState(),3);
        var s=Rites.PEACH_ALTAR.get().defaultBlockState();for(int i=0;i<3;i++)w.setBlock(OfferingTable.section(site,s,i),s.setValue(OfferingTable.PART,i),3);
        for(int x:new int[]{-3,3}) {w.setBlock(site.offset(x,3,2),Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),3);w.setBlock(site.offset(x,2,2),HouseholdLights.WHITE.get().defaultBlockState(),3);}
        w.setBlock(site.north(2),Rites.CANDLE.get().defaultBlockState().setValue(CandleBlock.CANDLES,2).setValue(CandleBlock.LIT,true),3);
        w.setBlock(site.south(2),OfferingPlate.PLATE.get().defaultBlockState(),3);plate(p).add(new ItemStack(Economy.RICE_BOWL.get()),p.getUUID());plate(p).add(new ItemStack(Economy.RICE_BOWL.get()),p.getUUID());
        w.setBlock(site.west(2),ROUND.get().defaultBlockState(),3);var ding=(IncenseEntity)w.getBlockEntity(site.west(2));ding.addAsh();ding.insert();ding.insert();ding.ignite(w);
        var slots=GhostFestival.inspect(w,site,p).slots();for(int i=0;i<8;i++) {var slot=slots.get(i);slot.tray().items.set(slot.index(),new ItemStack(Gravestone.MONEY.get()));slot.tray().donors[slot.index()]=p.getUUID();slot.tray().sync();}
        w.setBlock(pos(5,0,4),HouseholdLights.RIVER.get().defaultBlockState(),3);w.setBlock(pos(7,0,4),HouseholdLights.RIVER.get().defaultBlockState(),3);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(HouseholdLights.RIVER.get(),3));view(p,6,.05,9,180,43);
    }
    static void ritualSetup(ServerPlayer p) {
        var w=p.serverLevel();var f=GhostFestival.get(w).active.get(site);require(f!=null && f.started && f.souls.size()==4,"batch size");papers(p);plate(p).add(new ItemStack(Economy.RICE_BOWL.get()),p.getUUID());
        int i=0;for(var id:f.souls.keySet())if(w.getEntity(id) instanceof WanderingGhost g) {g.setNoAi(true);g.setPos(site.getCenter().add(-2+i*1.25,0,-3));if(i++==0)selected=g.getUUID();}
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Revelation.CHARM.get(),8));view(p,0,.05,9,180,16);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Zhongyuan preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(58);run(mc,GhostFestivalPreview::setup);}
            case 85->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            case 125->{require(mc.screen instanceof GhostFestivalScreen,"third light placement did not open confirmation");photo(mc,"zhongyuan_confirm.png");}
            case 145->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0);
            case 172->{run(mc,p->{var f=GhostFestival.get(p.serverLevel()).active.get(site);require(f!=null && !f.started && GhostFestival.inspect(p.serverLevel(),site,p).papers()==8,"registration payment");});mc.player.closeContainer();mc.options.hideGui=false;}
            case 465->run(mc,p->{var l=GhostFestival.inspect(p.serverLevel(),site,p);require(l.papers()==0 && l.rice()==0,"opening cost");ritualSetup(p);});
            case 492->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            case 520->{run(mc,p->{var f=GhostFestival.get(p.serverLevel()).active.get(site);require(f.contributors.contains(p.getUUID()) && ((WanderingGhost)p.serverLevel().getEntity(selected)).revealed(),"reveal packet");p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setShiftKeyDown(true);view(p,0,.05,7,180,26);});}
            case 550->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(site.getCenter(),Direction.SOUTH,site,false));
            case 575->{require(mc.screen instanceof GhostFestivalScreen,"active event menu");mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,2);}
            case 600->{require(mc.player.containerMenu instanceof RitualMenu,"repose menu packet");mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,7);}
            case 620->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,3);
            case 660->{photo(mc,"zhongyuan_ritual.png");}
            case 850->{run(mc,p->{var f=GhostFestival.get(p.serverLevel()).active.get(site);require(f.rested==1 && p.totalExperience==0,"ritual payment or per-soul XP");p.setShiftKeyDown(false);p.getAbilities().flying=true;p.onUpdateAbilities();p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);view(p,8,1.5,12,143,16);});mc.player.closeContainer();}
            case 870->{mc.getToasts().clear();mc.player.getInventory().selected=8;}
            case 890->photo(mc,"zhongyuan_festival.png");
            case 905->run(mc,p->{var w=p.serverLevel();var book=GhostFestival.get(w);var f=book.active.get(site);for(int i=0;i<4;i++) {f.nextSpawn=0;book.spawnBatch(w,f);var g=f.souls.keySet().stream().filter(id->!f.resolved.contains(id)).map(w::getEntity).filter(e->e instanceof WanderingGhost).map(e->(WanderingGhost)e).findFirst().orElseThrow();require(GhostFestival.reposed(g,p,site),"rest settlement");g.discard();}require(!book.active.containsKey(site) && p.totalExperience==80 && Handbook.knowledge(p).getBoolean("ghostsHome"),"shared reward");
                w.setBlock(pos(5,0,6),GhostFestival.LOTUS.get().defaultBlockState(),3);w.setBlock(pos(7,0,6),GhostFestival.LOTUS.get().defaultBlockState(),3);w.setBlock(site.east(),GhostFestival.TABLET.get().defaultBlockState().setValue(Gravestone.FACE,Direction.SOUTH),3);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);view(p,4,1.5,12.5,180,20);});
            case 935->{mc.options.hideGui=true;mc.getToasts().clear();}
            case 975->photo(mc,"zhongyuan_rewards.png");
            case 990->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("zhongyuan"),0);}
            case 1020->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"guide opening");photo(mc,"zhongyuan_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("zhongyuan"),4);}
            case 1050->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"guide reward");System.out.println("FOLKLORE_ZHONGYUAN_OK third_lamp_packet=ok confirmation=ok preparation=300 payment=once reveal_packet=ok repose_packet=ok no_per_soul_xp=ok reward=once homecoming=ok book=6");mc.stop();}
        }
    }
}
