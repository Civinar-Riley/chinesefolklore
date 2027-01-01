package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.TaijiMural.*;
import static com.civinar.chinesefolklore.TemplePanel.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Exercise actual client placement and survival mining, then photograph the finished wall. */
final class TaijiMuralPreview {
    private static int ticks;private static BlockPos base;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String text) {if(!ok)throw new IllegalStateException(text);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}
            catch(Throwable e){failure=e;}finally{pending=false;}
        });
    }
    private static BlockState block(String name) {return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState();}
    private static BlockPos bottom() {return base.offset(0,1,1);}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);
    }
    private static void complete(ServerPlayer player,boolean exists) {
        for(int tile=0;tile<9;tile++) {
            var state=player.serverLevel().getBlockState(part(bottom(),Direction.SOUTH,tile));
            check(exists?state.is(MURAL.get()) && state.getValue(TILE)==tile && state.getValue(FACE)==Direction.SOUTH
                    :!state.is(MURAL.get()),"whole mural tile "+tile+" state "+state);
        }
    }
    private static void setup(ServerPlayer player) {
        base=new BlockPos(player.getBlockX(),-59,player.getBlockZ());var world=player.serverLevel();
        world.setDayTime(4500);player.setGameMode(GameType.SURVIVAL);player.getInventory().clearContent();
        player.getAbilities().invulnerable=true;player.getAbilities().mayfly=true;player.getAbilities().flying=true;player.onUpdateAbilities();
        for(int x=-6;x<=6;x++)for(int z=-3;z<=9;z++)world.setBlock(base.offset(x,-1,z),block("polished_bluestone"),3);
        for(int x=-5;x<=5;x++)for(int y=0;y<=5;y++) {
            world.setBlock(base.offset(x,y,0),block(y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall"),3);
            if(Math.abs(x)==4 && y<5)world.setBlock(base.offset(x,y,1),block("vermilion_pillar"),3);
        }
        for(int x=-5;x<=5;x++)world.setBlock(base.offset(x,5,1),block("eave_tile").setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH),3);
        for(int x=-1;x<=1;x++)world.setBlock(base.offset(x,0,1),Blocks.DARK_OAK_PLANKS.defaultBlockState(),3);
        for(int x:new int[]{-3,3}) {
            world.setBlock(base.offset(x,3,1),LANTERN.get().defaultBlockState(),3);
            world.setBlock(base.offset(x,0,3),block("square_base"),3);
        }
        player.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get(),2));view(player,.5,1.05,4.4,180,12);
    }
    private static void place(Minecraft mc) {
        mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(bottom().getBottomCenter(),Direction.UP,bottom().below(),false));
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Taiji mural preview failed",failure);if(pending)return;int n=++ticks;
        if(n>130 && n<180)mc.gameMode.continueDestroyBlock(part(bottom(),Direction.SOUTH,0),Direction.SOUTH);
        switch(n) {
            case 12->{mc.options.fov().set(54);run(mc,TaijiMuralPreview::setup);}
            case 60->{
                CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(),true,mc.level.registryAccess());
                check(BuiltInRegistries.CREATIVE_MODE_TAB.get(id(ID)).getDisplayItems().stream().anyMatch(i->i.is(MURAL.get().asItem())),"creative tab item missing");place(mc);
            }
            case 100->run(mc,p->{
                complete(p,true);check(p.getMainHandItem().getCount()==1,"placement consumed wrong number");
                var adv=p.server.getAdvancements().get(id("taiji_at_home"));check(adv!=null && p.getAdvancements().getOrStartProgress(adv).isDone(),"placement advancement missing");
                System.out.println("FOLKLORE_TAIJI_MURAL_PLACE_OK network=client_to_server parts=9 consumed=1 advancement=earned creative_tab=present");
                p.setItemInHand(MAIN_HAND,new ItemStack(Items.DIAMOND_AXE));
            });
            case 130->mc.gameMode.startDestroyBlock(part(bottom(),Direction.SOUTH,0),Direction.SOUTH);
            case 190->run(mc,p->{
                complete(p,false);long count=p.serverLevel().getEntitiesOfClass(ItemEntity.class,new AABB(bottom()).inflate(5)).stream().filter(e->e.getItem().is(MURAL.get().asItem())).mapToLong(e->e.getItem().getCount()).sum();
                check(count+p.getInventory().countItem(MURAL.get().asItem())==1,"survival recovery did not return exactly one");
                System.out.println("FOLKLORE_TAIJI_MURAL_BREAK_OK network=client_to_server clicked=upper_corner drops=1 orphans=0");
                p.serverLevel().getEntitiesOfClass(ItemEntity.class,new AABB(bottom()).inflate(5)).forEach(e->e.discard());
                p.getInventory().clearContent();p.setItemInHand(MAIN_HAND,new ItemStack(MURAL.get()));
            });
            case 225->place(mc);
            case 260->run(mc,p->{complete(p,true);check(p.getMainHandItem().isEmpty(),"replacement consumption");p.setGameMode(GameType.SPECTATOR);view(p,4.7,1.25,9,151,1);});
            case 300->{mc.options.hideGui=true;mc.getToasts().clear();}
            case 340->photo(mc,"taiji_mural_court.png");
            case 355->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("taiji_mural"),0);}
            case 400->{
                check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"mural handbook or recipe missing");
                photo(mc,"taiji_mural_book.png");
                System.out.println("FOLKLORE_TAIJI_MURAL_CLIENT_OK full_artwork=9 native_place_break_replace=verified handbook=2");mc.stop();
            }
        }
    }
}
