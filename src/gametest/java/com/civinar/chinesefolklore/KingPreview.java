package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.ClientPreview.photo;
import static com.civinar.chinesefolklore.CorpseKing.Move.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;

/** A disposable mortuary with an opened rear wall. The encounter uses the real menu and server timer. */
final class KingPreview {
    private static BlockPos site;
    private static CorpseKing king;
    private static long started;
    private static void view(ServerPlayer p,double x,double y,double z,float yaw,float pitch) {
        p.connection.teleport(site.getX()+.5+x,site.getY()+y,site.getZ()+.5+z,yaw,pitch);
    }
    private static void check(boolean ok,String message) { if (!ok) throw new IllegalStateException(message); }
    private static void hand(ServerPlayer p,ItemStack stack,boolean sneak) {
        p.setShiftKeyDown(sneak); p.setItemInHand(MAIN_HAND,stack);
        KingRitual.use(p.serverLevel(),site,p,MAIN_HAND);
    }
    private static void scene(ServerPlayer p) {
        var w=p.serverLevel(); p.setGameMode(GameType.CREATIVE); w.setDayTime(11200);
        site=new BlockPos(p.getBlockX(),-59,p.getBlockZ()); var start=site.offset(-14,-2,-3);
        var template=w.getStructureManager().get(id("mortuary/pond_rear")).orElseThrow();
        check(template.placeInWorld(w,start,start,new StructurePlaceSettings(),w.random,2),"rear hall");
        check(w.getBlockState(site).is(CoffinBlock.ROYAL.get()),"original special coffin");
        for (int x=-1;x<=1;x++) for (int z:new int[]{1,3}) for (int y=0;y<=2;y++) w.removeBlock(site.offset(x,y,z),false);
        for (var z:w.getEntitiesOfClass(PaperDoll.class,new net.minecraft.world.phys.AABB(site).inflate(36))) z.discard();
        view(p,0,0,3.7,180,9);
        System.out.println("FOLKLORE_BACK_HALL_OK "+site);
    }
    private static void place(ServerPlayer p,double x,double z,float yaw) {
        Vec3 at=Vec3.atBottomCenterOf(site).add(x,0,z);
        king.moveTo(at.x,at.y,at.z,yaw,0); king.setYRot(yaw); king.setYBodyRot(yaw); king.setYHeadRot(yaw);
        king.setDeltaMovement(Vec3.ZERO);
    }
    static void tick(Minecraft mc,int n) throws Exception {
        var server=mc.getSingleplayerServer(); var uuid=mc.player.getUUID();
        if (n==12) server.execute(()->scene(server.getPlayerList().getPlayer(uuid)));
        if (n==105) photo(mc,"king_seals.png");
        if (n==108) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);
            p.setGameMode(GameType.SURVIVAL);
            for (int i=0;i<3;i++) hand(p,ItemStack.EMPTY,true);
            hand(p,new ItemStack(Items.IRON_AXE),false); hand(p,ItemStack.EMPTY,false);
            check(p.containerMenu instanceof KingRitual,"confirmation");
        });
        if (n==132) {
            check(mc.screen instanceof KingScreen,"king menu"); photo(mc,"king_confirm.png");
            var gui=(KingScreen)mc.screen;
            gui.mouseClicked(gui.getGuiLeft()+181,gui.getGuiTop()+177,0);
            gui.mouseReleased(gui.getGuiLeft()+181,gui.getGuiTop()+177,0);
        }
        if (n>=142 && Boolean.getBoolean("folklore.kingFight")) {
            KingCombat.tick(mc,site,n);return;
        }
        if (n==142) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel(); var book=KingTrials.get(w);
            var call=book.calls.get(site); check(call!=null && call.end()>w.getGameTime() && book.at(site)==null,"three second wait");
            started=call.end(); p.setGameMode(GameType.CREATIVE);
        });
        if (n==217) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel(); var f=KingTrials.get(w).at(site);
            check(f!=null && f.participants.contains(uuid) && w.getGameTime()>=started,"failed to awaken");
            king=(CorpseKing)w.getEntity(f.king); check(king!=null && king.getHealth()==300,"king missing");
            System.out.println("FOLKLORE_KING_AWAKE_OK health="+king.getHealth()+" participants="+f.participants.size());
            king.setNoAi(true); place(p,0,18,13); view(p,-1.4,0,22.9,196,3);
        });
        if (n==273) photo(mc,"king_guard.png");
        if (n==278) {
            mc.options.hideGui=false;
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel();
                view(p,0,0,22.7,180,-2); place(p,0,18,0);
                var sword=new ItemStack(RitualWeapons.COINS.get());sword.set(Rites.BLESSED.get(),true);
                var mirror=new ItemStack(RitualWeapons.MIRROR.get());mirror.set(Rites.BLESSED.get(),true);
                p.setItemInHand(MAIN_HAND,sword);p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,mirror);
                king.setHealth(195); king.updatePhase();
                check(king.begin(QUAKE,p.position(),w.getGameTime()),"quake");
            });
        }
        if (n==299) {
            check(mc.player.getMainHandItem().is(RitualWeapons.COINS.get()) && RitualWeapons.readyMirror(mc.player.getOffhandItem()),"blessed pair");
            photo(mc,"king_bar.png");
        }
        if (n==302) {
            mc.options.hideGui=true;
            server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid); p.setGameMode(GameType.SPECTATOR);
                view(p,2.1,7.6,26.5,166,45);
            });
        }
        if (n==329) photo(mc,"king_quake.png");
        if (n==333) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel();
            p.setGameMode(GameType.SURVIVAL);view(p,0,0,22.7,180,0);
            p.setShiftKeyDown(true);
            check(RitualWeapons.MIRROR.get().use(w,p,net.minecraft.world.InteractionHand.OFF_HAND).getResult().consumesAction()
                    && king.move()==IDLE && king.restrained() && p.getOffhandItem().getDamageValue()==1,"mirror interruption");
            System.out.println("FOLKLORE_KING_MIRROR_OK quake interrupted");
            p.setShiftKeyDown(false); p.setGameMode(GameType.SPECTATOR);
            view(p,1.7,8,26.6,161,59);
        });
        if (n==377) server.execute(()->{
            var w=server.overworld();
            check(king.begin(BREATH,king.position().add(0,0,7),w.getGameTime()),"breath");
        });
        if (n==399) photo(mc,"king_cone.png");
        if (n==413) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel();
            king.advance(w,w.getGameTime()); king.setHealth(90); king.updatePhase();
            check(king.summon(w),"guards");
            view(p,-2,0,24.2,198,3);
        });
        if (n==447) photo(mc,"king_fury.png");
        if (n==449) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel();
            p.setGameMode(GameType.CREATIVE); var book=KingTrials.get(w);
            king.hurt(w.damageSources().playerAttack(p),999);
            check(book.at(site)==null && book.cleared.containsKey(site),"victory");
            check(Handbook.knowledge(p).getBoolean("kingSlain"),"slayer award");
            var head=CorpseKing.HEAD.get().defaultBlockState().setValue(KingHead.FACE,Direction.SOUTH);
            w.setBlock(site.offset(-1,0,17),head.setValue(KingHead.WALL,false),3);
            w.setBlock(site.offset(1,1,16),Blocks.DARK_OAK_LOG.defaultBlockState(),3);
            w.setBlock(site.offset(1,1,17),head.setValue(KingHead.WALL,true),3);
            view(p,0,0,20.4,180,13);
            System.out.println("FOLKLORE_KING_WIN_OK next="+book.cleared.get(site));
        });
        if (n==477) photo(mc,"king_trophy.png");
        if (n==480) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel();
            w.setDayTime(15600); view(p,0,0,3.7,180,8);
            KingTrials.get(w).cleared.put(site,w.getGameTime()-1);
            p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
            for (int i=0;i<5;i++) Trade.give(p,KingRitual.ingredient(i),KingRitual.PRICE[i]);
            check(KingRitual.canPay(p),"missing supplies before opening");
            KingRitual.use(w,site,p,MAIN_HAND);
        });
        if (n==516) {
            check(mc.screen instanceof KingScreen,"paid confirmation");
            var gui=(KingScreen)mc.screen;
            photo(mc,"king_repeat.png");
            var values=java.util.stream.IntStream.range(0,9).map(gui.getMenu().data::get).boxed().toList();
            check(gui.getMenu().data.get(KingRitual.READY)==1,"payment not ready "+values);
            gui.mouseClicked(gui.getGuiLeft()+181,gui.getGuiTop()+177,0);
            gui.mouseReleased(gui.getGuiLeft()+181,gui.getGuiTop()+177,0);
        }
        if (n==550) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel(); var call=KingTrials.get(w).calls.get(site);
            check(call!=null && call.paid() && call.end()-w.getGameTime()>120 && KingRitual.canPay(p),"charged before ritual");
            started=call.end();
        });
        if (n==752) server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid); var w=p.serverLevel(); var book=KingTrials.get(w);
            var f=book.at(site);
            check(f!=null && book.cleared.get(site)==started+KingTrials.COOLDOWN && !KingRitual.canPay(p)
                    && p.getInventory().countItem(Items.GLASS_BOTTLE)==1,"payment/clock");
            book.fail(w,f);
            check(book.cleared.containsKey(site),"lost cooldown");
            System.out.println("FOLKLORE_KING_PAID_OK consumed once, 1 bottle, 72000 ticks, failure retained");
        });
        if (n==770) mc.stop();
    }
}
