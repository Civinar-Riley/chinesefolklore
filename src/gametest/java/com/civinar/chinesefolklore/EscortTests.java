package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import static com.civinar.chinesefolklore.Rites.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class EscortTests {
    static final BlockPos P=new BlockPos(4,2,4);
    static Player player(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        p.setPos(h.absolutePos(P).getCenter());
        return p;
    }
    @GameTest(template="empty") public static void owners(GameTestHelper h) {
        var ledger=new Escort(); var p=player(h); var other=player(h);
        var z=h.spawn(EntityType.HUSK,P);
        h.assertFalse(ledger.add(p,z,0),"unsealed");
        Sealing.bind(z);
        h.assertTrue(ledger.add(p,z,0) && Escort.controlled(z) && !z.hasEffect(Sealing.SEALED),"independent control");
        h.assertFalse(ledger.add(other,z,0) || ledger.remove(other,z,true) || Sealing.bind(z),"taken over");
        var party=ledger.parties.get(p.getUUID());
        h.assertTrue(ledger.command(p,Escort.Order.TOGGLE,20) && party.following && party.end==1200,"tap");
        h.assertTrue(ledger.command(p,Escort.Order.RENEW,80) && party.following && party.end==1280,"renew");
        h.assertTrue(ledger.command(p,Escort.Order.DISMISS,90) && ledger.parties.isEmpty() && !Escort.controlled(z),"dismiss");
        h.assertTrue(z.getEffect(Sealing.SEALED).getDuration()==200,"grace period");
        h.succeed();
    }
    @GameTest(template="empty") public static void distanceAndRecovery(GameTestHelper h) {
        var ledger=new Escort(); var p=player(h); var z=h.spawn(QING.get(),P);
        Sealing.bind(z); ledger.add(p,z,0); var party=ledger.parties.get(p.getUUID());
        p.setPos(z.position().add(24,0,0)); ledger.update(party,p,h.getLevel(),10);
        h.assertTrue(party.members.get(z.getUUID())==0,"24 block boundary");
        p.setPos(z.position().add(24.01,0,0)); ledger.update(party,p,h.getLevel(),20);
        h.assertTrue(party.expiry(z.getUUID())==320 && !ledger.command(p,Escort.Order.RENEW,30),"lost in range");
        p.setPos(z.position()); ledger.update(party,p,h.getLevel(),310);
        h.assertTrue(party.expiry(z.getUUID())==320 && ledger.command(p,Escort.Order.RENEW,319),"ring required");
        h.assertTrue(party.expiry(z.getUUID())==1519,"recovered");
        h.succeed();
    }
    @GameTest(template="empty") public static void offlineAndSave(GameTestHelper h) {
        var ledger=new Escort(); var p=player(h); var a=h.spawn(EntityType.HUSK,P); var b=h.spawn(QING.get(),P.east());
        Sealing.bind(a); Sealing.bind(b); ledger.add(p,a,10); ledger.add(p,b,20);
        var party=ledger.parties.get(p.getUUID()); party.following=true;
        ledger.away(party,1150); ledger.away(party,1400);
        var r=h.getLevel().registryAccess(); var copy=Escort.load(ledger.save(new CompoundTag(),r),r);
        var q=copy.parties.get(p.getUUID());
        h.assertTrue(q.away==2350 && q.members.firstEntry().getKey().equals(a.getUUID()) && q.members.size()==2,"round trip");
        h.assertTrue(copy.command(p,Escort.Order.TOGGLE,2349) && q.away==0 && q.following,"return with bell");
        h.succeed();
    }
    @GameTest(template="empty") public static void expiryOnce(GameTestHelper h) {
        var ledger=new Escort(); var p=player(h); var a=h.spawn(EntityType.HUSK,P);
        Sealing.bind(a);ledger.add(p,a,0);var party=ledger.parties.get(p.getUUID());
        party.members.put(a.getUUID(),1200L);
        ledger.update(party,p,h.getLevel(),1250);
        ledger.update(party,p,h.getLevel(),1260);
        h.assertTrue(party.members.isEmpty() && a.getEffect(Sealing.SEALED).getDuration()==150,"overlapping timers");
        var b=h.spawn(EntityType.HUSK,P.east()); Sealing.bind(b); ledger.add(p,b,1000);
        party.members.put(b.getUUID(),1300L); ledger.update(party,p,h.getLevel(),1600);
        h.assertFalse(Escort.controlled(b) || b.hasEffect(Sealing.SEALED),"late reload extended grace");
        h.succeed();
    }
    @GameTest(template="empty") public static void poisonAndRice(GameTestHelper h) {
        var p=player(h); long now=p.level().getGameTime();
        CorpsePoison.infect(p); CorpsePoison.infect(p);
        h.assertTrue(p.getEffect(CorpsePoison.POISON).getAmplifier()==1 && p.getAttributeValue(Attributes.MOVEMENT_SPEED)<.095,"stage 2");
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,600));
        var rice=new ItemStack(RICE.get(),3); p.setItemInHand(InteractionHand.MAIN_HAND,rice);
        RICE.get().use(p.level(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem(),"rice at full hunger");p.stopUsingItem();
        RICE.get().finishUsingItem(rice,p.level(),p);
        long until=p.getPersistentData().getLong(ID+".riceUntil");
        CorpsePoison.relieve(p);
        h.assertTrue(until==now+300 && p.getAttributeValue(Attributes.MOVEMENT_SPEED)>.095,"rice relief");
        CorpsePoison.update(p,now+300);
        h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED)<.095,"symptoms did not return");
        CorpsePoison.infect(p); p.setHealth(1); CorpsePoison.update(p,now+99);
        h.assertTrue(p.getHealth()==1 && CorpsePoison.cure(p) && p.hasEffect(MobEffects.WEAKNESS),"cure modified unrelated effect");
        h.succeed();
    }
    static IncenseEntity setup(GameTestHelper h) {
        for (int i=0;i<3;i++) h.setBlock(P.east(i-1), PEACH_ALTAR.get().defaultBlockState().setValue(OfferingTable.PART,i));
        h.setBlock(P.north(2),SQUARE.get());
        var burner=(IncenseEntity)h.getLevel().getBlockEntity(h.absolutePos(P.north(2)));
        burner.addAsh(); for (int j=0;j<4;j++) burner.insert(); burner.ignite(h.getLevel());
        var tray=tray(h);tray.items.set(0,new ItemStack(CINNABAR.get()));tray.items.set(1,new ItemStack(CINNABAR.get()));
        tray.items.set(2,new ItemStack(SEAL.get()));
        return burner;
    }
    static Offerings tray(GameTestHelper h) { return (Offerings)h.getLevel().getBlockEntity(h.absolutePos(P)); }
    @GameTest(template="empty") public static void blessing(GameTestHelper h) {
        var p=player(h); var burner=setup(h); long now=p.level().getGameTime();
        var bell=new ItemStack(BELL.get()); bell.setDamageValue(81);
        ((Offerings)h.getLevel().getBlockEntity(h.absolutePos(P.east()))).items.set(1,bell);
        var m=new RitualMenu(1,p.getInventory(),h.absolutePos(P)); var second=new RitualMenu(2,p.getInventory(),h.absolutePos(P));
        h.assertTrue(m.clickMenuButton(p,3) && !second.clickMenuButton(p,3),"exclusive table");
        m.advance(now+99);h.assertTrue(burner.available(h.getLevel())==4 && !EscortBell.blessed(bell),"premature");
        m.advance(now+100);m.advance(now+105);
        h.assertTrue(EscortBell.blessed(bell) && bell.getDamageValue()==81 && tray(h).items.stream().allMatch(ItemStack::isEmpty),"consecration");
        h.assertTrue(burner.available(h.getLevel())==1 && burner.ashes()==1 && !burner.spend(h.getLevel(),3),"incense double spend");
        h.assertTrue(BELL.get().isValidRepairItem(bell,new ItemStack(Items.COPPER_INGOT)),"repair");
        h.succeed();
    }
    @GameTest(template="empty") public static void banish(GameTestHelper h) {
        var p=player(h); var burner=setup(h); var z=h.spawn(EntityType.HUSK,P.south(2)); Sealing.bind(z);
        var candle=CANDLE.get().defaultBlockState().setValue(CandleBlock.LIT,true).setValue(CandleBlock.CANDLES,2);
        h.setBlock(P.west(2).below(),Blocks.STONE);h.setBlock(P.west(2),candle);
        var m=new RitualMenu(1,p.getInventory(),h.absolutePos(P));m.clickMenuButton(p,2);
        h.assertTrue(m.clickMenuButton(p,3),"start");
        h.setBlock(P.west(2),candle.setValue(CandleBlock.LIT,false));m.advance(p.level().getGameTime()+200);
        h.assertTrue(z.isAlive() && burner.available(h.getLevel())==4 && !tray(h).items.get(2).isEmpty(),"cancel charged");
        h.setBlock(P.west(2),candle);m.clickMenuButton(p,3);m.advance(p.level().getGameTime()+200);
        h.assertTrue(!z.isAlive() && burner.available(h.getLevel())==1 && p.getInventory().countItem(RESIDUE.get())==1,"residue");
        h.succeed();
    }
}
