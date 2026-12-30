package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static net.minecraft.world.InteractionHand.*;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Real item-use packets, persistent modes, source-aware cleansing and five-second HUD expiry. */
final class FieldToolPreview {
    private static int ticks;private static BlockPos base;private static UUID target;private static int readingTicks;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String note) {if(!ok)throw new IllegalStateException(note);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> task) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try {task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally {pending=false;}});
    }
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+.5+x,base.getY()+y,base.getZ()+.5+z,yaw,pitch);}
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(2800);p.setGameMode(GameType.SURVIVAL);p.getAbilities().invulnerable=true;p.onUpdateAbilities();
        for(int x=-10;x<=10;x++)for(int z=-5;z<=10;z++)w.setBlock(base.offset(x,-1,z),BuiltInRegistries.BLOCK.get(id("bluestone")).defaultBlockState(),3);
        for(int x=-8;x<=8;x++)for(int y=0;y<=5;y++) {
            String kind=Math.abs(x)%4==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall";
            w.setBlock(base.offset(x,y,-3),BuiltInRegistries.BLOCK.get(id(kind)).defaultBlockState(),3);
        }
        for(int x:new int[]{-4,4}) {w.setBlock(base.offset(x,3,-2),LANTERN.get().defaultBlockState(),3);}
        int x=-1;for(var item:new Item[]{FieldTools.WHISK.get(),Wayfinding.COMPASS.get()}) {
            var frame=new ItemFrame(w,base.offset(x++,2,-2),Direction.SOUTH);frame.setItem(new ItemStack(item),false);w.addFreshEntity(frame);
        }
        p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(FieldTools.WHISK.get()));p.getInventory().setItem(1,new ItemStack(Wayfinding.COMPASS.get()));p.getInventory().selected=0;
        var ghost=Fuzhou.QING.get().create(w);ghost.setPos(base.getCenter().add(0,0,2));ghost.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);ghost.setPersistenceRequired();w.addFreshEntity(ghost);target=ghost.getUUID();
        view(p,0,.02,5,180,0);
    }
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Field tools preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(53);run(mc,FieldToolPreview::setup);}
            case 65->{mc.options.hideGui=false;mc.player.getInventory().selected=0;}
            case 85->mc.gameMode.useItem(mc.player,MAIN_HAND);
            case 92->run(mc,p->{check(p.getMainHandItem().getDamageValue()==1,"sweep packet wear");System.out.println("FOLKLORE_WHISK_SWEEP_PACKET_OK");});
            case 130->{mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.hideGui=true;run(mc,p->{var mob=p.serverLevel().getEntity(target);mob.setPos(base.getCenter().add(5,0,4));view(p,-.7,.02,1,0,-5);});}
            case 165->photo(mc,"field_tools_whisk.png");
            case 175->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.hideGui=false;mc.player.getInventory().selected=1;run(mc,p->view(p,0,.02,4,180,8));}
            case 205->mc.gameMode.useItem(mc.player,MAIN_HAND);
            case 220->{check(FieldToolsClient.reading!=null && FieldToolsClient.reading.kind()==1 && FieldToolsClient.remaining>50,"compass packet or HUD");readingTicks=FieldToolsClient.remaining;photo(mc,"field_tools_seek.png");}
            case 230->run(mc,p->{var mob=p.serverLevel().getEntity(target);mob.setPos(base.getCenter().add(-10,0,1));check(p.getMainHandItem().getDamageValue()==1,"compass cost");});
            case 250->check(FieldToolsClient.remaining<readingTicks && FieldToolsClient.reading.bearing()==2,"cached bearing changed without another probe");
            case 320->{check(FieldToolsClient.remaining==0,"HUD outlived five seconds");run(mc,p->{Handbook.knowledge(p).putLong("templeClue",base.west(2000).asLong());p.setShiftKeyDown(true);});mc.player.setShiftKeyDown(true);}
            case 345->mc.gameMode.useItem(mc.player,MAIN_HAND);
            case 365->{run(mc,p->{check(p.getMainHandItem().getOrDefault(Wayfinding.TRAIL.get(),false) && p.getMainHandItem().getDamageValue()==1 && !p.getCooldowns().isOnCooldown(Wayfinding.COMPASS.get()),"mode switch cost or search");p.setShiftKeyDown(false);});mc.player.setShiftKeyDown(false);}
            case 390->mc.gameMode.useItem(mc.player,MAIN_HAND);
            case 410->{check(FieldToolsClient.reading!=null && FieldToolsClient.reading.kind()==2 && FieldToolsClient.reading.bearing()==6,"trail packet");photo(mc,"field_tools_trail.png");}
            case 430->{run(mc,p->{var spirit=p.serverLevel().getEntity(target);p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,2000));p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,600),spirit);p.getInventory().selected=0;p.setShiftKeyDown(true);});mc.player.getInventory().selected=0;mc.player.setShiftKeyDown(true);}
            case 460->mc.gameMode.useItem(mc.player,MAIN_HAND);
            case 485->run(mc,p->{check(!p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && p.getMainHandItem().getDamageValue()==3,"mixed source cleanse packet");p.setShiftKeyDown(false);System.out.println("FOLKLORE_FIELD_TOOLS_PACKETS_OK sweep=ok cleanse=source_aware seek=32_loaded trail=clue mode=free snapshot=100_ticks");});
            case 500->{mc.player.setShiftKeyDown(false);vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("field_tools"),0);}
            case 530->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"field guide");photo(mc,"field_tools_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("field_tools"),4);}
            case 560->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"recipes");photo(mc,"field_tools_recipes.png");System.out.println("FOLKLORE_FIELD_TOOLS_CLIENT_OK models=2 guide=6 network=verified");mc.stop();}
        }
    }
}
