package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.OfferingTable.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Normal client interaction packets plus final images in a disposable courtyard. */
final class LongTablePreview {
    private static int ticks;private static BlockPos base;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String msg) {if(!ok)throw new IllegalStateException(msg);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static ItemStack item(int i) {
        return new ItemStack(switch(i) {case 0->RitualWeapons.PEACH.get();case 1->RitualWeapons.MIRROR.get();case 2->Rites.BELL.get();case 3->Items.APPLE;case 4->Economy.RICE_BOWL.get();default->BuiltInRegistries.ITEM.get(id("luopan"));});
    }
    private static BlockState block(String n) {return BuiltInRegistries.BLOCK.get(id(n)).defaultBlockState();}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);}
    private static void table(ServerPlayer p,boolean dark,int x,int z) {
        var w=p.serverLevel();var at=base.offset(x,0,z);var b=(dark?Rites.DARK_BENCH:Rites.PEACH_BENCH).get();var s=b.defaultBlockState();w.setBlock(at,s,3);b.setPlacedBy(w,at,s,p,new ItemStack(b));
        for(int part=1;part<=2;part++){var c=(Offerings)w.getBlockEntity(section(at,s,part));for(int i=0;i<3;i++)c.items.set(i,item((part-1)*3+i));c.sync();}
    }
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(4000);w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,w.getServer());p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();p.getAbilities().invulnerable=true;p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
        for(int x=-12;x<=14;x++)for(int z=-12;z<=10;z++)w.setBlock(base.offset(x,-1,z),block("polished_bluestone"),3);
        for(int x=-7;x<=8;x++)for(int y=0;y<=5;y++)w.setBlock(base.offset(x,y,5),block(x%4==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall"),3);
        for(int x:new int[]{-4,0,4,8})w.setBlock(base.offset(x,3,4),LANTERN.get().defaultBlockState(),3);
        table(p,true,4,2);table(p,false,-4,1);
        p.setItemInHand(MAIN_HAND,new ItemStack(Rites.PEACH_BENCH.get(),2));view(p,.5,.05,-2.1,0,34);
    }
    private static void click(Minecraft mc,int i) {
        var at=base.east(i/3);var s=Rites.PEACH_BENCH.get().defaultBlockState();mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(LongTableTests.hit(at,s,i%3),Direction.UP,at,false));
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Long table preview failed",failure);if(pending)return;int n=++ticks;
        if(n>=120 && n<=340 && n%40==0){int i=(n-120)/40;run(mc,p->p.setItemInHand(MAIN_HAND,item(i)));}
        if(n>=140 && n<=340 && (n-140)%40==0)click(mc,(n-140)/40);
        switch(n) {
            case 12->{mc.options.fov().set(58);run(mc,LongTablePreview::setup);}
            case 65->mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(Vec3.atBottomCenterOf(base),Direction.UP,base.below(),false));
            case 100->run(mc,p->{var w=p.serverLevel();check(w.getBlockState(base).is(Rites.PEACH_BENCH.get()) && w.getBlockState(base.east()).is(Rites.PEACH_BENCH.get()) && p.getMainHandItem().getCount()==1,"network placement/consumption");System.out.println("FOLKLORE_LONG_TABLE_PLACE_OK packets=client_to_server parts=2 consumed=1");});
            case 380->run(mc,p->{var w=p.serverLevel();for(int i=0;i<6;i++)check(ItemStack.matches(((Offerings)w.getBlockEntity(base.east(i/3))).items.get(i%3),item(i)),"network six displays "+i);p.setItemInHand(MAIN_HAND,new ItemStack(Items.STICK,3));});
            case 390->mc.options.keyShift.setDown(true);
            case 420->click(mc,0);
            case 450->{mc.options.keyShift.setDown(false);run(mc,p->{check(((Offerings)p.serverLevel().getBlockEntity(base)).rotation[0]==1 && p.getMainHandItem().getCount()==3,"network sneak rotation");p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);});}
            case 480->click(mc,1);
            case 510->run(mc,p->{var c=(Offerings)p.serverLevel().getBlockEntity(base);check(c.items.get(1).isEmpty() && p.getInventory().countItem(RitualWeapons.MIRROR.get())==1,"network retrieval");System.out.println("FOLKLORE_LONG_TABLE_DISPLAY_OK positions=6 rotate=1 retrieve=1 packets=client_to_server");p.setGameMode(GameType.CREATIVE);});
            case 540->mc.gameMode.startDestroyBlock(base.east(),Direction.NORTH);
            case 570->run(mc,p->{var w=p.serverLevel();check(w.isEmptyBlock(base) && w.isEmptyBlock(base.east()),"network dismantle orphan");System.out.println("FOLKLORE_LONG_TABLE_BREAK_OK clicked=companion parts_removed=2");w.removeBlock(base.offset(-4,0,1),false);w.getEntitiesOfClass(ItemEntity.class,new AABB(base).inflate(15)).forEach(Entity::discard);table(p,false,0,0);p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);p.getAbilities().flying=true;p.onUpdateAbilities();view(p,-2.4,1.4,-3.8,-40,14);});
            case 605->{mc.options.hideGui=true;mc.getToasts().clear();}
            case 650->{photo(mc,"long_tables_court.png");run(mc,p->view(p,.6,1.05,-2.5,0,6));}
            case 695->photo(mc,"long_table_six_displays.png");
            case 740->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("long_tables"),0);}
            case 780->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"long table guide");photo(mc,"long_tables_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("long_tables"),2);}
            case 825->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"altar upgrade guide");photo(mc,"long_tables_upgrade.png");System.out.println("FOLKLORE_LONG_TABLE_CLIENT_OK models=2 guide=4 native_interactions=verified");mc.stop();}
        }
    }
}
