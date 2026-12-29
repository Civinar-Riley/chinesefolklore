package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Commission.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.Fuzhou.*;
import static com.civinar.chinesefolklore.TaoistMenu.*;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class TempleTests {
    static int order(int row,int count) {
        return TaoistMenu.order(row,count,Trade.ALL[row].price()*count);
    }
    private static Taoist elder(GameTestHelper h) {
        var npc=h.spawn(Taoist.ELDER.get(),P.east());
        npc.resident=true;
        return npc;
    }
    private static TaoistMenu shop(GameTestHelper h,Player p) {
        return new TaoistMenu(1,p.getInventory(),h.spawn(Taoist.YOUNG.get(),P.north()));
    }
    @GameTest(template="empty") public static void personalExchange(GameTestHelper h) {
        var p=player(h); var q=player(h);
        p.getInventory().setItem(0,new ItemStack(Items.EMERALD,5));
        q.getInventory().setItem(0,new ItemStack(Items.EMERALD));
        var shop=shop(h,p);
        h.assertFalse(shop.clickMenuButton(q,order(0,1)) || shop.clickMenuButton(p,order(0,5)),"wrong customer or over limit");
        h.assertTrue(shop.clickMenuButton(p,order(0,4)) && !shop(h,p).clickMenuButton(p,order(0,1)),"shared quota");
        h.assertTrue(shop(h,q).clickMenuButton(q,order(0,1)) && CoinPouch.balance(q)==4 && CoinPouch.balance(p)==16
                && p.getInventory().countItem(Items.EMERALD)==1,"cross-player quota or payout");
        var copy=player(h);
        copy.getPersistentData().merge(p.getPersistentData().copy());
        long now=h.getLevel().getGameTime();
        h.assertTrue(Trade.EXCHANGE.remaining(Trade.ledger(copy,now))==0 && Trade.EXCHANGE.remaining(Trade.ledger(copy,now+24000))==4,
                "reloaded stock or refill"); h.succeed();
    }
    @GameTest(template="empty") public static void priceAndBundles(GameTestHelper h) {
        h.assertTrue(Trade.unit(2,1.25)==3 && Trade.unit(2,.1)==1 && Trade.unit(16,10)==160,"unit rounding");
        var p=player(h); var inv=p.getInventory(); var shop=shop(h,p);
        inv.setItem(0,new ItemStack(COIN.get(),64)); inv.setItem(1,new ItemStack(COIN.get(),64));
        h.assertTrue(shop.clickMenuButton(p,order(3,16)) && inv.countItem(RICE.get())==96 && CoinPouch.balance(p)==32
                && shop.data.get(STOCK+3)==0 && shop.data.get(STOCK+2)==16,"split bundle");
        h.assertFalse(shop.clickMenuButton(p,order(3,1)) || Trade.INK.buy(p,2,1) || shop.clickMenuButton(p,ACCEPT)
                || shop.clickMenuButton(p,Integer.MAX_VALUE) || shop.clickMenuButton(p,Integer.MIN_VALUE),"invalid order");
        h.assertTrue(CoinPouch.balance(p)==32 && inv.countItem(Items.EMERALD)==0,"no reverse exchange"); h.succeed();
    }
    @GameTest(template="empty") public static void pouchAndCash(GameTestHelper h) {
        var p=player(h); var pouch=EconomyTests.wear(h,p);
        CoinPouch.read(p,pouch).setItem(0,new ItemStack(COIN.get(),7));
        p.getInventory().setItem(0,new ItemStack(COIN.get(),4));
        var menu=shop(h,p);
        h.assertFalse(menu.clickMenuButton(p,order(5,2)),"overdraft");
        h.assertTrue(menu.clickMenuButton(p,order(5,1)) && CoinPouch.read(p,pouch).isEmpty() && CoinPouch.balance(p)==1
                && p.getInventory().countItem(INK.get())==2 && menu.data.get(STOCK+5)==11,"mixed payment"); h.succeed();
    }
    @GameTest(template="empty") public static void noRoomOrOutOfRange(GameTestHelper h) {
        var p=player(h); var menu=shop(h,p);
        for (int i=0; i<36; i++) p.getInventory().setItem(i,new ItemStack(COIN.get(),64));
        h.assertFalse(menu.clickMenuButton(p,order(2,1)),"full pack");
        p.getInventory().setItem(1,ItemStack.EMPTY);
        p.setPos(p.position().add(7,0,0));
        h.assertFalse(menu.clickMenuButton(p,order(2,1)),"too far");
        h.assertTrue(CoinPouch.balance(p)==35*64 && menu.data.get(STOCK+2)==16,"charged for failure"); h.succeed();
    }
    @GameTest(template="empty") public static void questTracking(GameTestHelper h) {
        var p=player(h); var menu=new TaoistMenu(1,p.getInventory(),elder(h));
        h.assertFalse(menu.clickMenuButton(p,CLAIM) || menu.clickMenuButton(p,LEARN) || menu.clickMenuButton(p,order(0,1)),"elder gate");
        h.assertTrue(menu.clickMenuButton(p,ACCEPT) && menu.clickMenuButton(p,ACCEPT+1) && menu.clickMenuButton(p,PIN_JOB)
                && menu.data.get(TRACK)==1 && menu.clickMenuButton(p,PIN_JOB+1) && menu.data.get(TRACK)==2,"pin one");
        h.assertTrue(menu.clickMenuButton(p,PIN_JOB+1) && menu.data.get(TRACK)==0 && PROCESSION.state(p)==ACTIVE,"unpin");
        p.getInventory().setItem(0,new ItemStack(CINNABAR.get(),15));
        h.assertFalse(menu.clickMenuButton(p,CLAIM),"short on ore");
        p.getInventory().setItem(1,new ItemStack(CINNABAR.get(),2));
        h.assertTrue(menu.clickMenuButton(p,CLAIM) && !menu.clickMenuButton(p,CLAIM) && !menu.clickMenuButton(p,ACCEPT)
                && p.getInventory().countItem(CINNABAR.get())==1 && CoinPouch.balance(p)==20 && p.totalExperience==10,"ore hand-in");
        h.assertTrue(menu.clickMenuButton(p,LEARN) && !menu.clickMenuButton(p,LEARN) && Swiftness.known(p)
                && !Swiftness.known(player(h)) && !new FuzhouMenu(3,p.getInventory()).mastered(4),"study vs mastery"); h.succeed();
    }
    private static Mob recruit(GameTestHelper h,Player p,boolean mortuary) {
        var z=h.spawn(EntityType.HUSK,P);
        if (mortuary) z.getPersistentData().putString(ID+".origin","mortuary");
        Sealing.bind(z);
        h.assertTrue(Escort.get(h.getLevel().getServer()).add(p,z,h.getLevel().getGameTime()),"recruit");
        return z;
    }
    @GameTest(template="empty") public static void returnInTwoBatches(GameTestHelper h) {
        var p=player(h); var priest=elder(h);
        var ledger=Escort.get(h.getLevel().getServer());
        var one=recruit(h,p,true);
        var menu=new TaoistMenu(1,p.getInventory(),priest);
        h.assertTrue(menu.clickMenuButton(p,ACCEPT+1) && menu.clickMenuButton(p,PIN_JOB+1),"start escort job");
        int key=DELIVER+menu.data.get(QUOTE), reward=menu.data.get(PAY);
        h.assertTrue(reward>=6 && reward<=10 && menu.clickMenuButton(p,key) && !menu.clickMenuButton(p,key),"first batch");
        h.assertTrue(one.isRemoved() && PROCESSION.progress(p)==1 && CoinPouch.balance(p)==reward
                && !menu.clickMenuButton(p,CLAIM+1),"no premature claim");
        recruit(h,p,true); recruit(h,p,true);
        var next=new TaoistMenu(2,p.getInventory(),priest);
        int pay=next.data.get(PAY);
        h.assertTrue(next.data.get(COUNT)==2 && pay>=12 && pay<=20 && next.clickMenuButton(p,DELIVER+next.data.get(QUOTE)),"second batch");
        h.assertTrue(next.clickMenuButton(p,CLAIM+1) && !next.clickMenuButton(p,CLAIM+1) && next.clickMenuButton(p,LEARN+1)
                && Revelation.known(p) && CoinPouch.balance(p)==reward+pay+24 && p.totalExperience==25
                && next.data.get(TRACK)==0 && !ledger.parties.containsKey(p.getUUID()),"stacked rewards");
        var r=h.getLevel().registryAccess();
        h.assertTrue(Escort.load(ledger.save(new CompoundTag(),r),r).delivered.contains(one.getUUID()),"lost delivery history"); h.succeed();
    }
    @GameTest(template="empty") public static void ownerAndHistory(GameTestHelper h) {
        var p=player(h); var q=player(h); var priest=elder(h);
        var ledger=Escort.get(h.getLevel().getServer());
        var z=recruit(h,p,true);
        var stale=ReturnRite.inspect(p,priest);
        h.assertFalse(stale.complete(q,priest),"stolen delivery");
        ledger.remove(p,z,true);
        h.assertTrue(ledger.add(q,z,h.getLevel().getGameTime()) && ReturnRite.inspect(q,priest).members().isEmpty(),"changed first owner");
        ledger.remove(q,z,true); ledger.add(p,z,h.getLevel().getGameTime());
        ledger.delivered.add(z.getUUID());
        h.assertFalse(stale.complete(p,priest) || !z.isAlive() || CoinPouch.balance(p)!=0,"replay");
        ledger.remove(p,z,false); h.succeed();
    }
    @GameTest(template="empty") public static void changedParty(GameTestHelper h) {
        var p=player(h); var priest=elder(h);
        var z=recruit(h,p,true); var old=ReturnRite.inspect(p,priest);
        z.setPos(priest.position().add(8.01,0,0));
        h.assertFalse(old.complete(p,priest),"too far");
        z.setPos(priest.position().add(8,0,0));
        h.assertTrue(old.equals(ReturnRite.inspect(p,priest)),"eight-block boundary");
        var b=recruit(h,p,true);
        h.assertFalse(old.complete(p,priest),"changed roster");
        b.getPersistentData().putBoolean(Escort.SUMMON,true);
        h.assertTrue(old.complete(p,priest) && b.isAlive() && PROCESSION.progress(p)==0,"summoned or unaccepted job counted");
        Escort.get(h.getLevel().getServer()).remove(p,b,false); h.succeed();
    }
    @GameTest(template="empty") public static void invalidSources(GameTestHelper h) {
        var p=player(h); var priest=elder(h);
        var z=recruit(h,p,false);
        var w=h.getLevel();
        h.assertTrue(ReturnRite.inspect(p,priest).members().isEmpty(),"unmarked");
        for (var type:new MobSpawnType[]{MobSpawnType.SPAWNER,MobSpawnType.SPAWN_EGG,MobSpawnType.COMMAND,MobSpawnType.NATURAL}) {
            var tag=new CompoundTag(); z.saveWithoutId(tag);
            tag.putString("neoforge:spawn_type",type.name()); z.load(tag);
            z.getPersistentData().putString(ID+".origin","mortuary");
            h.assertTrue(ReturnRite.allowed(z)==(type==MobSpawnType.NATURAL),"source "+type);
            z.getPersistentData().remove(ID+".origin");
        }
        var offer=ReturnRite.inspect(p,priest);
        h.assertTrue(offer.members().size()==1,"natural rejected");
        priest.resident=false;
        h.assertFalse(offer.complete(p,priest),"non-resident");
        priest.resident=true;
        for (int i=0; i<36; i++) p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        h.assertFalse(offer.complete(p,priest) || z.isRemoved() || !Escort.controlled(z),"lost member when full");
        Escort.get(w.getServer()).remove(p,z,false); h.succeed();
    }
    @GameTest(template="empty") public static void coffinToTemple(GameTestHelper h) {
        var w=h.getLevel(); var p=player(h); var priest=elder(h);
        var c=CoffinTests.place(h,CoffinBlock.BLACK.get(),false);
        CoffinTests.nativeBody(w,c.getBlockPos(),6000);
        p.setShiftKeyDown(true);
        var bell=new ItemStack(Rites.BELL.get()); bell.set(Rites.BLESSED.get(),true);
        p.setItemInHand(InteractionHand.MAIN_HAND,bell);
        c.interact(w,p,InteractionHand.MAIN_HAND);
        var offer=ReturnRite.inspect(p,priest);
        h.assertTrue(offer.members().size()==1 && c.empty(),"mortuary arrival");
        h.assertTrue(c.store(w,p) && c.seal(w.getGameTime()) && !offer.complete(p,priest),"sealed occupant paid");
        var saved=c.saveWithoutMetadata(w.registryAccess());
        c.loadWithComponents(saved,w.registryAccess());
        c.interact(w,p,InteractionHand.MAIN_HAND);
        var person=(Mob)w.getEntity(offer.members().getFirst());
        h.assertTrue(person!=null && person.getPersistentData().getUUID(ReturnRite.FIRST).equals(p.getUUID())
                && offer.equals(ReturnRite.inspect(p,priest)) && offer.complete(p,priest) && !offer.complete(p,priest)
                && CoinPouch.balance(p)==offer.coins(),"identity or payout after reburial"); h.succeed();
    }
    @GameTest(template="empty") public static void protectedFollowers(GameTestHelper h) {
        var npc=elder(h); var z=h.spawn(EntityType.ZOMBIE,P);
        h.assertTrue(npc.canAttack(z),"hostile ignored");
        Sealing.bind(z);
        h.assertFalse(npc.canAttack(z),"sealed target");
        var p=player(h); var ledger=Escort.get(h.getLevel().getServer());
        ledger.add(p,z,h.getLevel().getGameTime());
        float health=z.getHealth();
        npc.doHurtTarget(z);
        h.assertFalse(npc.canAttack(z) || z.getHealth()!=health,"escort protection");
        ledger.remove(p,z,false);
        h.assertTrue(npc.canAttack(z),"released zombie"); h.succeed();
    }
    @GameTest(template="empty") public static void swiftStudy(GameTestHelper h) {
        var p=player(h); var menu=new FuzhouMenu(1,p.getInventory());
        menu.inputs.setItem(0,new ItemStack(PAPER.get(),4)); menu.inputs.setItem(1,new ItemStack(INK.get(),4));
        menu.inputs.setItem(2,new ItemStack(Items.FEATHER,4)); menu.inputs.setItem(3,new ItemStack(BRUSH.get()));
        menu.submit(Trace.SWIFT);
        h.assertTrue(menu.locked() && menu.pattern()==4 && !menu.mastered(4),"unread tome");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Swiftness.TOME.get()));
        Swiftness.TOME.get().use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(Swiftness.known(p) && p.getMainHandItem().isEmpty() && !menu.mastered(4),"tome settlement");
        menu.submit(Trace.SWIFT);
        h.assertTrue(menu.mastered(4) && menu.clickMenuButton(p,4),"tracing");
        menu.clicked(4,0,ClickType.PICKUP,p);
        h.assertTrue(menu.getCarried().is(Swiftness.CHARM.get()) && menu.getCarried().getCount()==4
                && menu.inputs.getItem(2).isEmpty() && menu.inputs.getItem(3).getDamageValue()==4,"swift batch"); h.succeed();
    }
    @GameTest(template="empty") public static void swiftCast(GameTestHelper h) {
        var caster=player(h); var friend=player(h); var charm=Swiftness.CHARM.get();
        var stack=new ItemStack(charm,4); caster.setItemInHand(InteractionHand.MAIN_HAND,stack);
        double before=friend.getAttributeValue(Attributes.MOVEMENT_SPEED);
        charm.interactLivingEntity(stack,caster,friend,InteractionHand.MAIN_HAND);
        charm.use(h.getLevel(),caster,InteractionHand.MAIN_HAND);
        h.assertTrue(stack.getCount()==3 && !caster.hasEffect(Swiftness.WIND) && caster.getCooldowns().isOnCooldown(charm)
                && friend.getEffect(Swiftness.WIND).getDuration()==1200,"cooldown or duration");
        friend.getEffect(Swiftness.WIND).tick(friend,() -> {});
        caster.getCooldowns().removeCooldown(charm);
        charm.interactLivingEntity(stack,caster,friend,InteractionHand.MAIN_HAND);
        h.assertTrue(Math.abs(friend.getAttributeValue(Attributes.MOVEMENT_SPEED)-before*1.3)<.00001 && stack.getCount()==2
                && friend.getEffect(Swiftness.WIND).getDuration()==1200,"speed refresh");
        caster.getCooldowns().removeCooldown(charm);
        charm.use(h.getLevel(),caster,InteractionHand.MAIN_HAND);
        h.assertTrue(caster.hasEffect(Swiftness.WIND) && stack.getCount()==1,"self cast"); h.succeed();
    }
    @GameTest(template="empty") public static void cushionSeat(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var pos=h.absolutePos(P);
        h.setBlock(P,Cushion.MAT.get());
        var hit=new BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
        w.getBlockState(pos).useWithoutItem(w,p,hit);
        var seat=p.getVehicle();
        h.assertTrue(seat instanceof Cushion.Seat && !w.getBlockState(pos).useWithoutItem(w,player(h),hit).consumesAction(),"shared seat");
        h.destroyBlock(P); seat.tick();
        h.assertTrue(!p.isPassenger() && seat.isRemoved(),"seat left behind"); h.succeed();
    }
}
