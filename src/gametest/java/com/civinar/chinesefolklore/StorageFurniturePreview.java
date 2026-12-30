package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Real menu packets and read-only filter synchronization in a disposable flat world. */
final class StorageFurniturePreview {
    private static int ticks;private static BlockPos base;private static ItemStack original;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String msg) {if(!ok)throw new IllegalStateException(msg);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static BlockState block(String name) {return BuiltInRegistries.BLOCK.get(id(name)).defaultBlockState();}
    private static StorageFurniture.Contents medicine(ServerPlayer p) {return (StorageFurniture.Contents)p.serverLevel().getBlockEntity(base);}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(3500);p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.getAbilities().invulnerable=true;p.onUpdateAbilities();
        for(int x=-7;x<=11;x++)for(int z=-4;z<=11;z++)w.setBlock(base.offset(x,-1,z),block("polished_bluestone"),3);
        for(int x=-6;x<=10;x++)for(int y=0;y<6;y++) {
            String n=Math.floorMod(x+6,4)==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall";w.setBlock(base.offset(x,y,-2),block(n),3);
        }
        for(int x:new int[]{-4,2,8})w.setBlock(base.offset(x,3,-1),LANTERN.get().defaultBlockState(),3);
        int[] offsets={-3,0,4,7};
        for(int i=0;i<4;i++) {var b=StorageFurniture.ALL.get(i).get();var at=base.offset(offsets[i],0,0);var s=b.defaultBlockState().setValue(StorageFurniture.FACE,Direction.SOUTH);w.setBlock(at,s,3);b.setPlacedBy(w,at,s,p,new ItemStack(b));}
        original=new ItemStack(RitualWeapons.PEACH.get());original.setDamageValue(37);original.set(Rites.BLESSED.get(),true);original.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("药庐藏剑"));
        var cabinet=(StorageFurniture.Contents)w.getBlockEntity(base.offset(4,0,0));cabinet.setItem(53,original.copy());cabinet.setItem(0,new ItemStack(Fuzhou.COIN.get(),64));cabinet.setItem(1,new ItemStack(LANTERN.get(),12));
        p.getInventory().clearContent();p.getInventory().setItem(9,new ItemStack(CINNABAR.get(),40));p.getInventory().setItem(10,PotionContents.createItemStack(Items.POTION,Potions.HEALING));
        view(p,-.5,.02,2.8,180,2);
    }
    private static MedicineMenu menu(Minecraft mc) {check(mc.player.containerMenu instanceof MedicineMenu,"medicine menu not opened");return (MedicineMenu)mc.player.containerMenu;}
    private static void click(Minecraft mc,BlockPos at) {mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false));}
    private static void slot(Minecraft mc,int i,ClickType type) {mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId,i,0,type,mc.player);}
    private static void assignMode(Minecraft mc) {mc.screen.mouseClicked((mc.getWindow().getGuiScaledWidth()-368)/2.+300,(mc.getWindow().getGuiScaledHeight()-298)/2.+18,0);}
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Storage preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(55);run(mc,StorageFurniturePreview::setup);}
            case 65->click(mc,base.west().above());
            case 95->{var m=menu(mc);check(m.contents.getContainerSize()==36 && m.slots.size()==108,"medicine slot counts");slot(mc,36,ClickType.PICKUP);}
            case 125->{check(menu(mc).getCarried().getCount()==40,"carried sample packet");assignMode(mc);check(((StorageFurnitureClient.MedicineScreen)mc.screen).assigning,"filter button did not toggle");int i=20;var s=menu(mc).slots.get(i);mc.screen.mouseClicked((mc.getWindow().getGuiScaledWidth()-368)/2.+s.x+3,(mc.getWindow().getGuiScaledHeight()-298)/2.+s.y+3,0);}
            case 155->{var m=menu(mc);check(m.filters.getItem(20).is(CINNABAR.get()) && m.filters.getItem(20).getCount()==1 && m.getCarried().getCount()==40,"filter sync or sample consumed");run(mc,p->check(medicine(p).filters.getItem(20).is(CINNABAR.get()) && p.containerMenu.getCarried().getCount()==40,"server sample assignment"));assignMode(mc);slot(mc,36,ClickType.PICKUP);}
            case 185->slot(mc,36,ClickType.QUICK_MOVE);
            case 215->{var m=menu(mc);check(m.contents.getItem(20).getCount()==40 && m.contents.getItem(0).isEmpty() && m.getCarried().isEmpty(),"assigned quick move packet");run(mc,p->{check(medicine(p).getItem(20).getCount()==40 && p.getInventory().countItem(CINNABAR.get())==0,"server stock quantity");System.out.println("FOLKLORE_STORAGE_FILTERS_OK assign=screen sample=kept sync=viewer_only quick_move=assigned");});mc.player.closeContainer();}
            case 245->click(mc,base.above());
            case 275->{check(menu(mc).filters.getItem(20).is(CINNABAR.get()) && menu(mc).contents.getItem(20).getCount()==40,"reopen lost filter or stock");run(mc,p->{
                var c=medicine(p);c.setItem(0,PotionContents.createItemStack(Items.POTION,Potions.HEALING));c.filter(0,c.getItem(0));c.setItem(1,PotionContents.createItemStack(Items.POTION,Potions.WATER));c.filter(1,c.getItem(1));
                c.setItem(2,new ItemStack(Items.NETHER_WART,32));c.filter(2,c.getItem(2));c.setItem(3,new ItemStack(Items.BLAZE_POWDER,16));c.filter(3,c.getItem(3));
                c.setItem(4,new ItemStack(Items.GLISTERING_MELON_SLICE,8));c.filter(4,c.getItem(4));c.setItem(5,new ItemStack(Items.GHAST_TEAR,3));c.filter(5,c.getItem(5));c.filter(10,new ItemStack(Items.SUGAR));c.filter(12,new ItemStack(Items.SPIDER_EYE));
            });}
            case 310->{mc.options.hideGui=false;photo(mc,"storage_medicine.png");mc.player.closeContainer();run(mc,p->view(p,3.5,.02,2.8,180,2));}
            case 345->click(mc,base.offset(3,1,0));
            case 380->{check(mc.player.containerMenu instanceof ChestMenu,"general cabinet menu");var m=(ChestMenu)mc.player.containerMenu;check(m.getContainer().getContainerSize()==54 && ItemStack.matches(m.getContainer().getItem(53),original),"general cabinet components");photo(mc,"storage_cabinet.png");slot(mc,53,ClickType.QUICK_MOVE);}
            case 415->{check(((ChestMenu)mc.player.containerMenu).getContainer().getItem(53).isEmpty() && mc.player.getInventory().items.stream().anyMatch(it->ItemStack.matches(it,original)),"client withdrawal components");run(mc,p->{
                var c=(StorageFurniture.Contents)p.serverLevel().getBlockEntity(base.offset(4,0,0));check(c.getItem(53).isEmpty() && p.getInventory().items.stream().anyMatch(it->ItemStack.matches(it,original)),"server withdrawal components");System.out.println("FOLKLORE_STORAGE_CABINET_OK upper=shared slots=54 components=kept");
            });mc.player.closeContainer();}
            case 445->{mc.options.hideGui=true;run(mc,p->view(p,7.2,2.2,11.5,156,10));}
            case 485->photo(mc,"storage_court.png");
            case 510->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("storage_furniture"),0);}
            case 545->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"storage guide");photo(mc,"storage_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("storage_furniture"),2);}
            case 580->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"storage recipes");photo(mc,"storage_recipes.png");System.out.println("FOLKLORE_STORAGE_CLIENT_OK models=4 guide=4 packets=verified");mc.stop();}
        }
    }
}
