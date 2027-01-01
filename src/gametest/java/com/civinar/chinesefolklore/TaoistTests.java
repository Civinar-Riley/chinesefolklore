package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class TaoistTests {
    @GameTest(template="empty") public static void templeHasOneElderAndThreeYoung(GameTestHelper h) {
        var template=h.getLevel().getStructureManager().get(id("taoist_temple/courtyard")).orElseThrow();
        var entities=template.save(new CompoundTag()).getList("entities",Tag.TAG_COMPOUND);
        int young=0,elder=0;
        for (var entry:entities) {
            var nbt=((CompoundTag)entry).getCompound("nbt");
            if (nbt.getString("id").equals(id("young_taoist").toString())) young++;
            if (nbt.getString("id").equals(id("elder_taoist").toString())) elder++;
            h.assertTrue(nbt.getBoolean("TempleResident") && nbt.getBoolean("PersistenceRequired"),"nonpersistent resident");
        }
        h.assertTrue(young==3 && elder==1 && entities.size()==4,"temple roster young="+young+" elder="+elder);h.succeed();
    }
    private static void retaliation(GameTestHelper h,EntityType<Taoist> type,boolean projectile) {
        for (int x=1;x<=7;x++)for (int z=1;z<=7;z++)h.setBlock(new BlockPos(x,1,z),Blocks.STONE);
        var npc=h.spawn(type,P);var p=player(h);
        npc.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        p.setPos(h.absolutePos(P.north(2)).getBottomCenter());
        h.assertFalse(npc.canAttack(p),"unprovoked player targeted");
        h.runAfterDelay(5,()->{
            float health=npc.getHealth();
            if (projectile) {
                var arrow=new Arrow(h.getLevel(),p,new ItemStack(Items.ARROW),null);
                npc.hurt(h.getLevel().damageSources().arrow(arrow,p),1);
            } else p.attack(npc);
            h.assertTrue(npc.getHealth()<health && npc.getLastHurtByMob()==p,"player attack not registered");
        });
        h.succeedWhen(()->{
            h.assertTrue(npc.getTarget()==p && p.getHealth()<p.getMaxHealth(),"AI did not retaliate and deal damage");
        });
    }
    @GameTest(template="empty",timeoutTicks=120) public static void youngRetaliatesAgainstMelee(GameTestHelper h) {retaliation(h,Taoist.YOUNG.get(),false);}
    @GameTest(template="empty",timeoutTicks=120) public static void elderRetaliatesAgainstMelee(GameTestHelper h) {retaliation(h,Taoist.ELDER.get(),false);}
    @GameTest(template="empty",timeoutTicks=120) public static void retaliatesAgainstPlayerArrow(GameTestHelper h) {retaliation(h,Taoist.YOUNG.get(),true);}
    @GameTest(template="empty") public static void playerProtectionCoversMeleeProjectilesAndPets(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();var wolf=h.spawn(EntityType.WOLF,P.west());wolf.setOwnerUUID(p.getUUID());wolf.setTame(true,true);
        var arrow=new Arrow(w,p,new ItemStack(Items.ARROW),null);boolean before=TAOIST_PLAYER_ATTACKS.get();
        try {
            TAOIST_PLAYER_ATTACKS.set(false);
            for (var type:java.util.List.of(Taoist.YOUNG.get(),Taoist.ELDER.get())) {
                var npc=h.spawn(type,P);npc.setNoAi(true);float health=npc.getHealth();
                p.attack(npc);
                for (var source:java.util.List.of(w.damageSources().playerAttack(p),w.damageSources().arrow(arrow,p),
                        w.damageSources().indirectMagic(arrow,p),w.damageSources().explosion(arrow,p),w.damageSources().mobAttack(wolf)))
                    h.assertFalse(npc.hurt(source,10),"player damage bypassed protection: "+source);
                h.assertTrue(npc.getHealth()==health && npc.getLastHurtByMob()==null && !npc.canAttack(p),"blocked hit hurt or angered Taoist");
                h.assertTrue(npc.hurt(w.damageSources().generic(),1),"environment damage blocked");npc.discard();
            }
        } finally {TAOIST_PLAYER_ATTACKS.set(before);}
        h.succeed();
    }
    @GameTest(template="empty") public static void protectionReloadClearsExistingAggro(GameTestHelper h) {
        var p=player(h);var npc=h.spawn(Taoist.ELDER.get(),P);boolean before=TAOIST_PLAYER_ATTACKS.get();
        try {
            TAOIST_PLAYER_ATTACKS.set(true);
            h.assertTrue(npc.hurt(h.getLevel().damageSources().playerAttack(p),1),"allowed attack rejected");
            npc.setTarget(p);TAOIST_PLAYER_ATTACKS.set(false);
            h.assertFalse(npc.canAttack(p) || npc.doHurtTarget(p),"old target bypassed reloaded protection");
            npc.customServerAiStep();h.assertTrue(npc.getTarget()==null,"old target retained");
            TAOIST_PLAYER_ATTACKS.set(true);npc.invulnerableTime=0;
            h.assertTrue(npc.hurt(h.getLevel().damageSources().playerAttack(p),1),"re-enabled attack rejected");
        } finally {TAOIST_PLAYER_ATTACKS.set(before);}
        h.succeed();
    }
    @GameTest(template="empty") public static void retaliatesAgainstOtherMobsButProtectsFollowers(GameTestHelper h) {
        var npc=h.spawn(Taoist.YOUNG.get(),P);var skeleton=h.spawn(EntityType.SKELETON,P.east());
        h.assertFalse(npc.canAttack(skeleton),"unprovoked ordinary mob targeted");
        h.assertTrue(npc.hurt(h.getLevel().damageSources().mobAttack(skeleton),1) && npc.canAttack(skeleton),"ordinary attacker ignored");
        var zombie=h.spawn(EntityType.ZOMBIE,P.west());Sealing.bind(zombie);npc.setLastHurtByMob(zombie);npc.setTarget(zombie);
        float health=zombie.getHealth();
        h.assertFalse(npc.canAttack(zombie) || npc.doHurtTarget(zombie) || zombie.getHealth()!=health,"retaliation bypassed follower protection");
        var other=h.spawn(Taoist.ELDER.get(),P.north());npc.setLastHurtByMob(other);npc.setTarget(other);
        h.assertFalse(npc.canAttack(other) || npc.doHurtTarget(other),"friendly Taoists fought each other");h.succeed();
    }
    @GameTest(template="empty") public static void retaliationStaysNearHomeAndPersistsResident(GameTestHelper h) {
        var npc=h.spawn(Taoist.ELDER.get(),P);npc.resident=true;npc.customServerAiStep();
        var p=player(h);npc.hurt(h.getLevel().damageSources().playerAttack(p),1);npc.setTarget(p);
        p.setPos(npc.position().add(12,0,0));npc.customServerAiStep();
        h.assertTrue(npc.getTarget()==null,"chased outside home range");
        var saved=new CompoundTag();npc.saveWithoutId(saved);var copy=Taoist.ELDER.get().create(h.getLevel());copy.load(saved);
        h.assertTrue(copy.atTemple() && copy.isPersistenceRequired() && copy.getRestrictCenter().equals(npc.getRestrictCenter()),"resident or home lost after save/load");h.succeed();
    }
    private static int drops(GameTestHelper h,Taoist npc,Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,npc.getBoundingBox().inflate(1)).stream()
                .filter(e->e.getItem().is(item)).mapToInt(e->e.getItem().getCount()).sum();
    }
    @GameTest(template="empty") public static void youngAndElderDropGoodsOnce(GameTestHelper h) {
        for (var type:java.util.List.of(Taoist.YOUNG.get(),Taoist.ELDER.get())) {
            var npc=h.spawn(type,type==Taoist.YOUNG.get()?P.west(2):P.east(2));
            h.assertTrue(npc.hurt(h.getLevel().damageSources().genericKill(),Float.MAX_VALUE),"death damage rejected");
            int coins=drops(h,npc,COIN.get()),paper=drops(h,npc,PAPER.get()),mineral=drops(h,npc,CINNABAR.get());
            h.assertTrue(npc.elder()?coins>=3 && coins<=6 && paper>=2 && paper<=4 && mineral>=1 && mineral<=2
                    :coins>=1 && coins<=3 && paper>=1 && paper<=2 && mineral==0,"missing or invalid loot");
            npc.hurt(h.getLevel().damageSources().genericKill(),Float.MAX_VALUE);
            h.assertTrue(drops(h,npc,COIN.get())==coins && drops(h,npc,PAPER.get())==paper,"death loot duplicated");
        }h.succeed();
    }
    @GameTest(template="empty") public static void dropsRespectMobLootRule(GameTestHelper h) {
        var rule=h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBLOOT);boolean before=rule.get();
        try {
            rule.set(false,h.getLevel().getServer());
            var npc=h.spawn(Taoist.ELDER.get(),P);npc.hurt(h.getLevel().damageSources().genericKill(),Float.MAX_VALUE);
            h.assertTrue(drops(h,npc,COIN.get())+drops(h,npc,PAPER.get())+drops(h,npc,CINNABAR.get())==0,"mob loot rule ignored");
        } finally {rule.set(before,h.getLevel().getServer());}h.succeed();
    }
    @GameTest(template="empty") public static void firstPurchaseAdvancementUsesSuccessfulYoungShopTrade(GameTestHelper h) {
        var p=KingPartyTests.connect(h,new GameProfile(UUID.randomUUID(),"TempleVisitor"),0);
        try {
            var advancement=p.getServer().getAdvancements().get(id("taoist_friend"));h.assertTrue(advancement!=null,"missing advancement");
            var progress=p.getAdvancements().getOrStartProgress(advancement);
            var npc=h.spawn(Taoist.YOUNG.get(),P);p.setPos(npc.position());var menu=new TaoistMenu(1,p.getInventory(),npc);
            h.assertFalse(progress.isDone() || menu.clickMenuButton(p,TempleTests.order(1,1)) || progress.isDone(),"opening shop or failed purchase unlocked advancement");
            p.getInventory().setItem(0,new ItemStack(Items.EMERALD));
            h.assertTrue(menu.clickMenuButton(p,TempleTests.order(0,1)) && !progress.isDone(),"exchange counted as purchase");
            p.getInventory().setItem(1,new ItemStack(COIN.get(),64));
            var elder=h.spawn(Taoist.ELDER.get(),P.east());var elderMenu=new TaoistMenu(2,p.getInventory(),elder);
            h.assertTrue(elderMenu.clickMenuButton(p,TempleTests.order(Trade.SWIFT.ordinal(),1)) && !progress.isDone(),"elder scroll counted as young trade");
            h.assertTrue(menu.clickMenuButton(p,TempleTests.order(1,1)) && progress.isDone(),"successful purchase did not unlock advancement");
            h.assertTrue(menu.clickMenuButton(p,TempleTests.order(1,1)) && progress.isDone(),"repeat purchase broke advancement");
        } finally {KingPartyTests.leave(p);}h.succeed();
    }
}
