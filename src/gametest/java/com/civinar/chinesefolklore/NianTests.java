package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.SpringFestival.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class NianTests {
    static final BlockPos P=new BlockPos(6,1,6);
    record Fixture(ServerLevel w,BlockPos site,Player player,SpringFestival book) {}
    static void couplet(ServerLevel w,BlockPos pos,SpringCouplet paper) {
        var s=paper.defaultBlockState().setValue(SpringCouplet.FACE,Direction.SOUTH);var mate=pos.relative(SpringCouplet.step(s));
        w.setBlock(pos.north(),Blocks.STONE.defaultBlockState(),3);w.setBlock(mate.north(),Blocks.STONE.defaultBlockState(),3);
        w.setBlock(pos,s,3);paper.setPlacedBy(w,pos,s,null,new ItemStack(paper));
    }
    static void lantern(ServerLevel w,BlockPos pos,Block lamp) {w.setBlock(pos.above(),Blocks.STONE.defaultBlockState(),3);w.setBlock(pos,lamp.defaultBlockState(),3);}
    static Fixture fixture(GameTestHelper h) {return fixture(h,h.makeMockPlayer(GameType.SURVIVAL));}
    static Fixture fixture(GameTestHelper h,Player player) {
        var w=h.getLevel();var p=h.absolutePos(P);w.setDayTime(18000);
        for(int x=0;x<15;x++)for(int z=0;z<15;z++)w.setBlock(h.absolutePos(new BlockPos(x,0,z)),Blocks.STONE.defaultBlockState(),3);
        var table=(OfferingTable)BuiltInRegistries.BLOCK.get(id("peach_altar"));var s=table.defaultBlockState();
        for(int i=0;i<3;i++)w.setBlock(OfferingTable.section(p,s,i),s.setValue(OfferingTable.PART,i),3);
        couplet(w,p.offset(-3,0,-3),SpringCouplet.UPPER.get());couplet(w,p.offset(-1,0,-3),SpringCouplet.LOWER.get());couplet(w,p.offset(1,2,-3),SpringCouplet.HEADER.get());
        for(int x:new int[]{-4,-2,0,2})lantern(w,p.offset(x,3,3),HouseholdLights.RED.get());
        player.setPos(p.getCenter().add(0,0,2));var f=new Fixture(w,p,player,get(w));
        var slots=inspect(w,p,player).slots();for(int i=0;i<4;i++)slots.get(i).tray().items.set(slots.get(i).index(),new ItemStack(Economy.DUMPLING.get()));
        for(int i=4;i<6;i++)slots.get(i).tray().items.set(slots.get(i).index(),new ItemStack(Economy.RICE_BOWL.get()));
        return f;
    }
    static Session begin(Fixture x) {x.book.invitations.put(x.player.getUUID(),new Ticket(x.site,x.w.getGameTime()+1200));if(!x.book.begin(x.w,x.site,x.player))throw new IllegalStateException("begin failed");return x.book.active.get(x.site);}
    static Nian beast(Fixture x) {
        var f=new Session(UUID.randomUUID(),x.site,x.player.getUUID(),1,x.w.getGameTime()+12000);var n=Nian.TYPE.get().create(x.w);n.setPos(x.site.getCenter().add(0,0,1));n.prepare(f.id,x.site,f.healthLimit());
        f.beast=n.getUUID();x.book.active.put(x.site,f);x.w.addFreshEntity(n);return n;
    }
    static int food(Fixture x) {return inspect(x.w,x.site,x.player).slots().stream().mapToInt(s->s.item().getCount()).sum();}
    static List<ItemEntity> drops(Fixture x) {return x.w.getEntitiesOfClass(ItemEntity.class,new AABB(x.site).inflate(3));}
    static int drops(Fixture x,Item item) {return drops(x).stream().filter(e->e.getItem().is(item)).mapToInt(e->e.getItem().getCount()).sum();}
    static void done(GameTestHelper h,Fixture x) {for(var f:List.copyOf(x.book.active.values()))if(f.site.equals(x.site))x.book.finish(x.w,f,"cancelled",false,false);h.succeed();}

    @GameTest(template="empty") public static void completeFirstNightLayout(GameTestHelper h) {
        var x=fixture(h);var l=inspect(x.w,x.site,x.player);h.assertTrue(l.ready() && l.dumplings()==4 && l.dinner()==2 && l.lamps()==4,"first-night requirements");done(h,x);
    }
    @GameTest(template="empty") public static void onlyApprovedDinnerFoods(GameTestHelper h) {
        for(String name:DINNER)h.assertTrue(dinner(new ItemStack(BuiltInRegistries.ITEM.get(id(name)))),"dinner rejected "+name);
        h.assertFalse(dinner(new ItemStack(Economy.DUMPLING.get())) || dinner(new ItemStack(Items.COOKED_BEEF)) || dinner(new ItemStack(Wildlife.SOUP.get())),"wrong dinner");h.succeed();
    }
    @GameTest(template="empty") public static void missingFoodPreventsOpening(GameTestHelper h) {
        var x=fixture(h);inspect(x.w,x.site,x.player).slots().getFirst().take();h.assertFalse(inspect(x.w,x.site,x.player).ready(),"three dumplings accepted");h.assertTrue(food(x)==5,"unexpected consumption");done(h,x);
    }
    @GameTest(template="empty") public static void missingCoupletHalfPreventsOpening(GameTestHelper h) {
        var x=fixture(h);x.w.removeBlock(x.site.offset(-3,0,-3).relative(SpringCouplet.step(SpringCouplet.UPPER.get().defaultBlockState())),false);
        h.assertFalse(inspect(x.w,x.site,x.player).ready(),"half couplet accepted");done(h,x);
    }
    @GameTest(template="empty") public static void lampWeightsAndManualPower(GameTestHelper h) {
        var red=HouseholdLights.RED.get().defaultBlockState();var string=HouseholdLights.STRING.get().defaultBlockState();
        h.assertTrue(lamp(red)==1 && lamp(string)==3 && lamp(red.setValue(PeachLantern.MANUAL,false))==0 && lamp(red.setValue(PeachLantern.MANUAL,false).setValue(PeachLantern.POWERED,true))==1,"lamp weights or redstone");
        h.assertTrue(lamp(Nian.LANTERN.get().defaultBlockState())==0 && lamp(HouseholdLights.WHITE.get().defaultBlockState())==0,"decorative lights counted");h.succeed();
    }
    @GameTest(template="empty") public static void daylightFailsWithoutConsuming(GameTestHelper h) {
        var x=fixture(h);x.w.setDayTime(6000);h.assertFalse(inspect(x.w,x.site,x.player).ready(),"day accepted");h.assertTrue(food(x)==6,"day spent food");x.w.setDayTime(18000);done(h,x);
    }
    @GameTest(template="empty") public static void cannotForgeOpeningOrReuseConfirmation(GameTestHelper h) {
        var x=fixture(h);h.assertFalse(x.book.begin(x.w,x.site,x.player),"unspent string ticket forged");var f=begin(x);
        h.assertFalse(x.book.begin(x.w,x.site,x.player) || x.book.ticket(x.player,x.site,x.w.getGameTime()),"confirmation reused");h.assertTrue(food(x)==6 && f.members.size()==1 && f.due-x.w.getGameTime()==300,"preparation consumed food or wrong timer");done(h,x);
    }
    @GameTest(template="empty") public static void expiredTicketCannotStart(GameTestHelper h) {
        var x=fixture(h);x.book.invitations.put(x.player.getUUID(),new Ticket(x.site,x.w.getGameTime()-1));h.assertFalse(x.book.begin(x.w,x.site,x.player),"expired ticket");done(h,x);
    }
    @GameTest(template="empty") public static void voluntaryJoinBoundariesAndDeadline(GameTestHelper h) {
        var x=fixture(h);var f=begin(x);var other=h.makeMockPlayer(GameType.SURVIVAL);other.setPos(x.site.getCenter().add(32,0,0));
        h.assertTrue(x.book.join(x.w,f,other),"32-block join");h.assertFalse(x.book.join(x.w,f,other),"duplicate join");
        var late=h.makeMockPlayer(GameType.SURVIVAL);late.setPos(x.site.getCenter().add(32.01,0,0));h.assertFalse(x.book.join(x.w,f,late),"distant join");
        late.setPos(x.site.getCenter());f.due=x.w.getGameTime();h.assertFalse(x.book.join(x.w,f,late),"deadline join");done(h,x);
    }
    @GameTest(template="empty") public static void adventureCannotHost(GameTestHelper h) {
        var x=fixture(h,h.makeMockPlayer(GameType.ADVENTURE));x.player.getAbilities().mayBuild=false;h.assertFalse(inspect(x.w,x.site,x.player).ready(),"adventure host");done(h,x);
    }
    @GameTest(template="empty") public static void preparationCancellationKeepsFood(GameTestHelper h) {
        var x=fixture(h);var f=begin(x);x.book.finish(x.w,f,"cancelled",false,false);h.assertTrue(food(x)==6 && x.book.unused(x.site,x.w.getGameTime()) && drops(x,Nian.HORN.get())==0,"cancel consumed or rewarded");done(h,x);
    }
    @GameTest(template="empty") public static void finalRecheckAndAtomicFoodBowls(GameTestHelper h) {
        var x=fixture(h);var p=x.player;var f=begin(x);var slots=inspect(x.w,x.site,p).slots();var saved=slots.get(0).item().copy();slots.get(0).take();
        h.assertFalse(x.book.launch(x.w,f,p),"launched with missing food");h.assertTrue(food(x)==5 && drops(x,Items.BOWL)==0,"partial final payment");slots.get(0).tray().items.set(slots.get(0).index(),saved);
        h.assertTrue(x.book.launch(x.w,f,p),"valid launch");h.assertTrue(food(x)==0 && drops(x,Items.BOWL)==2 && !x.book.launch(x.w,f,p),"food or bowls repeated");
        h.assertFalse(x.book.unused(x.site,x.w.getGameTime()),"daily start not recorded");done(h,x);
    }
    @GameTest(template="empty") public static void fourAndEightPlayerHealthScaling(GameTestHelper h) {
        var f=new Session(UUID.randomUUID(),BlockPos.ZERO,UUID.randomUUID(),2,300);for(int i=0;i<3;i++)f.members.add(UUID.randomUUID());
        h.assertTrue(f.healthLimit()==700 && f.fearLimit()==160,"4p at 2x");for(int i=0;i<4;i++)f.members.add(UUID.randomUUID());h.assertTrue(f.healthLimit()==1100 && f.fearLimit()==240,"8p scaling");h.succeed();
    }
    @GameTest(template="empty") public static void extremeHealthPreservedByEntity(GameTestHelper h) {
        var n=Nian.TYPE.get().create(h.getLevel());n.prepare(UUID.randomUUID(),h.absolutePos(P),5500);h.assertTrue(Math.abs(n.getHealth()*n.healthScale-5500)<.01,"vanilla max-health cap lost health");h.succeed();
    }
    @GameTest(template="empty") public static void bystanderAttacksAndEnvironmentRejected(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var other=h.makeMockPlayer(GameType.SURVIVAL);other.setPos(x.site.getCenter());float health=n.getHealth();
        h.assertFalse(n.hurt(x.w.damageSources().playerAttack(other),100) || n.hurt(x.w.damageSources().inFire(),100),"outside damage accepted");h.assertTrue(n.getHealth()==health && !n.canAttack(other),"bystander targeted");done(h,x);
    }
    @GameTest(template="empty") public static void participantDamageRecordsContribution(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);float health=n.getHealth();h.assertTrue(n.hurt(x.w.damageSources().playerAttack(x.player),10) && n.getHealth()<health && x.book.session(n).contributors.contains(x.player.getUUID()),"real damage not credited");done(h,x);
    }
    @GameTest(template="empty") public static void arenaBoundaryChecksBeforeDamage(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);x.player.setPos(x.site.getCenter().add(48,0,0));h.assertTrue(allowed(n,x.player),"48-block boundary");x.player.setPos(x.site.getCenter().add(48.01,0,0));h.assertFalse(allowed(n,x.player) || n.hurt(x.w.damageSources().playerAttack(x.player),20),"outside arena damage");done(h,x);
    }
    @GameTest(template="empty") public static void equalFirecrackerMaterialsGiveEqualFright(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);var at=n.position().add(0,0,6);
        for(var kind:Firecrackers.Kind.values()) {f.fear=0;for(int i=0;i<(kind==Firecrackers.Kind.SINGLE?64:kind==Firecrackers.Kind.SMALL?8:1)*kind.bursts;i++)Firecrackers.blast(x.w,at,x.player,null,kind,false);h.assertTrue(f.fear==64 && n.getHealth()==n.getMaxHealth(),"material fright or damage radius: "+kind);}
        done(h,x);
    }
    @GameTest(template="empty") public static void openingStringAndOutsiderGiveNoFright(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);var other=h.makeMockPlayer(GameType.SURVIVAL);other.setPos(x.site.getCenter());var at=n.position().add(0,0,6);
        Firecrackers.blast(x.w,at,x.player,null,Firecrackers.Kind.STRING,true);Firecrackers.blast(x.w,at,other,null,Firecrackers.Kind.STRING,false);h.assertTrue(f.fear==0 && f.contributors.isEmpty(),"opening or bystander fright");done(h,x);
    }
    @GameTest(template="empty") public static void firecrackerEightBlockRange(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);scare(x.w,n.position().add(8,0,0),x.player,1);scare(x.w,n.position().add(8.01,0,0),x.player,1);h.assertTrue(f.fear==1,"8-block fright range");done(h,x);
    }
    @GameTest(template="empty") public static void multipleGongsShareOneCooldown(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);gong(x.w,n.blockPosition(),x.player);gong(x.w,n.blockPosition().east(),x.player);
        h.assertTrue(f.fear==8 && f.gongUntil==x.w.getGameTime()+160 && n.action()==6,"shared gong cooldown or flinch");f.gongUntil=x.w.getGameTime();gong(x.w,n.blockPosition().east(),x.player);h.assertTrue(f.fear==16,"gong cooldown did not expire");done(h,x);
    }
    @GameTest(template="empty") public static void decorationCapAndNoNaturalDecay(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);for(int i=0;i<60;i++)f.fear(2,true);h.assertTrue(f.fear==30 && f.decoration==30,"decoration cap");f.fear(8,false);h.assertTrue(f.fear==38 && f.decoration==30,"combat fright incorrectly capped");done(h,x);
    }
    @GameTest(template="empty") public static void supportRequiresTwoAdmittedParticipants(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);var healer=h.makeMockPlayer(GameType.SURVIVAL);healer.setPos(x.site.getCenter());
        support(healer,x.player);h.assertTrue(f.contributors.isEmpty(),"bystander healer credited");f.members.add(healer.getUUID());support(healer,x.player);support(x.player,x.player);
        h.assertTrue(f.contributors.size()==1 && f.contributors.contains(healer.getUUID()),"support or self-heal credit");done(h,x);
    }
    @GameTest(template="empty") public static void simultaneousVictoryPrefersDrivingAndSettlesOnce(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);f.fear=f.fearLimit();f.defeated=true;f.contributors.add(x.player.getUUID());x.book.tick(x.w);
        h.assertTrue(!x.book.active.containsKey(x.site) && drops(x,Nian.HORN.get())==1 && drops(x,Nian.MASK.get().asItem())==1,"simultaneous victory route");int count=drops(x).size();x.book.finish(x.w,f,"defeated",true,false);h.assertTrue(drops(x).size()==count,"double payout");done(h,x);
    }
    @GameTest(template="empty") public static void sharedRewardsAndPacketAmounts(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);x.book.finish(x.w,f,"defeated",true,false);int coins=drops(x,Fuzhou.COIN.get()),gold=drops(x,Items.GOLD_NUGGET),packets=0;
        for(var e:drops(x))if(e.getItem().is(RedPacket.FILLED.get())) {var info=RedPacket.read(e.getItem());h.assertTrue(info!=null && info.nian() && info.amount()>=2 && info.amount()<=8,"reward envelope");packets++;}
        h.assertTrue(coins>=24 && coins<=48 && gold>=4 && gold<=12 && packets>=3 && packets<=6 && drops(x,Nian.HORN.get())==1 && drops(x,Nian.MASK.get().asItem())==0,"shared reward ranges");done(h,x);
    }
    @GameTest(template="empty") public static void onlyContributorsReceiveExperienceOnce(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);var idle=UUID.randomUUID();f.members.add(idle);f.contributors.add(x.player.getUUID());x.book.finish(x.w,f,"driven",true,true);
        h.assertFalse(x.book.pendingExperience.containsKey(idle),"idle XP");int before=x.player.totalExperience;x.book.deliver(x.w,x.player);x.book.pendingExperience.computeIfAbsent(x.player.getUUID(),k->new HashSet<>()).add(f.id);x.book.deliver(x.w,x.player);
        h.assertTrue(x.player.totalExperience==before+60,"XP repeated");done(h,x);
    }
    @GameTest(template="empty") public static void preparationAndBattleSaveRoundTrip(GameTestHelper h) {
        var x=fixture(h);var f=begin(x);var copy=SpringFestival.load(x.book.save(new CompoundTag(),x.w.registryAccess()),x.w.registryAccess());
        h.assertTrue(copy.active.get(x.site).due==f.due && !copy.active.get(x.site).started() && copy.invitations.isEmpty(),"prep recovery");
        var n=beast(x);f=x.book.session(n);f.fear=51;f.decoration=17;f.gongUntil=x.w.getGameTime()+123;f.awaySince=x.w.getGameTime()-400;f.contributors.add(x.player.getUUID());
        copy=SpringFestival.load(x.book.save(new CompoundTag(),x.w.registryAccess()),x.w.registryAccess());var restored=copy.active.get(x.site);
        h.assertTrue(restored.beast.equals(n.getUUID()) && restored.fear==51 && restored.decoration==17 && restored.due==f.due && restored.gongUntil==f.gongUntil && restored.awaySince==f.awaySince && restored.contributors.equals(f.contributors),"combat recovery");done(h,x);
    }
    @GameTest(template="empty") public static void dailyLimitUsesElapsedTime(GameTestHelper h) {
        var x=fixture(h);long now=x.w.getGameTime();x.book.days.put(x.site,now/24000);x.w.setDayTime(18000+24000*100L);h.assertFalse(x.book.unused(x.site,now),"daytime bypassed daily limit");h.assertTrue(x.book.unused(x.site,now+24000),"elapsed next day blocked");x.w.setDayTime(18000);done(h,x);
    }
    @GameTest(template="empty") public static void maskHasNoCombatAttributes(GameTestHelper h) {
        var mask=new ItemStack(Nian.MASK.get());h.assertTrue(Equipable.get(mask)!=null && Equipable.get(mask).getEquipmentSlot()==EquipmentSlot.HEAD && !mask.isDamageableItem() && !mask.isEnchantable(),"mask equipment rules");h.succeed();
    }
    @GameTest(template="empty") public static void entitySavePreservesEncounterAndHealth(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);n.prepare(n.session(),x.site,5500);n.setHealth(n.getMaxHealth()/2);n.flinch(32);
        var tag=n.saveWithoutId(new CompoundTag());var restored=Nian.TYPE.get().create(x.w);restored.load(tag);
        h.assertTrue(restored.session().equals(n.session()) && restored.site().equals(x.site) && restored.action()==6 && Math.abs(restored.getHealth()*restored.healthScale-2750)<.1,"entity encounter state lost");done(h,x);
    }
    @GameTest(template="empty") public static void redLanternCalmsAfterDecorationCap(GameTestHelper h) {
        var x=fixture(h);var n=beast(x);var f=x.book.session(n);f.decoration=30;f.fear=30;var at=n.blockPosition().east(2).above();lantern(x.w,at,HouseholdLights.RED.get());
        decoration(x.w,f,n);h.assertTrue(f.fear==30 && n.calmUntil>x.w.getGameTime(),"cap removed lantern calming");done(h,x);
    }
}
