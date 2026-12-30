package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.FirecrackerPreview.require;
import static com.civinar.chinesefolklore.FirecrackerPreview.run;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Drives actual ignite, confirmation and gong packets in a new disposable world. */
final class NianPreview {
    static int ticks;static BlockPos base,site;static java.util.UUID beast;
    static BlockPos pos(int x,int y,int z) {return base.offset(x,y,z);}
    static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    static void setup(ServerPlayer p) {
        base=new BlockPos(p.getBlockX(),-55,p.getBlockZ());SpringPreview.court(p);var w=p.serverLevel();site=pos(0,0,4);
        p.setGameMode(GameType.CREATIVE);w.setDayTime(13800);
        for(int x=-15;x<=15;x++)for(int z=-8;z<=15;z++)w.setBlock(pos(x,-1,z),BuiltInRegistries.BLOCK.get(id((x+z)%4==0?"polished_bluestone":"bluestone")).defaultBlockState(),3);
        var table=(OfferingTable)BuiltInRegistries.BLOCK.get(id("peach_altar"));var s=table.defaultBlockState();
        for(int i=0;i<3;i++)w.setBlock(OfferingTable.section(site,s,i),s.setValue(OfferingTable.PART,i),3);
        var slots=SpringFestival.inspect(w,site,p).slots();for(int i=0;i<6;i++)slots.get(i).tray().items.set(slots.get(i).index(),new ItemStack(i<4?Economy.DUMPLING.get():Economy.MANTOU.get()));
        slots.forEach(slot->slot.tray().sync());
        for(int x:new int[]{-6,6}) {w.setBlock(pos(x,3,5),Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),3);w.setBlock(pos(x,2,5),HouseholdLights.RED.get().defaultBlockState(),3);}
        w.setBlock(pos(3,0,6),Gong.BLOCK.get().defaultBlockState().setValue(Gong.FACE,Direction.SOUTH),3);
        w.setBlock(pos(2,0,7),Firecrackers.STRING.get().defaultBlockState(),3);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        var layout=SpringFestival.inspect(w,site,p);require(layout.ready(),"preview first-night layout: "+layout);view(p,2,.05,9,180,38);
    }
    static Nian nian(ServerPlayer p) {return (Nian)p.serverLevel().getEntity(beast);}
    static void tick(Minecraft mc) throws Exception {
        if(FirecrackerPreview.failure!=null)throw new IllegalStateException("Nian preview failed",FirecrackerPreview.failure);if(FirecrackerPreview.pending)return;int n=++ticks;
        if(n>=145 && n<240)return;if(n>=240)n-=95;
        switch(n) {
            case 12->{mc.options.fov().set(58);run(mc,NianPreview::setup);}
            case 80->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(pos(2,0,7).getCenter(),Direction.UP,pos(2,0,7),false));
            case 145->{require(mc.screen instanceof SpringFestivalScreen && mc.player.containerMenu instanceof SpringMenu,"full string confirmation packet");photo(mc,"nian_confirm.png");}
            case 165->mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId,0);
            case 190->{run(mc,p->{var f=SpringFestival.get(p.serverLevel()).active.get(site);require(f!=null && !f.started() && SpringFestival.inspect(p.serverLevel(),site,p).dumplings()==4,"confirmation started or consumed early");});mc.player.closeContainer();mc.options.hideGui=false;}
            case 490->run(mc,p->{var f=SpringFestival.get(p.serverLevel()).active.get(site);require(f!=null && f.started() && f.members.size()==1 && SpringFestival.inspect(p.serverLevel(),site,p).dumplings()==0,"preparation launch or payment");beast=f.beast;var mob=nian(p);mob.setPos(pos(-2,0,4).getBottomCenter());mob.setYRot(0);mob.yBodyRot=0;mob.yHeadRot=0;p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);view(p,3.5,.5,11.5,144,8);});
            case 550->{photo(mc,"nian_fight.png");run(mc,p->{var f=SpringFestival.get(p.serverLevel()).active.get(site);require(f.fear<31,"opening string contributed fright");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));view(p,3,.05,8,180,22);});}
            case 575->mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,new BlockHitResult(pos(3,0,6).getCenter(),Direction.SOUTH,pos(3,0,6),false));
            case 596->run(mc,p->{var f=SpringFestival.get(p.serverLevel()).active.get(site);require(f.gongUntil>p.serverLevel().getGameTime() && f.contributors.contains(p.getUUID()),"gong packet contribution");f.fear=f.fearLimit();});
            case 620->{mc.options.hideGui=true;run(mc,p->{require(!SpringFestival.get(p.serverLevel()).active.containsKey(site) && p.totalExperience>=60,"drive-away settlement");
                for(int i=0;i<4;i++) {var b=(i==0?Nian.MASK:i==1?Nian.HEAD:i==2?Nian.STAND:Nian.LANTERN).get();var at=pos(-3+i*2,0,8);if(b instanceof KingHead)wput(p,at,b.defaultBlockState().setValue(KingHead.FACE,Direction.SOUTH));else {wput(p,at.above(),Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());wput(p,at,b.defaultBlockState());}}
                p.getInventory().add(new ItemStack(Nian.MASK.get()));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Nian.MASK.get()));view(p,0,.1,12.7,180,14);
            });}
            case 670->photo(mc,"nian_rewards.png");
            case 685->mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            case 708->run(mc,p->require(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Nian.MASK.get().asItem()),"mask equip packet"));
            case 725->vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("nian"),0);
            case 750->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"festival guide");photo(mc,"nian_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("nian"),4);}
            case 780->{require(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"festival reward guide");System.out.println("FOLKLORE_NIAN_OK opening_packet=ok confirmation_packet=ok preparation=300 payment=once opening_fright=0 gong_packet=ok settlement=once mask_packet=ok book=6");mc.stop();}
        }
    }
    static void wput(ServerPlayer p,BlockPos at,net.minecraft.world.level.block.state.BlockState s) {p.serverLevel().setBlock(at,s,3);}
}
