package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.WallDecor.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Native placement, editor packets, sealing and recovery in a disposable gallery courtyard. */
final class WallDecorPreview {
    private static int ticks;private static BlockPos base;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String text) {if(!ok)throw new IllegalStateException(text);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> action) {
        pending=true;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static BlockPos plaque() {return base.offset(0,2,0);}
    private static BlockState block(String name) {return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState();}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);}
    private static void put(ServerPlayer p,int x,int y,BlockState state) {p.serverLevel().setBlock(base.offset(x,y,0),state,3);}
    private static Writing writing(ServerPlayer p) {return (Writing)p.serverLevel().getBlockEntity(plaque());}
    private static void setup(ServerPlayer p) {
        base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());var w=p.serverLevel();w.setDayTime(4000);w.setWeatherParameters(20000,0,false,false);p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();p.getAbilities().invulnerable=true;p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
        for(int x=-11;x<=11;x++)for(int z=-6;z<=13;z++)w.setBlock(base.offset(x,-1,z),block(x%3==0?"polished_bluestone":"bluestone"),3);
        for(int x=-7;x<=7;x++)for(int y=0;y<=6;y++)w.setBlock(base.offset(x,y,-1),block(Math.abs(x)==6?"vermilion_pillar":y==0?"blue_bricks":y==5?"dark_oak_carved_beam":y==6?"roof_tiles":"lime_wall"),3);
        for(int x:new int[]{-5,5})w.setBlock(base.offset(x,4,0),LANTERN.get().defaultBlockState().setValue(PeachLantern.SUPPORT,PeachLantern.Mount.NORTH),3);
        for(int[] art:new int[][]{{-4,0},{-2,0},{2,2}})put(p,art[0],2,SCROLL.get().defaultBlockState().setValue(FACE,Direction.SOUTH).setValue(STYLE,art[1]));
        put(p,4,2,TAIJI.get().defaultBlockState().setValue(FACE,Direction.SOUTH));
        for(int x:new int[]{-5,5}) {w.setBlock(base.offset(x,0,1),Blocks.POLISHED_ANDESITE.defaultBlockState(),3);w.setBlock(base.offset(x,1,1),Blocks.POTTED_BAMBOO.defaultBlockState(),3);}
        p.setItemInHand(MAIN_HAND,new ItemStack(PLAQUE.get(),2));view(p,.5,.85,3.1,180,0);
    }
    private static void click(Minecraft mc,BlockPos at) {mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));}
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Wall decor preview failed",failure);if(pending)return;int n=++ticks;
        if(n>400 && n<430)mc.gameMode.continueDestroyBlock(plaque(),Direction.SOUTH);
        switch(n) {
            case 12->{mc.options.fov().set(55);run(mc,WallDecorPreview::setup);}
            case 60->click(mc,plaque().north());
            case 85->run(mc,p->{check(p.serverLevel().getBlockState(plaque()).is(PLAQUE.get()) && p.getMainHandItem().getCount()==1,"native placement");p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);});
            case 105->click(mc,plaque());
            case 125->{check(mc.screen instanceof WallDecorClient.PlaqueScreen,"editor open");var screen=(WallDecorClient.PlaqueScreen)mc.screen;screen.input.setValue("取消测试");screen.onClose();}
            case 140->run(mc,p->check(writing(p).text.equals(PRESETS[0]),"cancel changed writing"));
            case 155->click(mc,plaque());
            case 175->{check(mc.screen instanceof WallDecorClient.PlaqueScreen,"editor reopen");var screen=(WallDecorClient.PlaqueScreen)mc.screen;screen.input.setValue("小院听风");screen.color.onPress();}
            case 205->{mc.options.hideGui=false;photo(mc,"wall_decor_editor.png");}
            case 215->((WallDecorClient.PlaqueScreen)mc.screen).save.onPress();
            case 245->{check(mc.level.getBlockEntity(plaque()) instanceof Writing t && t.text.equals("小院听风") && !t.gold,"client text sync");run(mc,p->{check(writing(p).text.equals("小院听风") && !writing(p).gold,"save packet");p.setItemInHand(MAIN_HAND,new ItemStack(Items.HONEYCOMB,2));});}
            case 270,285->click(mc,plaque());
            case 310->run(mc,p->{check(writing(p).waxed && p.getMainHandItem().getCount()==1,"seal count");p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);});
            case 330->click(mc,plaque());
            case 360->{check(!(mc.screen instanceof WallDecorClient.PlaqueScreen),"sealed plaque reopened");mc.options.hideGui=true;run(mc,p->{p.getAbilities().flying=false;p.onUpdateAbilities();view(p,.5,0,3.1,180,-16);});}
            case 400->{mc.options.keyAttack.setDown(true);mc.gameMode.startDestroyBlock(plaque(),Direction.SOUTH);}
            case 430->{mc.options.keyAttack.setDown(false);mc.gameMode.stopDestroyBlock();}
            case 450->run(mc,p->{var w=p.serverLevel();check(w.isEmptyBlock(plaque()),"native mining");var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(plaque()).inflate(2),e->e.getItem().is(PLAQUE.get().asItem()));check(drops.size()==1,"plaque recovery count");p.setItemInHand(MAIN_HAND,drops.getFirst().getItem().copy());drops.forEach(Entity::discard);});
            case 480->click(mc,plaque().north());
            case 510->run(mc,p->{var t=writing(p);check(t!=null && t.text.equals("小院听风") && !t.gold && t.waxed,"native replacement data");p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);System.out.println("FOLKLORE_WALL_DECOR_NATIVE_OK place=1 cancel=ok save_packet=ok seal_cost=1 mined_drop=1 re_place=preserved");});
            case 550->click(mc,base.offset(-2,2,0));
            case 575->run(mc,p->{check(p.serverLevel().getBlockState(base.offset(-2,2,0)).getValue(STYLE)==1,"native scroll cycle");p.setGameMode(GameType.SPECTATOR);view(p,.5,1.05,8.9,180,0);});
            case 600->{mc.options.fov().set(57);mc.getToasts().clear();}
            case 630->photo(mc,"wall_decor_gallery.png");
            case 640->{mc.options.fov().set(40);run(mc,p->view(p,.5,.85,2.8,180,0));}
            case 665->photo(mc,"wall_decor_plaque.png");
            case 680->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("wall_decor"),0);}
            case 715->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"wall decor guide");photo(mc,"wall_decor_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("wall_decor"),2);}
            case 750->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"plaque guide");photo(mc,"wall_decor_plaque_book.png");System.out.println("FOLKLORE_WALL_DECOR_CLIENT_OK scroll_styles=3 chart=1 plaque=1 native_interactions=verified guide=4");mc.stop();}
        }
    }
}
