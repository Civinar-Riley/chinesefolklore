package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.CorpseKing.Move.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class KingTests {
    private static BlockPos place(GameTestHelper h) {
        var w=h.getLevel(); var site=h.absolutePos(P);
        for (int x=-3;x<=3;x++) for (int z=-3;z<=3;z++) h.setBlock(P.offset(x,-1,z),Blocks.STONE);
        var s=ROYAL.get().defaultBlockState().setValue(UP,true).setValue(PAPER,1);
        w.setBlock(site,s,3); w.setBlock(site.above(),s.setValue(HEAD,true),3);
        KingTrials.get(w).removeSite(w,site);
        return site;
    }
    private static CorpseKing fight(GameTestHelper h,Player p) {
        var site=place(h); var w=h.getLevel(); var book=KingTrials.get(w);
        KingRitual.setStep(w,site,4);
        var call=new KingRitual.Call(site,p.getUUID(),w.getGameTime(),false);
        h.assertTrue(call.awaken(w,book,p,w.getGameTime()),"spawn failed");
        return (CorpseKing)w.getEntity(book.at(site).king);
    }
    private static CorpseKing king(GameTestHelper h) { return h.spawn(CorpseKing.TYPE.get(),P); }
    @GameTest(template="empty") public static void statistics(GameTestHelper h) {
        var k=king(h);
        h.assertTrue(k.getMaxHealth()==300 && k.getHealth()==300 && k.getArmorValue()==12 && k.getAttributeValue(Attributes.ARMOR_TOUGHNESS)==4
                && k.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==.8 && k.getAttributeValue(Attributes.FOLLOW_RANGE)==40
                && k.getAttributeValue(Attributes.ATTACK_DAMAGE)==12,"attributes");
        h.assertTrue(k.getType().is(Prayer.SPIRITS) && !Sealing.zombie(k) && Charm.damage(k)==30 && !Sealing.eligible(k)
                && !Escort.valid(k) && !ReturnRite.allowed(k),"spirit vs ordinary corpse");
        h.succeed();
    }
    @GameTest(template="empty") public static void releaseSteps(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var site=place(h);
        var state=w.getBlockState(site);
        h.assertTrue(state.getDestroySpeed(w,site)<0 && state.getBlock().getExplosionResistance()>=3600000 &&
                foot(w.getBlockState(site.above()),site.above()).equals(site)
                && w.getBlockEntity(site) instanceof Coffin coffin && coffin.empty(),"protection and paired animation anchor");
        var iron=new ItemStack(Items.IRON_AXE); p.setItemInHand(MAIN_HAND,iron);
        KingRitual.use(w,site,p,MAIN_HAND);
        var menu=new KingRitual(1,p.getInventory(),site);
        h.assertFalse(menu.clickMenuButton(p,0) || iron.isDamaged(),"skipped three seals");
        p.setItemInHand(MAIN_HAND,ItemStack.EMPTY); KingRitual.use(w,site,p,MAIN_HAND);
        h.assertTrue(KingRitual.step(w.getBlockState(site))==0,"standing removed a seal");
        p.setShiftKeyDown(true);
        for (int i=1;i<=3;i++) {
            KingRitual.use(w,site,p,MAIN_HAND);
            h.assertTrue(KingRitual.step(w.getBlockState(site))==i && KingRitual.step(w.getBlockState(site.above()))==i,"seal count "+i);
            h.assertFalse(menu.clickMenuButton(p,0),"skipped chain");
        }
        p.setShiftKeyDown(false);
        for (var item:List.of(Items.WOODEN_AXE,Items.STONE_AXE,Items.GOLDEN_AXE,Items.IRON_PICKAXE)) {
            p.setItemInHand(MAIN_HAND,new ItemStack(item)); KingRitual.use(w,site,p,MAIN_HAND);
            h.assertFalse(KingRitual.strongAxe(p.getMainHandItem()) || menu.clickMenuButton(p,0),"weak tool "+item);
        }
        p.setItemInHand(MAIN_HAND,iron); KingRitual.use(w,site,p,MAIN_HAND);
        h.assertTrue(iron.getDamageValue()==1 && KingRitual.step(w.getBlockState(site))==4 && KingRitual.strongAxe(new ItemStack(Items.NETHERITE_AXE)),"iron+ axe");
        h.assertTrue(KingTrials.get(w).at(site)==null && menu.clickMenuButton(p,0),"must confirm");
        var other=player(h);
        h.assertFalse(new KingRitual(2,other.getInventory(),site).clickMenuButton(other,0),"concurrent opener");
        h.assertTrue(KingTrials.get(w).calls.remove(site).end()==w.getGameTime()+60,"exact delay");
        h.succeed();
    }
    @GameTest(template="empty") public static void fakeCoffin(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var site=place(h);
        w.removeBlock(site.above(),false);
        h.assertFalse(w.getBlockState(site).is(ROYAL.get()),"orphaned bottom");
        var c=CoffinTests.place(h,WARD.get(),true);
        h.assertFalse(KingRitual.intact(w,c.getBlockPos(),p),"crafted coffin opened boss menu"); h.succeed();
    }
    @GameTest(template="empty") public static void phaseLimits(GameTestHelper h) {
        var k=king(h); double walk=k.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int[] row:new int[][]{{196,1},{195,2},{91,2},{90,3},{5,3},{300,1},{10,3}}) {
            k.setHealth(row[0]); k.updatePhase(); k.updatePhase();
            h.assertTrue(k.phase()==row[1] && Math.abs(k.getAttributeValue(Attributes.MOVEMENT_SPEED)-walk*(row[1]==3?1.25:1))<1e-6,"phase at "+row[0]);
        }
        k.prepare(h.absolutePos(P),.5); h.assertTrue(k.getMaxHealth()==150,"health scale");
        k.setHealth(97.51f); h.assertTrue(k.phase()==1,"no rounding");
        k.setHealth(97.5f); h.assertTrue(k.phase()==2,"65%");
        k.setHealth(45); h.assertTrue(k.phase()==3,"30%");
        k.prepare(h.absolutePos(P),10); h.assertTrue(Math.abs(k.getHealth()*k.healthScale()-3000)<.01,"above vanilla limit");
        k.hurt(k.damageSources().magic(),100);
        h.assertTrue(Math.abs(k.getHealth()*k.healthScale()-2900)<.05,"final scaled damage"); h.succeed();
    }
    @GameTest(template="empty") public static void phasesAndSkills(GameTestHelper h) {
        var k=king(h); long now=h.getLevel().getGameTime();
        h.assertTrue(k.canStart(PUNCH,now) && k.canStart(LEAP,now) && !k.canStart(QUAKE,now) && !k.canStart(BREATH,now)
                && !k.canStart(CALL,now) && !k.canStart(DOUBLE,now),"stage one");
        k.setHealth(195);
        h.assertTrue(k.canStart(QUAKE,now) && k.canStart(BREATH,now) && k.canStart(CALL,now) && !k.canStart(DOUBLE,now),"stage two");
        k.setHealth(90);h.assertTrue(k.canStart(DOUBLE,now),"stage three");
        for (var m:List.of(QUAKE,BREATH,LEAP,DOUBLE,CALL)) h.assertTrue(m.windup>=20,"windup "+m);
        h.assertTrue(PUNCH.cooldown==40 && LEAP.cooldown==160 && QUAKE.cooldown==240 && BREATH.cooldown==360
                && CALL.cooldown==600 && DOUBLE.cooldown==240,"cooldowns");h.succeed();
    }
    @GameTest(template="empty") public static void sealTimers(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var other=player(h);var k=fight(h,p);long now=w.getGameTime();
        h.assertTrue(Sealing.bind(k,other) && k.bound() && !k.hasEffect(Sealing.SEALED),"king seal");
        h.assertFalse(Sealing.bind(k,p) || Escort.get(w.getServer()).add(p,k,now),"stack/escort");
        h.assertTrue(KingTrials.get(w).active.get(k.getUUID()).participants.size()==2,"successful control contributes");
        k.advance(w,now+39);h.assertTrue(k.bound(),"short seal");
        k.advance(w,now+40);h.assertFalse(k.bound() || Sealing.bind(k,p),"immune after 40 ticks");
        var tag=k.saveWithoutId(new CompoundTag());
        h.assertTrue(tag.getLong("Immune")==now+340,"immunity ends 15 s after seal");
        tag.putLong("Bound",now-1);tag.putLong("Immune",now+1);k.load(tag);
        h.assertFalse(Sealing.bind(k,p),"immunity lost on load");
        tag.putLong("Immune",now);k.load(tag); h.assertTrue(Sealing.bind(k,p),"immunity expired");
        h.succeed();
    }
    @GameTest(template="empty") public static void invalidControl(GameTestHelper h) {
        var w=h.getLevel();var p=player(h); var other=player(h); var k=fight(h,p);
        h.assertTrue(k.bind(p) && !k.bind(other) && !k.interrupt(other),"ignored control");
        var book=KingTrials.get(w);var f=book.active.get(k.getUUID());
        h.assertFalse(f.participants.contains(other.getUUID()),"failed control gave credit");
        k.hurt(w.damageSources().playerAttack(other),4);
        h.assertTrue(f.participants.contains(other.getUUID()),"damage credit");
        var healer=player(h);var spectator=player(h);
        KingTrials.support(healer,p);
        h.assertTrue(f.participants.contains(healer.getUUID()) && !f.participants.contains(spectator.getUUID()),"healing vs bystander");h.succeed();
    }
    @GameTest(template="empty") public static void healingCredit(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var a=player(h);var b=player(h);var c=player(h);var k=fight(h,p);
        var book=KingTrials.get(w);var f=book.active.get(k.getUUID());
        var potion=new net.minecraft.world.entity.projectile.ThrownPotion(w,a);
        KingTrials.beforePotion(new net.neoforged.neoforge.event.tick.EntityTickEvent.Pre(potion));
        p.heal(4);h.assertTrue(f.participants.size()==1,"credited at full health");
        p.setHealth(12);MobEffects.HEAL.value().applyInstantenousEffect(potion,a,p,0,1);
        KingTrials.afterPotion(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(potion));
        h.assertTrue(p.getHealth()==16 && f.participants.contains(a.getUUID()),"splash healing");
        var regen=new MobEffectInstance(MobEffects.REGENERATION,100);p.addEffect(regen,b);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,80),c);
        h.assertTrue(f.participants.size()==2,"credited before healing");
        regen.tick(p,()->{});
        h.assertTrue(p.getHealth()==17 && f.participants.contains(b.getUUID()) && !f.participants.contains(c.getUUID()),"regeneration source");
        var cloud=new AreaEffectCloud(w,p.getX(),p.getY(),p.getZ());cloud.setOwner(c);
        KingTrials.beforePotion(new net.neoforged.neoforge.event.tick.EntityTickEvent.Pre(cloud));
        MobEffects.HEAL.value().applyInstantenousEffect(cloud,c,p,0,.5);
        KingTrials.afterPotion(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(cloud));
        h.assertTrue(f.participants.contains(c.getUUID()),"lingering potion");book.fail(w,f);h.succeed();
    }
    @GameTest(template="empty") public static void interrupts(GameTestHelper h) {
        var w=h.getLevel(); long now=w.getGameTime(); var p=player(h);
        for (var move:List.of(QUAKE,CALL,BREATH,PUNCH,LEAP,DOUBLE)) {
            var k=king(h); k.setHealth(80);
            h.assertTrue(k.begin(move,k.position().add(0,0,7),now),"begin "+move);
            if (move.interruptible()) {
                h.assertTrue(k.interrupt(p) && k.restrained() && k.move()==IDLE && k.cooldown(move)==now+move.cooldown,"interrupt "+move);
                h.assertFalse(k.canStart(PUNCH,now+39),"short stun");
                h.assertTrue(k.canStart(PUNCH,now+40) && !k.canStart(move,now+move.cooldown-1) && k.canStart(move,now+move.cooldown),"cooldown");
                h.assertTrue(k.bind(p) && k.bound(),"mirror blocked seal");
            } else h.assertFalse(k.interrupt(p),"illegal interrupt "+move);
            k.discard();
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void telegraphs(GameTestHelper h) {
        var k=king(h); var w=h.getLevel(); long now=w.getGameTime();
        h.assertTrue(CorpseKing.inside(QUAKE,new Vec3(6,0,0),0) && !CorpseKing.inside(QUAKE,new Vec3(6.01,0,0),0),"quake radius");
        h.assertTrue(CorpseKing.inside(BREATH,new Vec3(0,0,8),0) && CorpseKing.inside(BREATH,new Vec3(4,0,4),0)
                && !CorpseKing.inside(BREATH,new Vec3(4.1,0,4),0) && !CorpseKing.inside(BREATH,new Vec3(0,0,8.1),0)
                && !CorpseKing.inside(BREATH,new Vec3(0,0,-1),0) && CorpseKing.inside(BREATH,new Vec3(-7,0,0),90),"cone");
        h.assertTrue(k.begin(LEAP,k.position().add(14,0,0),now) && k.mark().distanceTo(k.position())==10,"mark beyond range");
        k.advance(w,now+LEAP.windup-1); h.assertFalse(k.airborne(),"leapt early");
        k.advance(w,now+LEAP.windup); h.assertTrue(k.airborne() && !k.interrupt(player(h)),"airborne interruption");h.succeed();
    }
    @GameTest(template="empty") public static void safeQuake(GameTestHelper h) {
        var k=king(h);var w=h.getLevel(); k.setHealth(195);long now=w.getGameTime();
        h.setBlock(P.north(),Blocks.GLASS);h.setBlock(P.east(),Blocks.OAK_PLANKS);
        h.assertTrue(k.begin(QUAKE,k.position().add(0,0,3),now),"quake unavailable");
        k.advance(w,now+31); h.assertTrue(k.move()==QUAKE,"early quake");
        k.advance(w,now+32); h.assertTrue(k.move()==IDLE && k.cooldown(QUAKE)==now+272,"release cooldown");
        h.assertBlockPresent(Blocks.GLASS,P.north());h.assertBlockPresent(Blocks.OAK_PLANKS,P.east());
        h.succeed();
    }
    @GameTest(template="empty") public static void poisonCone(GameTestHelper h) {
        var w=h.getLevel();var k=king(h);k.setHealth(150);var p=player(h);var protectedPlayer=player(h);
        p.setPos(k.position().add(0,0,2)); protectedPlayer.setPos(p.position()); Prayer.bless(protectedPlayer);
        h.assertTrue(k.begin(BREATH,p.position(),w.getGameTime()) && k.hit(p,BREATH) && p.hasEffect(CorpsePoison.POISON),"infection");
        p.invulnerableTime=0; k.hit(p,BREATH);
        h.assertTrue(p.getEffect(CorpsePoison.POISON).getAmplifier()==1,"existing poison");
        h.assertTrue(k.hit(protectedPlayer,BREATH) && !protectedPlayer.hasEffect(CorpsePoison.POISON),"blessing");
        p.invulnerableTime=0;p.setPos(k.position().add(0,0,-2));h.assertFalse(k.hit(p,BREATH),"behind");
        h.succeed();
    }
    @GameTest(template="empty") public static void riceAndWard(GameTestHelper h) {
        var p=player(h);var k=king(h);var rice=new ItemStack(RICE.get(),2);
        RICE.get().interactLivingEntity(rice,p,k,MAIN_HAND);
        h.assertTrue(k.getHealth()<300 && rice.getCount()==1 && !k.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"rice should not slow");
        var at=P.west(2);h.setBlock(at.below(),Blocks.STONE);
        h.setBlock(at,HouseWard.POSTED.get().defaultBlockState().setValue(HouseWard.FACE,Direction.UP));
        h.assertTrue(IncenseAura.radius(h.getLevel().getBlockEntity(h.absolutePos(at)),k,0)==0,"repelled by ward");h.succeed();
    }
    @GameTest(template="empty") public static void guardLimits(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var k=fight(h,p); var book=KingTrials.get(w); var f=book.active.get(k.getUUID());
        h.assertTrue(k.summon(w) && f.guards.size()==2 && k.summon(w) && f.guards.size()==4 && !k.summon(w),"two per batch, four live");
        for (int i=0;i<2;i++) {
            for (var id:new ArrayList<>(f.guards).subList(0,2)) {
                var z=(QingZombie)w.getEntity(id);
                h.assertTrue(book.validGuard(z) && Sealing.bind(z) && !Escort.valid(z) && !Escort.eligible(z) && !ReturnRite.allowed(z),"guard protections");
                z.hurt(w.damageSources().playerAttack(p),500);
            }
            h.assertTrue(f.guards.size()==2 && k.summon(w),"replacement pair");
        }
        var guards=Set.copyOf(f.guards);
        for (UUID id:guards) ((QingZombie)w.getEntity(id)).hurt(w.damageSources().playerAttack(p),500);
        h.assertTrue(f.summoned==8 && f.guards.isEmpty() && !k.summon(w),"eight total");
        h.assertTrue(w.getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(P)).inflate(4)).isEmpty(),"summoned loot");
        book.fail(w,f); h.succeed();
    }
    @GameTest(template="empty") public static void resetAndReload(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var k=fight(h,p);var book=KingTrials.get(w);var f=book.active.get(k.getUUID());
        h.assertTrue(k.summon(w),"first batch"); var ids=Set.copyOf(f.guards);
        var old=(QingZombie)w.getEntity(ids.iterator().next());var tag=old.saveWithoutId(new CompoundTag());
        var clone=KingTrials.load(book.save(new CompoundTag(),w.registryAccess()),w.registryAccess());
        var saved=clone.active.get(k.getUUID());
        h.assertTrue(saved.site.equals(f.site) && saved.guards.equals(ids) && saved.summoned==2 && saved.participants.contains(p.getUUID()),"reloaded fight");
        h.assertFalse(f.absent(10,false) || f.absent(1209,false) || f.absent(1210,true) || f.absent(1220,false) || f.absent(2419,false),"premature reset");
        h.assertTrue(f.absent(2420,false),"minute away");
        book.fail(w,f); h.assertTrue(!book.cleared.containsKey(f.site) && k.isRemoved() && book.at(f.site)==null,"free retry");
        for (var id:ids) h.assertTrue(w.getEntity(id)==null || w.getEntity(id).isRemoved(),"leftover guard");
        var late=Fuzhou.QING.get().create(w);late.load(tag);late.tick();h.assertTrue(late.isRemoved(),"returned after chunk load");h.succeed();
    }
    @GameTest(template="empty") public static void winAndLoot(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var k=fight(h,p);var book=KingTrials.get(w);var f=book.active.get(k.getUUID());
        h.assertTrue(k.summon(w),"guards"); long now=w.getGameTime();
        k.hurt(w.damageSources().playerAttack(p),1000);
        book.victory(w,k,now+200);
        h.assertTrue(book.at(f.site)==null && book.cleared.get(f.site)==now+72000,"wrong first win clock");
        for (UUID id:f.guards) h.assertTrue(w.getEntity(id)==null || w.getEntity(id).isRemoved(),"win left guard");
        var box=new AABB(f.site).inflate(4);
        var loot=w.getEntitiesOfClass(ItemEntity.class,box);
        int coins=0,plates=0;
        for (var e:loot) {
            if (e.getItem().is(Fuzhou.COIN.get())) coins+=e.getItem().getCount();
            if (e.getItem().is(CorpseKing.PLATE.get())) plates+=e.getItem().getCount();
        }
        int xp=w.getEntitiesOfClass(ExperienceOrb.class,box).stream().mapToInt(o->o.getValue()*o.saveWithoutId(new CompoundTag()).getInt("Count")).sum();
        h.assertTrue(coins>=32 && coins<=64 && plates>=2 && plates<=4 && xp==100,"single payout coins="+coins+" plates="+plates+" xp="+xp);
        var fresh=new KingTrials(); h.assertTrue(fresh.firstKill() && !fresh.firstKill(),"one world first");
        h.assertFalse(KingTrials.load(fresh.save(new CompoundTag(),w.registryAccess()),w.registryAccess()).firstKill(),"first kill repeated");
        h.succeed();
    }
    @GameTest(template="empty") public static void mixedSupplies(GameTestHelper h) {
        var p=player(h);var inv=p.getInventory();
        for (int i:new int[]{0,1,3,4}) {
            int n=KingRitual.PRICE[i]; inv.setItem(2*i,new ItemStack(KingRitual.ingredient(i),1));
            inv.setItem(2*i+1,new ItemStack(KingRitual.ingredient(i),n-1));
        }
        var partial=new ItemStack(Fuzhou.DOG_BLOOD.get());partial.set(Fuzhou.PORTIONS.get(),3);inv.setItem(4,partial);
        h.assertFalse(KingRitual.pay(p),"partial blood");
        h.assertTrue(CoinPouch.balance(p)==32 && inv.countItem(Rites.RESIDUE.get())==8,"charged on failure");
        inv.setItem(14,new ItemStack(Fuzhou.DOG_BLOOD.get()));
        h.assertTrue(KingRitual.pay(p) && !KingRitual.pay(p),"pay once");
        h.assertTrue(CoinPouch.balance(p)==0 && inv.countItem(Items.GLASS_BOTTLE)==1 && inv.countItem(Rites.RESIDUE.get())==0
                && inv.countItem(Fuzhou.SEAL.get())==0 && inv.countItem(CINNABAR.get())==0 && inv.getItem(4)==partial,"wrong amounts");
        h.succeed();
    }
    @GameTest(template="empty") public static void packedInventory(GameTestHelper h) {
        var p=player(h);var inv=p.getInventory();
        for (int i=0;i<inv.items.size();i++) inv.setItem(i,new ItemStack(Items.STONE,64));
        for (int i:new int[]{0,1,3,4}) inv.setItem(i,new ItemStack(KingRitual.ingredient(i),KingRitual.PRICE[i]+1));
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(Fuzhou.DOG_BLOOD.get()));
        h.assertTrue(KingRitual.pay(p) && p.getOffhandItem().is(Items.GLASS_BOTTLE) && inv.countItem(Items.GLASS_BOTTLE)==1,"lost offhand bottle");
        h.assertTrue(Trade.freeSlots(p)==0 && CoinPouch.balance(p)==1,"overcharged");
        for (int i:new int[]{0,1,3,4}) inv.setItem(i,new ItemStack(KingRitual.ingredient(i),KingRitual.PRICE[i]));
        inv.setItem(2,new ItemStack(Fuzhou.DOG_BLOOD.get(),2));
        h.assertTrue(KingRitual.pay(p) && inv.countItem(Items.GLASS_BOTTLE)==2 && inv.getItem(2).is(Fuzhou.DOG_BLOOD.get())
                && inv.getItem(2).getCount()==1,"overwrote second bottle"); h.succeed();
    }
    @GameTest(template="empty") public static void paidRetry(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var site=place(h);var book=KingTrials.get(w);
        long now=w.getGameTime(), day=w.getDayTime();
        try {
            w.setDayTime(16000);w.updateSkyBrightness();
            book.cleared.put(site,now+1);
            for (int i=0;i<5;i++) Trade.give(p,KingRitual.ingredient(i),KingRitual.PRICE[i]);
            var call=new KingRitual.Call(site,p.getUUID(),now,true);
            h.assertFalse(call.awaken(w,book,p,now),"cooldown bypass");
            w.setDayTime(6000);w.updateSkyBrightness();
            h.assertFalse(call.awaken(w,book,p,now+1),"daytime");
            w.setDayTime(15000);w.updateSkyBrightness();
            h.assertTrue(call.awaken(w,book,p,now+1) && book.cleared.get(site)==now+72001,"repeat clock");
            var f=book.at(site); book.fail(w,f);
            h.assertFalse(new KingRitual.Call(site,p.getUUID(),now,false).awaken(w,book,p,now),"free path after paid loss");
            h.assertTrue(book.cleared.get(site)==now+72001 && !KingRitual.canPay(p),"refund or lost cooldown");
            for (int i=0;i<5;i++) Trade.give(p,KingRitual.ingredient(i),KingRitual.PRICE[i]);
            h.assertTrue(call.awaken(w,book,p,now+72001),"paid retry");
            var king=(CorpseKing)w.getEntity(book.at(site).king);
            book.victory(w,king,now+72501);king.discard();
            h.assertTrue(book.cleared.get(site)==now+144001,"paid victory restarted timer");
        } finally { w.setDayTime(day);w.updateSkyBrightness(); }
        h.succeed();
    }
    @GameTest(template="empty") public static void accidentalRemoval(GameTestHelper h) {
        var w=h.getLevel();var p=player(h);var k=fight(h,p);var book=KingTrials.get(w);var f=book.active.get(k.getUUID());
        h.assertTrue(k.summon(w),"batch");var ids=new ArrayList<>(f.guards);
        w.getEntity(ids.getFirst()).discard();h.assertTrue(f.guards.size()==1,"discarded guard consumed a slot");
        k.discard();h.assertTrue(book.at(f.site)==null && !book.cleared.containsKey(f.site) && KingRitual.step(w.getBlockState(f.site))==0
                && (w.getEntity(ids.getLast())==null || w.getEntity(ids.getLast()).isRemoved()),"occupied after disappearance");h.succeed();
    }
    private static void leapTrial(GameTestHelper h,boolean wall,boolean ice) {
        for (int z=-1;z<=15;z++) for (int x=-2;x<=2;x++) h.setBlock(P.offset(x,-1,z),ice?Blocks.BLUE_ICE:Blocks.STONE);
        if (wall) for (int i=0;i<5;i++) h.setBlock(P.south(5).above(i),Blocks.STONE);
        var k=king(h);var w=h.getLevel();
        h.runAfterDelay(4,()->{
            var start=k.position(); var target=start.add(0,0,10);
            h.assertTrue(k.onGround() && k.begin(LEAP,target,w.getGameTime()),"start grounded leap");
            h.runAfterDelay(28,()->h.assertTrue(k.airborne() && k.getY()>start.y,"not airborne"));
            h.runAfterDelay(52,()->{
                var distance=k.position().subtract(start).horizontalDistance();
                System.out.println("FOLKLORE_KING_LEAP ice="+ice+" wall="+wall+" distance="+distance+" height="+(k.getY()-start.y));
                h.assertTrue(k.move()==IDLE && k.onGround() && !k.airborne(),"never landed");
                if (wall) {
                    h.assertTrue(distance<=4.1 && distance>2,"crossed wall");h.assertBlockPresent(Blocks.STONE,P.south(5));
                } else h.assertTrue(k.position().distanceTo(target)<.35,"missed the warning by "+k.position().distanceTo(target));
                h.succeed();
            });
        });
    }
    @GameTest(template="sightline") public static void leapLanding(GameTestHelper h) { leapTrial(h,false,false); }
    @GameTest(template="sightline") public static void leapIce(GameTestHelper h) { leapTrial(h,false,true); }
    @GameTest(template="sightline") public static void leapWall(GameTestHelper h) { leapTrial(h,true,false); }
    @GameTest(template="empty") public static void commission(GameTestHelper h) {
        var p=player(h);var other=player(h);var quest=Commission.KING;
        h.assertTrue(quest.accept(p) && quest.accept(other) && quest.track(p) && !quest.claim(p),"accept and track");
        KingTrials.credit(p); KingTrials.credit(p);
        h.assertTrue(quest.progress(p)==1 && quest.progress(other)==0 && quest.claim(p) && !quest.claim(p),"individual claim");
        h.assertTrue(p.getInventory().countItem(CorpseKing.SHARD.get())==1 && p.totalExperience==10,"commission payout");h.succeed();
    }
    @GameTest(template="empty") public static void trophyPlacement(GameTestHelper h) {
        var head=CorpseKing.HEAD.get().defaultBlockState().setValue(KingHead.FACE,Direction.SOUTH);
        h.setBlock(P.below(),Blocks.STONE);h.setBlock(P.north(),Blocks.STONE);
        for (boolean wall:new boolean[]{true,false}) {
            var s=head.setValue(KingHead.WALL,wall);
            h.assertTrue(s.canSurvive(h.getLevel(),h.absolutePos(P)),"support "+wall);
            h.setBlock(P,s);h.setBlock(wall?P.north():P.below(),Blocks.AIR);
            h.assertBlockNotPresent(CorpseKing.HEAD.get(),P);
        }
        h.succeed();
    }
}
