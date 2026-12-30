package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.CanopyBed.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Native client interaction packets in a disposable integrated world. */
final class CanopyBedPreview {
    private static int ticks;private static BlockPos base;private static Villager companion;
    private static volatile boolean pending;private static volatile Throwable failure;
    private static void check(boolean ok,String msg) {if(!ok)throw new IllegalStateException(msg);}
    private static void run(Minecraft mc,Consumer<ServerPlayer> work) {
        pending=true;var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable e){failure=e;}finally{pending=false;}});
    }
    private static BlockState block(String n) {return BuiltInRegistries.BLOCK.get(id(n)).defaultBlockState();}
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {p.connection.teleport(base.getX()+x,base.getY()+y,base.getZ()+z,yaw,pitch);}
    private static BlockState bed(ServerPlayer p) {return p.serverLevel().getBlockState(base);}
    private static BlockPos head(ServerPlayer p,int side) {return section(base,bed(p),4+side);}
    private static void setup(ServerPlayer p) {
        var w=p.serverLevel();base=new BlockPos(p.getBlockX(),-59,p.getBlockZ());w.setDayTime(4000);w.getServer().setDifficulty(Difficulty.PEACEFUL,true);w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,w.getServer());w.getGameRules().getRule(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE).set(101,w.getServer());p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();p.getAbilities().invulnerable=true;p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
        for(int x=-8;x<=13;x++)for(int z=-7;z<=7;z++)w.setBlock(base.offset(x,-1,z),block("polished_bluestone"),3);
        for(int x=-7;x<=12;x++)for(int y=0;y<=5;y++) {String n=x%4==0?"vermilion_pillar":y==0?"blue_bricks":y==4?"dark_oak_carved_beam":y==5?"roof_tiles":"lime_wall";w.setBlock(base.offset(x,y,-4),block(n),3);}
        for(int x:new int[]{-5,3,11})w.setBlock(base.offset(x,3,-3),LANTERN.get().defaultBlockState(),3);
        for(int i=0;i<6;i++) {var b=ALL.get(i).get();var at=base.offset((i%3)*4,0,(i/3)*5);var s=b.defaultBlockState().setValue(FACE,Direction.NORTH);w.setBlock(at,s,3);b.setPlacedBy(w,at,s,p,new ItemStack(b));}
        view(p,-.65,.1,-.8,-90,5);
    }
    private static void click(Minecraft mc,BlockPos at) {mc.gameMode.useItemOn(mc.player,MAIN_HAND,new BlockHitResult(at.getCenter(),Direction.WEST,at,false));}
    static void tick(Minecraft mc) throws Exception {
        if(failure!=null)throw new IllegalStateException("Canopy bed preview failed",failure);if(pending)return;int n=++ticks;
        switch(n) {
            case 12->{mc.options.fov().set(55);run(mc,CanopyBedPreview::setup);}
            case 65->click(mc,base);
            case 95->run(mc,p->{check(!p.isSleeping() && head(p,0).equals(p.getRespawnPosition()) && !p.isRespawnForced(),"daytime spawn is not native");System.out.println("FOLKLORE_BEDS_DAY_OK spawn=left forced=false");p.serverLevel().setDayTime(14000);});
            case 125->click(mc,base.above(2));
            case 165->{check(mc.player.isSleeping(),"client did not receive sleep pose");run(mc,p->{check(p.isSleeping() && p.getSleepingPos().filter(head(p,0)::equals).isPresent(),"canopy interaction selected wrong pillow");companion=EntityType.VILLAGER.create(p.serverLevel());companion.setNoAi(true);companion.setPos(head(p,1).getCenter());p.serverLevel().addFreshEntity(companion);companion.startSleeping(head(p,1));check(occupied(p.serverLevel(),head(p,0)) && occupied(p.serverLevel(),head(p,1)),"double sleeper occupancy");System.out.println("FOLKLORE_BEDS_SLEEP_OK packets=client_to_server pose=client_synced sides=independent");});}
            case 200->{mc.options.hideGui=false;photo(mc,"beds_sleep.png");run(mc,p->{p.stopSleepInBed(true,true);check(!occupied(p.serverLevel(),head(p,0)) && companion.isSleeping(),"wake disturbed other side");companion.stopSleeping();companion.discard();p.serverLevel().setDayTime(4000);view(p,1.5,.1,-.8,90,4);});}
            case 235->click(mc,base.east().above());
            case 265->run(mc,p->{
                check(head(p,1).equals(p.getRespawnPosition()) && !p.isSleeping(),"right side spawn not set");var head=head(p,1);var w=p.serverLevel();
                var transition=p.findRespawnPositionAndUseSpawnBlock(false,net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING);
                check(transition.newLevel()==w && transition.pos().distanceTo(head.getCenter())<5 && w.noCollision(p.getType().getDimensions().makeBoundingBox(transition.pos())),"native respawn transition unsafe");
                w.setDayTime(14000);
            });
            case 285->run(mc,p->{
                var w=p.serverLevel();var head=head(p,1);var mob=EntityType.ZOMBIE.create(w);mob.setNoAi(true);mob.setPos(head.getCenter().add(2,0,0));w.addFreshEntity(mob);
                var result=p.startSleepInBed(head);check(result.left().filter(problem->problem==net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_SAFE).isPresent() && !p.isSleeping(),"nearby monster did not prevent native sleep: "+result);mob.discard();w.setDayTime(4000);
                System.out.println("FOLKLORE_BEDS_RESPAWN_OK side=right transition=native safe=true monster=blocked");p.getAbilities().invulnerable=false;p.kill();
            });
            case 300->{check(!mc.player.isAlive(),"death was not synchronized");mc.player.respawn();}
            case 340->run(mc,p->{check(p.isAlive() && p.position().distanceTo(head(p,1).getCenter())<5 && wSafe(p),"actual death respawn missed bed or collided");System.out.println("FOLKLORE_BEDS_DEATH_RESPAWN_OK client=respawned position=safe_beside_right_pillow");p.getAbilities().invulnerable=true;p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();view(p,6.5,2.8,13.7,169,11);});
            case 355->{mc.options.hideGui=true;mc.getToasts().clear();}
            case 390->{photo(mc,"beds_court.png");run(mc,p->view(p,3.7,1.9,3.7,138,11));}
            case 430->photo(mc,"beds_detail.png");
            case 465->{mc.options.hideGui=false;vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("canopy_beds"),0);}
            case 505->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"canopy bed guide");photo(mc,"beds_book.png");vazkii.patchouli.api.PatchouliAPI.get().openBookEntry(Handbook.BOOK,id("canopy_beds"),2);}
            case 545->{check(mc.screen!=null && mc.screen.getClass().getSimpleName().equals("GuiBookEntry"),"canopy bed recipes");photo(mc,"beds_recipes.png");System.out.println("FOLKLORE_BEDS_CLIENT_OK models=6 guide=5 native_sleep_and_spawn=verified");mc.stop();}
        }
    }
    private static boolean wSafe(ServerPlayer p) {return p.serverLevel().noCollision(p,p.getBoundingBox());}
}
