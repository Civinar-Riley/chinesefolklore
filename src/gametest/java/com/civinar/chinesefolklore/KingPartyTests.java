package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Exercise server player lookup, the real confirmation menu and individual progression. */
@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class KingPartyTests {
    private static ServerPlayer join(GameTestHelper h,String role,int offset) {
        var player=connect(h,new GameProfile(UUID.randomUUID(),role),offset);
        h.assertTrue(Commission.KING.accept(player),"accept "+role);
        return player;
    }
    private static ServerPlayer connect(GameTestHelper h,GameProfile profile,int offset) {
        var w=h.getLevel(); var server=w.getServer();
        var cookie=CommonListenerCookie.createInitial(profile,false);
        var player=new ServerPlayer(server,w,cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection,player,cookie);
        var pos=h.absolutePos(P.offset(offset,0,3)); player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        return player;
    }
    private static void leave(ServerPlayer... players) {
        for (var player:players) {
            player.server.getPlayerList().remove(player);
            ((EmbeddedChannel)player.connection.getConnection().channel()).finishAndReleaseAll();
        }
    }
    private static void place(GameTestHelper h,String key,Rotation rotation) {
        var w=h.getLevel(); var at=h.absolutePos(P); var settings=new StructurePlaceSettings().setRotation(rotation);
        var block=CoffinBlock.ROYAL.get();
        var template=w.getStructureManager().get(id("mortuary/"+key+"_rear")).orElseThrow();
        var pair=template.filterBlocks(at,settings,block);
        h.assertTrue(pair.size()==2,"special coffin in "+key);
        var bottom=pair.stream().min(Comparator.comparingInt(i->i.pos().getY())).orElseThrow();
        var top=pair.stream().max(Comparator.comparingInt(i->i.pos().getY())).orElseThrow();
        h.assertTrue(top.pos().equals(bottom.pos().above()),"broken pair");
        KingTrials.get(w).removeSite(w,at);
        w.setBlock(at,bottom.state(),3); w.setBlock(at.above(),top.state(),3);
    }
    @GameTest(template="empty") public static void allHalls(GameTestHelper h) {
        var w=h.getLevel();var at=h.absolutePos(P);var block=CoffinBlock.ROYAL.get();
        for (var key:List.of("gallery","pond","west")) for (var rotation:Rotation.values()) {
            var normal=w.getStructureManager().get(id("mortuary/"+key)).orElseThrow();
            h.assertTrue(normal.filterBlocks(at,new StructurePlaceSettings().setRotation(rotation),block).isEmpty(),"ordinary "+key);
            place(h,key,rotation);
            var p=EscortTests.player(h);p.setPos(at.south(2).getCenter());p.setShiftKeyDown(true);
            for (int i=0;i<3;i++) {
                h.useBlock(i==1?P:P.above(),p);
                h.assertTrue(KingRitual.step(w.getBlockState(at))==i+1,"peel "+i+" in "+key+rotation);
            }
            p.setShiftKeyDown(false); var axe=new ItemStack(Items.IRON_AXE);
            p.setItemInHand(MAIN_HAND,axe);h.useBlock(P,p);
            h.assertTrue(axe.getDamageValue()==1 && KingRitual.step(w.getBlockState(at))==4,"chain "+key);
            w.removeBlock(at,false);h.assertTrue(!w.getBlockState(at.above()).is(block),"orphan");
        }
        h.succeed();
    }
    private static ServerPlayer open(GameTestHelper h,String name) {
        for (int x=-4;x<=4;x++) for (int z=-4;z<=4;z++) h.setBlock(P.offset(x,-1,z),Blocks.STONE);
        place(h,"pond",Rotation.NONE);
        var lead=join(h,name,0);
        lead.setShiftKeyDown(true);for (int i=0;i<3;i++) h.useBlock(P,lead);
        lead.setShiftKeyDown(false);lead.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_AXE)); h.useBlock(P,lead);
        lead.setItemInHand(MAIN_HAND,ItemStack.EMPTY); h.useBlock(P.above(),lead);
        h.assertTrue(lead.containerMenu instanceof KingRitual && lead.containerMenu.clickMenuButton(lead,0),"confirmation");
        return lead;
    }
    private static CorpseKing awake(GameTestHelper h) {
        var w=h.getLevel();var f=KingTrials.get(w).at(h.absolutePos(P));
        h.assertTrue(f!=null && w.getEntity(f.king) instanceof CorpseKing,"no encounter");
        return (CorpseKing)w.getEntity(f.king);
    }
    @GameTest(template="empty",batch="king_party",timeoutTicks=140) public static void sharedVictory(GameTestHelper h) {
        var w=h.getLevel();var site=h.absolutePos(P);var book=KingTrials.get(w);
        var opener=open(h,"Opener");var fighter=join(h,"Fighter",-1);
        var healer=join(h,"Medic",1);var watcher=join(h,"Watcher",2);
        h.runAfterDelay(55,()->h.assertTrue(book.at(site)==null,"early spawn"));
        h.runAfterDelay(65,()->{
            var king=awake(h);
            h.assertTrue(king.getHealth()==300 && king.hurt(w.damageSources().playerAttack(fighter),10),"damage");
            opener.setHealth(10);var potion=new ThrownPotion(w,healer);
            var splash=new ItemStack(Items.SPLASH_POTION);
            splash.set(DataComponents.POTION_CONTENTS,new PotionContents(Potions.HEALING));
            potion.setItem(splash);potion.setPos(opener.getX(),opener.getY()+.25,opener.getZ());
            potion.setDeltaMovement(0,-.9,0);w.addFreshEntity(potion);
        });
        h.runAfterDelay(71,()->{
            h.assertTrue(opener.getHealth()>10 && book.at(site).participants.size()==3,"splash heal or watcher credit");
            awake(h).hurt(w.damageSources().playerAttack(fighter),1000);
            var adv=w.getServer().getAdvancements().get(id("king_slayer"));
            for (var p:List.of(opener,fighter,healer,watcher)) {
                boolean earned=p!=watcher;
                h.assertTrue(p.getAdvancements().getOrStartProgress(adv).isDone()==earned && Commission.KING.progress(p)==(earned?1:0)
                        && Commission.KING.claim(p)==earned && !Commission.KING.claim(p),"credit "+p.getName().getString());
            }
            var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(site).inflate(5),i->i.getItem().is(CorpseKing.PLATE.get()));
            h.assertTrue(drops.size()==1 && drops.getFirst().getItem().getCount()>=2 && drops.getFirst().getItem().getCount()<=4,"single payout");
            leave(opener,fighter,healer,watcher);h.succeed();
        });
    }
    @GameTest(template="empty",batch="king_reconnect",timeoutTicks=120) public static void returnAfterVictory(GameTestHelper h) {
        var w=h.getLevel();var lead=open(h,"Captain");var ally=join(h,"Returning",1);
        var profile=ally.getGameProfile();
        h.runAfterDelay(65,()->{
            h.assertTrue(awake(h).bind(ally),"not participating");leave(ally);
        });
        h.runAfterDelay(69,()->{
            awake(h).hurt(w.damageSources().playerAttack(lead),1000);
            h.assertTrue(Commission.KING.progress(lead)==1 && Commission.KING.progress(ally)==0,"absent at victory");
        });
        h.runAfterDelay(74,()->{
            var back=connect(h,profile,1);
            var adv=w.getServer().getAdvancements().get(id("king_slayer"));
            h.assertTrue(back.getAdvancements().getOrStartProgress(adv).isDone() && Commission.KING.claim(back),"no login credit");
            leave(back);
        });
        h.runAfterDelay(80,()->{
            var again=connect(h,profile,1);
            h.assertTrue(!Commission.KING.claim(again) && again.getInventory().countItem(CorpseKing.SHARD.get())==1,"repeat login paid twice");
            leave(lead,again);h.succeed();
        });
    }
    @GameTest(template="empty",batch="king_defeat",timeoutTicks=120) public static void lastSurvivor(GameTestHelper h) {
        var w=h.getLevel();var site=h.absolutePos(P);var book=KingTrials.get(w);
        var lead=open(h,"Leader");var ally=join(h,"Ally",1);
        h.runAfterDelay(65,()->{
            var k=awake(h);h.assertTrue(k.bind(ally) && k.summon(w),"ally or guards");
            lead.hurt(w.damageSources().genericKill(),1000);
        });
        h.runAfterDelay(68,()->{
            h.assertTrue(!lead.isAlive() && ally.isAlive() && book.at(site)!=null,"early defeat");
            var k=awake(h);var guards=Set.copyOf(book.at(site).guards);
            ally.hurt(w.damageSources().genericKill(),1000);
            h.runAfterDelay(3,()->{
                h.assertTrue(!ally.isAlive() && k.isRemoved() && book.at(site)==null && !book.cleared.containsKey(site),"failed to reset");
                for (var id:guards) h.assertTrue(w.getEntity(id)==null || w.getEntity(id).isRemoved(),"orphan guard");
                leave(lead,ally);h.succeed();
            });
        });
    }
    @GameTest(template="empty",batch="king_absence",timeoutTicks=1400) public static void leaveAndReturn(GameTestHelper h) {
        var w=h.getLevel();var site=h.absolutePos(P);var book=KingTrials.get(w);
        var lead=open(h,"Traveller");
        h.runAfterDelay(65,()->{
            var king=awake(h);var away=site.east(70);var saved=lead.position();
            var f=book.at(site);lead.setNoGravity(true);
            lead.teleportTo(away.getX()+.5,away.getY(),away.getZ()+.5);
            h.runAfterDelay(18,()->{
                h.assertTrue(f.awaySince>=0,"not absent");lead.teleportTo(saved.x,saved.y,saved.z);
            });
            h.runAfterDelay(32,()->{
                h.assertTrue(f.awaySince==-1,"return did not cancel clock");
                lead.teleportTo(away.getX()+.5,away.getY(),away.getZ()+.5);
            });
            h.runAfterDelay(1230,()->h.assertTrue(book.at(site)==f,"cleared before a full minute"));
            h.runAfterDelay(1245,()->{
                h.assertTrue(lead.isAlive() && king.isRemoved() && book.at(site)==null && !book.cleared.containsKey(site),"not reset after a full minute");
                leave(lead);h.succeed();
            });
        });
    }
    // Advance the server clock by playing every tick, including the last tick of the cooldown.
    @GameTest(template="empty",batch="king_cooldown",timeoutTicks=72600) public static void threeDays(GameTestHelper h) {
        var w=h.getLevel();var site=h.absolutePos(P);var book=KingTrials.get(w);
        var p=open(h,"Challenger");
        h.runAfterDelay(65,()->{
            long won=w.getGameTime(), day=w.getDayTime();
            awake(h).hurt(w.damageSources().playerAttack(p),1000);
            h.assertTrue(book.cleared.get(site)==won+72000,"first cooldown");
            p.setInvulnerable(true);
            h.runAfterDelay(100,()->{
                p.getInventory().clearContent();
                for (int i=0;i<5;i++) Trade.give(p,KingRitual.ingredient(i),KingRitual.PRICE[i]);
            });
            for (int elapsed:new int[]{101,24000,48000,71999}) h.runAfterDelay(elapsed,()->{
                w.setDayTime(15*24000L+15000);w.updateSkyBrightness();
                h.useBlock(P,p);
                h.assertTrue(w.isNight() && p.containerMenu instanceof KingRitual && KingRitual.canPay(p)
                        && !p.containerMenu.clickMenuButton(p,0),"early night ritual at "+elapsed);
                p.closeContainer();
            });
            h.runAfterDelay(72000,()->{
                h.useBlock(P,p);
                h.assertTrue(w.getGameTime()==won+72000 && p.containerMenu.clickMenuButton(p,0),"expected an open site");
            });
            h.runAfterDelay(72199,()->h.assertTrue(KingRitual.canPay(p) && book.at(site)==null,"charged early"));
            h.runAfterDelay(72201,()->{
                var k=awake(h);
                h.assertTrue(k.getHealth()==300 && p.getInventory().countItem(Items.GLASS_BOTTLE)==1,"missing return");
                for (int i=0;i<5;i++) h.assertTrue(KingRitual.available(p,i)==0,"wrong amount left for "+i);
                k.hurt(w.damageSources().playerAttack(p),1000);
                h.assertTrue(book.cleared.get(site)==won+72200+72000,"victory restarted repeat cooldown");
                w.setDayTime(day+72201); w.updateSkyBrightness();leave(p);h.succeed();
            });
        });
    }
}
