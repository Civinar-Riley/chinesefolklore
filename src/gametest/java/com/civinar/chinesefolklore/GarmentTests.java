package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.Garments.*;
import static com.civinar.chinesefolklore.WildlifeTests.item;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.gametest.*;
import top.theillusivec4.curios.api.CuriosApi;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class GarmentTests {
    static void wear(Player player, Garments suit, int n) {
        for (var type : PARTS) player.setItemSlot(type.getSlot(), n-- > 0 ? new ItemStack(suit.pieces.get(type).get()) : ItemStack.EMPTY);
    }
    @GameTest(template="empty") public static void sewing(GameTestHelper h) {
        String[] wool={"blue","yellow","black","red"}, cloth={"indigo","yellow","black","scarlet"};
        String thread="minecraft:string",gold="gold_thread";
        for (int i=0;i<4;i++) {
            String w="minecraft:"+wool[i]+"_wool";
            var out=craft(h,3,w,thread,w);
            h.assertTrue(out.is(item(cloth[i]+"_cloth")) && out.getCount()==4,"cloth "+i);
        }
        var panel=craft(h,3,gold,thread,"minecraft:paper",thread,gold,"");
        h.assertTrue(panel.is(item("embroidery")) && panel.getCount()==2,"embroidery");
        h.succeed();
    }
    @GameTest(template="empty") public static void allTwentyPatterns(GameTestHelper h) {
        int hides=0;
        for(var suit:values()) {
            String c=switch(suit) {
                case INDIGO -> "indigo_cloth"; case YELLOW -> "yellow_cloth"; case OFFICIAL -> "scarlet_cloth";
                case GUARD -> "black_cloth"; case CROCODILE -> "crocodile_hide";
            };
            String cap=suit==OFFICIAL?"black_cloth":c;
            String top=suit==GUARD?"minecraft:gold_nugget":suit==CROCODILE?c:"gold_thread";
            String e=suit==CROCODILE?c:"embroidery",lower=suit==GUARD?e:suit==YELLOW?"cinnabar":c;
            String x=suit==YELLOW?"cinnabar":c,sole=suit==CROCODILE?c:"minecraft:leather";
            String[][] shapes={{cap,top,cap,cap,"",cap},{c,"",c,c,e,c,c,lower,c},{c,x,c,c,"",c,c,"",c},{c,"",c,sole,"",sole}};
            for (int i=0;i<4;i++) {
                var out=craft(h,3,shapes[i]);
                h.assertTrue(out.is(suit.pieces.get(PARTS.get(i)).get()) && out.getCount()==1,"wrong garment "+out);
                hides+=Arrays.stream(shapes[i]).filter("crocodile_hide"::equals).count();
            }
        }
        h.assertTrue(hides==24,"crocodile cost");h.succeed();
    }
    @GameTest(template="empty") public static void materialsAndRepair(GameTestHelper h) {
        int[][] armor={{2,5,4,2},{3,7,5,3},{2,7,5,2},{2,6,5,2},{2,5,4,2}};
        int[][] max={{176,256,240,208},{242,352,330,286},{275,400,375,325},{242,352,330,286},{220,320,300,260}};
        Item[] repair={INDIGO_CLOTH.get(),YELLOW_CLOTH.get(),Items.BLACK_WOOL,Items.RED_WOOL,Wildlife.HIDE.get()};
        int[] ench={16,18,14,12,12};
        for(var suit:values()) for(int j=0;j<4;j++) {
            int i=suit.ordinal();var part=PARTS.get(j);var piece=suit.pieces.get(part).get();var stack=new ItemStack(piece);
            h.assertTrue(stack.getMaxDamage()==max[i][j] && piece.getDefense()==armor[i][j] && piece.getToughness()==0
                    && piece.getEnchantmentValue()==ench[i] && piece.getEquipmentSlot()==part.getSlot() && stack.isEnchantable(),"stat "+piece);
            for(int k=0;k<5;k++) h.assertTrue(piece.isValidRepairItem(stack,new ItemStack(repair[k]))==(k==i),"repair "+piece+" "+k);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void saber(GameTestHelper h) {
        String iron="minecraft:iron_ingot";
        var stack=craft(h,3,"","",iron,"",iron,iron,"minecraft:stick","minecraft:gold_ingot","minecraft:leather");
        var blade=SABER.get();
        h.assertTrue(stack.is(blade) && stack.is(net.minecraft.tags.ItemTags.SWORDS) && stack.getMaxDamage()==768 && blade.getEnchantmentValue()==18
                && blade.isValidRepairItem(stack,new ItemStack(Items.IRON_INGOT)) && !blade.isValidRepairItem(stack,new ItemStack(Items.GOLD_INGOT)),"saber stats");
        double[] stats={1,4};
        stack.forEachModifier(EquipmentSlot.MAINHAND,(attribute,modifier)->{
            if (attribute.equals(Attributes.ATTACK_DAMAGE)) stats[0]+=modifier.amount();
            if (attribute.equals(Attributes.ATTACK_SPEED)) stats[1]+=modifier.amount();
        });
        h.assertTrue(stats[0]==7 && Math.abs(stats[1]-1.8)<.001,"saber modifiers");
        h.succeed();
    }
    @GameTest(template="empty") public static void seals(GameTestHelper h) {
        var p=player(h); wear(p,YELLOW,4); var w=h.getLevel();
        var z=h.spawn(EntityType.HUSK,P);var q=h.spawn(Fuzhou.QING.get(),P.east());
        h.assertTrue(Sealing.bind(z,p) && z.getEffect(Sealing.SEALED).getDuration()==500,"touch");
        new TalismanFlight(w,p,new ItemStack(Fuzhou.SEAL.get())).resolve(q,q.position());
        h.assertTrue(q.getEffect(Sealing.SEALED).getDuration()==375,"thrown");
        var k=h.spawn(CorpseKing.TYPE.get(),P.west());
        h.assertTrue(Sealing.bind(k,p) && !Sealing.bind(k,p) && !k.hasEffect(Sealing.SEALED),"boss exception");
        wear(p,YELLOW,3);z.removeEffect(Sealing.SEALED);Sealing.bind(z,p);
        h.assertTrue(z.getEffect(Sealing.SEALED).getDuration()==400,"incomplete");h.succeed();
    }
    private static float hit(Player p,LivingEntity mob) {
        p.setHealth(20);p.invulnerableTime=0;p.hurt(p.damageSources().mobAttack(mob),10);return 20-p.getHealth();
    }
    @GameTest(template="empty") public static void stackedProtection(GameTestHelper h) {
        var p=player(h); var z=h.spawn(EntityType.HUSK,P); var cow=h.spawn(EntityType.COW,P.east());
        var slots=CuriosApi.getCuriosInventory(p).orElseThrow();wear(p,YELLOW,4);
        slots.setEquippedCurio(Ornament.SLOT,0,new ItemStack(Ornament.WARD.get()));
        h.assertTrue(hit(p,z)==7.5f && hit(p,cow)==10,"jade and robes");
        slots.setEquippedCurio(Ornament.SLOT,0,new ItemStack(Ornament.MIRROR.get()));
        h.assertTrue(hit(p,z)==7,"mirror and robes");
        Prayer.grant(p);p.addEffect(new MobEffectInstance(Charm.SHELTER,300));
        h.assertTrue(hit(p,z)==6 && hit(p,cow)==8.5f,"40 percent cap");h.succeed();
    }
    @GameTest(template="empty") public static void relicBeforePercentage(GameTestHelper h) {
        var p=player(h);wear(p,YELLOW,4);var w=h.getLevel();var z=h.spawn(EntityType.HUSK,P);
        z.getAttribute(Attributes.ARMOR).setBaseValue(0);
        var stack=new ItemStack(RitualWeapons.PEACH.get());stack.set(Rites.BLESSED.get(),true);p.setItemInHand(MAIN_HAND,stack);
        float before=z.getHealth();var source=w.damageSources().playerAttack(p);
        z.hurt(source,5+stack.getItem().getAttackDamageBonus(z,5,source));
        h.assertTrue(Math.abs(before-z.getHealth()-12.1f)<.001,"(5+6) x 1.10 = "+(before-z.getHealth()));
        var cow=h.spawn(EntityType.COW,P.east());cow.hurt(source,5);h.assertTrue(cow.getHealth()==5,"non-spirit");h.succeed();
    }
    @GameTest(template="empty") public static void guardBonuses(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var mob=h.spawn(EntityType.COW,P);
        double speed=p.getAttributeValue(Attributes.MOVEMENT_SPEED),rate=p.getAttributeValue(Attributes.ATTACK_SPEED);
        wear(p,GUARD,4);refresh(p);refresh(p);p.addEffect(new MobEffectInstance(Swiftness.WIND,30));
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)/speed-1.4)<.001
                && Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED)/rate-1.05)<.001,"movement stack");
        p.hurt(w.damageSources().fall(),10);h.assertTrue(p.getHealth()==12,"fall protection");
        p.setItemInHand(MAIN_HAND,new ItemStack(SABER.get()));mob.hurt(w.damageSources().playerAttack(p),7);
        h.assertTrue(Math.abs(mob.getHealth()-2.65)<.001,"saber synergy");
        p.setItemInHand(MAIN_HAND,new ItemStack(Items.IRON_SWORD));mob.invulnerableTime=0;mob.setHealth(10);mob.hurt(w.damageSources().playerAttack(p),7);
        h.assertTrue(mob.getHealth()==3,"other sword");
        wear(p,GUARD,3);refresh(p);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)/speed-1.3)<.001 && p.getAttributeValue(Attributes.ATTACK_SPEED)==rate,"partial");h.succeed();
    }
    @GameTest(template="empty") public static void crocodileAttributes(GameTestHelper h) {
        var p=player(h);var swim=NeoForgeMod.SWIM_SPEED;double initial=p.getAttributeValue(swim);
        wear(p,CROCODILE,3);refresh(p);
        h.assertTrue(p.getMaxAirSupply()==300 && p.getAttributeValue(swim)==initial,"three pieces");
        wear(p,CROCODILE,4);refresh(p);refresh(p);
        h.assertTrue(p.getMaxAirSupply()==600 && Math.abs(p.getAttributeValue(swim)/initial-1.25)<.0001,"full set");
        p.setAirSupply(555);wear(p,CROCODILE,0);refresh(p);
        h.assertTrue(p.getMaxAirSupply()==300 && p.getAirSupply()==300 && p.getAttributeValue(swim)==initial,"remove");h.succeed();
    }
    @GameTest(template="empty") public static void inkPerSheet(GameTestHelper h) {
        var p=player(h);wear(p,INDIGO,4);
        var table=WorkshopTests.table(p,Fuzhou.DOG_BLOOD.get(),2);table.submit(Trace.SEAL);
        h.assertTrue(table.clickMenuButton(p,8),"batch");
        p.getRandom().setSeed(871);
        int expected=inkCost(p,8);h.assertTrue(expected>0 && expected<8,"mixed sample");
        p.getRandom().setSeed(871);WorkshopTests.take(table,p);
        h.assertTrue(table.inputs.getItem(1).getCount()==20-expected && table.inputs.getItem(0).getCount()==12
                && table.inputs.getItem(2).isEmpty() && table.inputs.getItem(3).getDamageValue()==8
                && p.getInventory().countItem(Items.GLASS_BOTTLE)==2 && p.getInventory().countItem(Fuzhou.SEAL.get())==8,"settlement");
        wear(p,INDIGO,3);h.assertTrue(inkCost(p,64)==64,"partial robes");h.succeed();
    }
    @GameTest(template="empty") public static void toolWear(GameTestHelper h) {
        var p=player(h);wear(p,INDIGO,4);
        for (var tool:List.<Item>of(Rites.BELL.get(),RitualWeapons.PEACH.get(),RitualWeapons.COINS.get(),RitualWeapons.MIRROR.get())) {
            p.getRandom().setSeed(86);var stack=new ItemStack(tool);p.setItemInHand(MAIN_HAND,stack);
            for(int i=0;i<100;i++) EscortBell.spend(p,MAIN_HAND);
            h.assertTrue(stack.getDamageValue()>=64 && stack.getDamageValue()<=94,"wear "+tool+" "+stack.getDamageValue());
            int before=stack.getDamageValue();wear(p,INDIGO,3);
            for(int i=0;i<10;i++) EscortBell.spend(p,MAIN_HAND);
            h.assertTrue(stack.getDamageValue()==before+10,"after removal");wear(p,INDIGO,4);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void templeDiscount(GameTestHelper h) {
        h.assertTrue(Trade.total(Trade.unit(2,1.25),4,true)==11 && Trade.total(32,1,true)==29 && Trade.total(10,1,true)==9,"rounding");
        h.assertTrue(Trade.affordable(3,40,11,true)==4 && Trade.affordable(3,40,10,true)==3 && Trade.affordable(32,1,28,true)==0,"max purchase");
        var p=player(h);wear(p,OFFICIAL,4);var pouch=EconomyTests.wear(h,p);
        CoinPouch.read(p,pouch).setItem(0,new ItemStack(Fuzhou.COIN.get(),20));
        p.getInventory().setItem(0,new ItemStack(Fuzhou.COIN.get(),8));
        var elder=h.spawn(Taoist.ELDER.get(),P.east());var menu=new TaoistMenu(1,p.getInventory(),elder);
        int key=TaoistMenu.order(Trade.REVEAL.ordinal(),1,29);
        h.assertFalse(menu.clickMenuButton(p,key),"one coin short");
        h.assertTrue(CoinPouch.balance(p)==28 && menu.data.get(TaoistMenu.DISCOUNT)==1,"partial charge");
        p.getInventory().getItem(0).grow(2);
        h.assertTrue(menu.clickMenuButton(p,key) && CoinPouch.balance(p)==1 && CoinPouch.read(p,pouch).isEmpty(),"order 32 -> 29");
        h.assertTrue(p.getInventory().countItem(Pattern.REVEAL.scroll.get())==1,"missing scroll");h.succeed();
    }
    @GameTest(template="empty") public static void stalePrice(GameTestHelper h) {
        var p=player(h);wear(p,OFFICIAL,4);p.getInventory().setItem(0,new ItemStack(Fuzhou.COIN.get(),40));
        var menu=new TaoistMenu(1,p.getInventory(),h.spawn(Taoist.YOUNG.get(),P.east()));
        int key=TaoistMenu.order(Trade.INK.ordinal(),1,9);
        wear(p,OFFICIAL,3);
        h.assertTrue(!menu.clickMenuButton(p,key) && CoinPouch.balance(p)==40 && menu.data.get(TaoistMenu.DISCOUNT)==0,"stale quote");
        h.assertFalse(menu.clickMenuButton(p,key),"replaying an old discount after the server refreshed its price");
        h.assertTrue(menu.clickMenuButton(p,TaoistMenu.order(Trade.INK.ordinal(),1,10)) && CoinPouch.balance(p)==30,"normal price");h.succeed();
    }
    @GameTest(template="empty") public static void commissionBonus(GameTestHelper h) {
        var p=player(h);wear(p,OFFICIAL,4);var job=Commission.CINNABAR_RUN;
        p.getInventory().setItem(0,new ItemStack(CINNABAR.get(),16));
        h.assertTrue(job.accept(p) && job.claim(p) && !job.claim(p) && CoinPouch.balance(p)==22 && p.totalExperience==10,"official bonus");
        h.assertTrue(Commission.PROCESSION.reward(true)==26 && Commission.REPOSE.reward(true)==0,"floor, no bonus for rituals");h.succeed();
    }
    @GameTest(template="empty") public static void medicine(GameTestHelper h) {
        var p=player(h);var job=Commission.MEDICINE;var menu=new TaoistMenu(1,p.getInventory(),h.spawn(Taoist.ELDER.get(),P.east()));
        h.assertTrue(menu.clickMenuButton(p,TaoistMenu.ACCEPT+job.ordinal()) && menu.clickMenuButton(p,TaoistMenu.PIN_JOB+job.ordinal()),"new commission");
        var inv=p.getInventory();inv.setItem(0,new ItemStack(RICE.get(),12));
        h.assertTrue(job.progress(p)==4 && !job.claim(p) && inv.countItem(RICE.get())==12,"no velvet");
        inv.setItem(1,new ItemStack(Wildlife.VELVET.get(),2));
        h.assertTrue(menu.clickMenuButton(p,TaoistMenu.CLAIM+job.ordinal()) && !job.claim(p) && inv.countItem(RICE.get())==8
                && inv.countItem(Wildlife.VELVET.get())==1 && inv.countItem(Charm.CLEANSE.get())==2 && p.totalExperience==10,"hand-in");h.succeed();
    }
    @GameTest(template="empty") public static void fullPackMedicine(GameTestHelper h) {
        var p=player(h);var inv=p.getInventory();var job=Commission.MEDICINE;
        for(int i=0;i<36;i++) inv.setItem(i,Items.DIRT.getDefaultInstance());
        inv.setItem(0,new ItemStack(RICE.get(),5));inv.setItem(1,new ItemStack(Wildlife.VELVET.get(),2));
        job.accept(p);
        h.assertTrue(!job.claim(p) && inv.countItem(RICE.get())==5 && inv.countItem(Wildlife.VELVET.get())==2
                && job.state(p)==Commission.ACTIVE,"no slot for the reward");
        inv.getItem(0).shrink(1);
        h.assertTrue(job.claim(p) && inv.countItem(RICE.get())==0 && inv.countItem(Wildlife.VELVET.get())==1
                && inv.countItem(Charm.CLEANSE.get())==2 && !job.claim(p),"use the space freed by hand-in");
        h.succeed();
    }
    @GameTest(template="empty",batch="yellow_infection") public static void yellowInfection(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var qing=h.spawn(Fuzhou.QING.get(),P.east());
        var source=w.damageSources().mobAttack(qing);
        for(int mode=0;mode<3;mode++) {
            int infections=0;p.getRandom().setSeed(2971);
            for(int i=0;i<1024;i++) {
                if ((i&63)==0) wear(p,YELLOW,mode==0?3:4);
                if (mode==2) CorpsePoison.infect(p);
                else {
                    p.setHealth(20);p.invulnerableTime=0;
                    h.assertTrue(p.hurt(source,3),"qing attack");
                }
                if (p.hasEffect(CorpsePoison.POISON)) {
                    infections++;
                    if (mode==2) {
                        CorpsePoison.infect(p);
                        h.assertTrue(p.getEffect(CorpsePoison.POISON).getAmplifier()==1,"existing illness should progress");
                    }
                    CorpsePoison.cure(p);
                }
            }
            h.assertTrue(Math.abs(infections/1024.0-new double[]{.2,.1,.5}[mode])<.04,"infection mode "+mode+" count "+infections);
        }
        Prayer.bless(p);
        for (int i=0;i<32;i++) CorpsePoison.infect(p);
        h.assertFalse(p.hasEffect(CorpsePoison.POISON),"shrine takes priority");h.succeed();
    }
    @GameTest(template="empty",batch="patrol_ledger") public static void patrol(GameTestHelper h) {
        var p=player(h);var job=Commission.PATROL;var w=h.getLevel();long before=w.getDayTime();
        try {
            wear(p,OFFICIAL,4);h.assertTrue(job.accept(p),"accepted");w.setDayTime(6000);w.updateSkyBrightness();
            for (int i=0;i<8;i++) {
                if(i==1) { w.setDayTime(18000);w.updateSkyBrightness(); }
                var mob=h.spawn(EntityType.HUSK,P);
                if (i!=1) mob.getPersistentData().putString(ID+".origin","mortuary");
                if (i==2) mob.getPersistentData().putBoolean(Escort.SUMMON,true);
                mob.hurt(w.damageSources().playerAttack(p),100);
                if(i<3) h.assertTrue(job.progress(p)==0,"day, unverified origin or summon "+i);
            }
            h.assertTrue(job.progress(p)==5 && job.claim(p) && !job.claim(p) && CoinPouch.balance(p)==33
                    && p.getInventory().countItem(Fuzhou.INK.get())==2,"patrol payout "+job.progress(p));
        } finally { w.setDayTime(before);w.updateSkyBrightness(); }
        h.succeed();
    }
    @GameTest(template="empty",batch="official_guest") public static void villagerPrices(GameTestHelper h) {
        var p=WildlifeTests.join(h,"VisitorRed");var q=WildlifeTests.join(h,"NextGuest");
        try {
            var v=h.spawn(EntityType.VILLAGER,P);v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.FARMER));
            var offers=v.getOffers();offers.clear();
            for (int n : new int[]{1,10,20}) offers.add(new MerchantOffer(new ItemCost(Items.EMERALD,n),new ItemStack(Items.BREAD),8,1,.05f));
            offers.add(new MerchantOffer(new ItemCost(Items.WHEAT,20),new ItemStack(Items.EMERALD),8,1,.05f));
            wear(p,OFFICIAL,4);v.mobInteract(p,MAIN_HAND);
            h.assertTrue(offers.get(0).getCostA().getCount()==1 && offers.get(1).getCostA().getCount()==8
                    && offers.get(2).getCostA().getCount()==17 && offers.get(3).getCostA().getCount()==20,"floor / emerald-only");
            p.closeContainer();v.mobInteract(q,MAIN_HAND);
            h.assertTrue(offers.get(1).getCostA().getCount()==10 && offers.get(2).getCostA().getCount()==20,"discount leaked");
            q.closeContainer();
        } finally { KingPartyTests.leave(q,p); }
        h.succeed();
    }
    @GameTest(template="empty",batch="ming_attire") public static void collection(GameTestHelper h) {
        var p=WildlifeTests.join(h,"MingAttire");
        try {
            var adv=p.server.getAdvancements().get(id("ming_attire")); int index=0;
            for(var suit:List.of(GUARD,OFFICIAL)) for(var piece:PARTS) {
                p.getInventory().setItem(index++,new ItemStack(suit.pieces.get(piece).get()));
                p.inventoryMenu.broadcastChanges();
                h.assertTrue(p.getAdvancements().getOrStartProgress(adv).isDone()==(index==8),"progress "+index);
            }
            int xp=p.totalExperience;
            var cap=p.getInventory().removeItem(0,1);p.inventoryMenu.broadcastChanges();p.getInventory().add(cap);p.inventoryMenu.broadcastChanges();
            h.assertTrue(xp==10 && p.totalExperience==xp && p.getInventory().countItem(SABER.get())==0,"XP or saber");
        } finally { KingPartyTests.leave(p); }
        h.succeed();
    }
    @GameTest(template="empty",batch="wardrobe_change") public static void automaticSwap(GameTestHelper h) {
        var p=WildlifeTests.join(h,"ChangingRoom");wear(p,GUARD,4);p.setItemInHand(MAIN_HAND,new ItemStack(SABER.get()));
        // The embedded test connection has no network listener tick. Use the vanilla player tick to apply gear.
        try {
            p.doTick();
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-7)<.001 && Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED)-1.89)<.001
                    && p.getArmorValue()==16,"actual equipment attributes "+p.getAttributeValue(Attributes.ATTACK_SPEED));
            wear(p,CROCODILE,4);
            p.doTick();
            h.assertTrue(p.getMaxAirSupply()==600 && Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED)-1.8)<.001 && p.getArmorValue()==13
                        && p.getAttributeValue(NeoForgeMod.SWIM_SPEED)==1.25,"swap");
        } finally { KingPartyTests.leave(p); }
        h.succeed();
    }
}
