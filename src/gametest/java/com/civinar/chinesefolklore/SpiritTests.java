package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static net.minecraft.world.InteractionHand.MAIN_HAND;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class SpiritTests {
    private static final BlockPos DISH=P.east(2), LIGHT=P.west(2);
    private static ItemStack rice() { return new ItemStack(Economy.RICE_BOWL.get()); }
    private static OfferingPlate.Contents plate(GameTestHelper h) {
        h.setBlock(DISH.below(),Blocks.STONE);
        h.setBlock(DISH,OfferingPlate.PLATE.get());
        return (OfferingPlate.Contents)h.getLevel().getBlockEntity(h.absolutePos(DISH));
    }
    private static WanderingGhost ghost(GameTestHelper h) { return h.spawn(WanderingGhost.TYPE.get(),P.south(2)); }
    private static void candles(GameTestHelper h,boolean lit) {
        h.setBlock(LIGHT.below(),Blocks.STONE);
        h.setBlock(LIGHT,Rites.CANDLE.get().defaultBlockState().setValue(CandleBlock.LIT,lit).setValue(CandleBlock.CANDLES,2));
    }
    private static Offerings papers(GameTestHelper h,BlockPos at) {
        var tray=(Offerings)h.getLevel().getBlockEntity(h.absolutePos(at));
        for (int i=0;i<3;i++) tray.items.set(i,new ItemStack(Gravestone.MONEY.get()));
        return tray;
    }
    private static IncenseEntity altar(GameTestHelper h) {
        var ding=setup(h);
        papers(h,P); candles(h,true); plate(h).add(rice());
        return ding;
    }
    private static RitualMenu menu(GameTestHelper h,Player p,BlockPos at) {
        var m=new RitualMenu(1,p.getInventory(),h.absolutePos(at));
        h.assertTrue(m.clickMenuButton(p,7) && m.rite()==RitualMenu.Rite.REPOSE,"repose");
        return m;
    }
    private static void unchanged(GameTestHelper h,IncenseEntity ding,Player p) {
        h.assertTrue(ding.available(h.getLevel())==4 && ding.ashes()==1 && p.totalExperience==0
                && p.getInventory().countItem(Items.BOWL)==0 && tray(h).items.stream().allMatch(s->s.is(Gravestone.MONEY.get())),"partial settlement");
    }
    @GameTest(template="empty") public static void plateRecipes(GameTestHelper h) {
        GraveTests.craft(h,3,OfferingPlate.PLATE.get().asItem(),2,Items.OAK_PLANKS,Items.BOWL,PLANKS.get().asItem());
        GraveTests.craft(h,3,Economy.RICE_BOWL.get(),1,RICE.get(),RICE.get(),Items.BOWL);
        h.succeed();
    }
    @GameTest(template="empty") public static void plateStorage(GameTestHelper h) {
        var plate=plate(h); var serving=rice(); var w=h.getLevel();
        serving.set(DataComponents.CUSTOM_NAME,Component.literal("Autumn"));
        h.assertFalse(plate.add(new ItemStack(Items.STONE)),"not food");
        h.assertTrue(plate.add(serving) && !plate.add(rice()) && !plate.add(new ItemStack(Items.APPLE)),"mixed offerings");
        for (int i=1;i<16;i++) h.assertTrue(plate.add(serving),"portion "+i);
        h.assertFalse(plate.add(serving),"17th portion");
        var copy=new OfferingPlate.Contents(plate.getBlockPos(),plate.getBlockState());
        copy.loadWithComponents(plate.saveWithFullMetadata(w.registryAccess()),w.registryAccess());
        h.assertTrue(copy.portions()==16,"save");
        for (int i=0;i<16;i++) h.assertTrue(ItemStack.matches(copy.take(),serving),"lost name / count");
        h.assertTrue(copy.take().isEmpty() && copy.add(new ItemStack(Items.APPLE)),"empty plate");
        h.succeed();
    }
    @GameTest(template="empty") public static void plateInteraction(GameTestHelper h) {
        var dish=plate(h); var p=player(h); var pos=dish.getBlockPos(); var w=h.getLevel();
        var hit=new BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
        var block=OfferingPlate.PLATE.get(); var state=dish.getBlockState();
        var food=new ItemStack(Items.APPLE,3);
        block.useItemOn(food,state,w,pos,p,MAIN_HAND,hit);
        block.useItemOn(food,state,w,pos,p,MAIN_HAND,hit);
        h.assertTrue(food.getCount()==1 && dish.portions()==2,"one per click");
        block.useItemOn(ItemStack.EMPTY,state,w,pos,p,MAIN_HAND,hit);
        h.assertTrue(dish.portions()==1 && p.getInventory().countItem(Items.APPLE)==1,"take");
        h.setBlock(DISH.below(),Blocks.AIR);
        var dropped=w.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(1));
        h.assertTrue(w.isEmptyBlock(pos) && dropped.stream().filter(e->e.getItem().is(Items.APPLE)).mapToInt(e->e.getItem().getCount()).sum()==1
                && dropped.stream().filter(e->e.getItem().is(block.asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"support loss");
        h.succeed();
    }
    @GameTest(template="empty") public static void ghostIdentity(GameTestHelper h) {
        var g=ghost(h);
        h.assertTrue(g.getMaxHealth()==20 && g.getArmorValue()==0 && g.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)==4,"attributes");
        h.assertTrue(g.getType().is(Prayer.SPIRITS) && g.getType().is(Revelation.SPIRITS) && Charm.damage(g)==20
                && !Sealing.zombie(g) && !Sealing.bind(g) && !WanderingGhost.nearHaunt(h.getLevel(),g.blockPosition()),"tags and habitat");
        h.succeed();
    }
    @GameTest(template="empty") public static void hiddenGhost(GameTestHelper h) {
        var g=ghost(h); var p=player(h); long now=p.level().getGameTime();
        g.updateAppearance(now+239); h.assertFalse(g.isInvisible(),"vanished early");
        g.updateAppearance(now+240); h.assertTrue(g.isInvisible() && g.isPickable(),"not hittable");
        g.hurt(g.damageSources().playerAttack(p),8);
        h.assertTrue(g.getHealth()==16,"half physical");
        g.updateAppearance(now+319); h.assertTrue(g.isInvisible(),"hidden interval");
        g.updateAppearance(now+320); h.assertFalse(g.isInvisible(),"hidden too long");
        g.invulnerableTime=0; g.hurt(g.damageSources().magic(),6);
        h.assertTrue(g.getHealth()==10,"magic was reduced");
        h.succeed();
    }
    @GameTest(template="empty") public static void revelationPulse(GameTestHelper h) {
        var g=ghost(h); var outside=ghost(h); var p=player(h); var w=h.getLevel();
        g.setPos(p.position().add(12,0,0)); outside.setPos(p.position().add(12.01,0,0));
        g.updateAppearance(w.getGameTime()+240);
        var charm=Revelation.CHARM.get(); p.setItemInHand(MAIN_HAND,new ItemStack(charm,3));
        charm.use(w,p,MAIN_HAND);
        outside.setPos(p.position()); charm.use(w,p,MAIN_HAND);
        h.assertTrue(g.revealed() && !g.isInvisible() && g.isCurrentlyGlowing() && !outside.revealed()
                && p.getMainHandItem().getCount()==2 && p.getCooldowns().isOnCooldown(charm),"pulse or cooldown");
        g.hurt(w.damageSources().playerAttack(p),8);
        h.assertTrue(g.getHealth()==12,"physical resistance while revealed");
        h.succeed();
    }
    @GameTest(template="empty") public static void ghostTimers(GameTestHelper h) {
        var g=ghost(h); long now=g.level().getGameTime();
        g.reveal(300); g.reveal(400); g.reveal(100);
        var tag=new net.minecraft.nbt.CompoundTag(); g.addAdditionalSaveData(tag);
        h.assertTrue(tag.getLong("RevealUntil")==now+400 && tag.getLong("HideAt")==now+640,"overlapping durations");
        var other=ghost(h); other.readAdditionalSaveData(tag);
        h.assertTrue(other.revealed() && !other.isInvisible(),"reload");
        other.updateAppearance(now+639); h.assertFalse(other.isInvisible(),"post-reveal grace");
        other.updateAppearance(now+640); h.assertTrue(other.isInvisible(),"never hid again");
        h.succeed();
    }
@GameTest(template="empty") public static void repose(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var g=ghost(h); var w=h.getLevel();
        var dish=(OfferingPlate.Contents)w.getBlockEntity(h.absolutePos(DISH));
        dish.add(rice());
        var m=menu(h,p,P);
        h.assertFalse(m.clickMenuButton(p,3),"unrevealed");
        g.reveal(400);
        h.assertTrue(m.inspect() && m.clickMenuButton(p,3) && m.holds(g) && g.inRitual() && !g.canAttack(p)
                && Sealing.protectedTarget(g),"reservation");
        m.advance(w.getGameTime()+199); unchanged(h,ding,p);
        m.advance(w.getGameTime()+200); m.advance(w.getGameTime()+240);
        h.assertTrue(!g.isAlive() && p.totalExperience==5 && p.getInventory().countItem(Items.BOWL)==1
                && CoinPouch.balance(p)==0 && dish.portions()==1 && ding.available(w)==2 && ding.ashes()==1
                && tray(h).items.stream().allMatch(ItemStack::isEmpty),"one settlement");
        h.succeed();
    }
    @GameTest(template="empty") public static void missingOfferings(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var g=ghost(h); g.reveal(400);
        var w=h.getLevel(); var m=menu(h,p,P);
        var dish=(OfferingPlate.Contents)w.getBlockEntity(h.absolutePos(DISH));
        ding.spend(w,3); tray(h).items.set(0,ItemStack.EMPTY); dish.take();
        h.assertTrue(!m.inspect() && !m.clickMenuButton(p,3) && m.data.get(1)==1 && m.data.get(3)==2
                && m.data.get(4)==1 && m.data.get(5)==0 && m.data.get(6)==1 && !g.inRitual(),"missing quantities");
        h.succeed();
    }
    @GameTest(template="empty") public static void ritualInterruption(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var g=ghost(h); g.reveal(400);
        var w=h.getLevel(); var m=menu(h,p,P);
        var dish=(OfferingPlate.Contents)w.getBlockEntity(h.absolutePos(DISH));
        h.assertTrue(m.clickMenuButton(p,3) && m.clickMenuButton(p,4) && !g.inRitual(),"cancel");
        h.assertTrue(m.clickMenuButton(p,3),"restart");
        dish.take(); m.advance(w.getGameTime()+200); unchanged(h,ding,p);
        h.assertTrue(g.isAlive() && !g.inRitual() && m.data.get(5)==0,"removed rice");
        dish.add(rice()); h.assertTrue(m.clickMenuButton(p,3),"restock");
        candles(h,false); m.advance(w.getGameTime()+200); unchanged(h,ding,p);
        candles(h,true); h.assertTrue(m.clickMenuButton(p,3),"relight");
        var paper=tray(h).items.set(1,ItemStack.EMPTY);
        m.advance(w.getGameTime()+200);
        h.assertTrue(!g.inRitual() && g.isAlive() && m.data.get(3)==2,"missing paper");
        tray(h).items.set(1,paper); unchanged(h,ding,p);
        h.assertTrue(m.clickMenuButton(p,3),"restored");
        m.removed(p); unchanged(h,ding,p);
        h.assertTrue(!g.inRitual() && dish.portions()==1,"closed");
        h.succeed();
    }
    @GameTest(template="empty") public static void twoAltars(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var q=player(h); var g=ghost(h); g.reveal(400);
        var second=P.north();
        for (int i=0;i<3;i++) h.setBlock(second.east(i-1),Rites.PEACH_ALTAR.get().defaultBlockState().setValue(OfferingTable.PART,i));
        var secondTray=papers(h,second);
        var a=menu(h,p,P); var b=menu(h,q,second);
        h.assertTrue(b.ready() && a.clickMenuButton(p,3) && !b.clickMenuButton(q,3) && a.holds(g),"two claims");
        a.removed(p);
        h.assertTrue(b.inspect() && b.clickMenuButton(q,3),"released");
        b.advance(p.level().getGameTime()+200); a.advance(p.level().getGameTime()+200);
        h.assertTrue(!g.isAlive() && q.totalExperience==5 && p.totalExperience==0 && ding.available(h.getLevel())==2
                && secondTray.items.stream().allMatch(ItemStack::isEmpty) && !tray(h).items.get(0).isEmpty(),"wrong owner");
        h.succeed();
    }
    @GameTest(template="empty") public static void designatedGhost(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var near=ghost(h); var far=ghost(h);
        near.reveal(400); far.reveal(400); var origin=h.absolutePos(P).getCenter();
        far.setPos(origin.add(6,0,0)); var m=menu(h,p,P);
        h.assertTrue(m.data.get(6)==2 && m.data.get(8)==(near.getId()&65535) && m.clickMenuButton(p,5)
                && m.clickMenuButton(p,3) && far.inRitual() && !near.inRitual(),"manual selection at radius");
        far.setPos(origin.add(6.01,0,0)); m.advance(p.level().getGameTime()+200); unchanged(h,ding,p);
        h.assertTrue(far.isAlive() && near.isAlive() && !far.inRitual(),"target changed during countdown");
        h.succeed();
    }
    @GameTest(template="empty") public static void revelationExpired(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var g=ghost(h); g.reveal(2);
        var m=menu(h,p,P);
        h.assertTrue(m.clickMenuButton(p,3),"start");
        h.runAfterDelay(4,()->{
            m.advance(p.level().getGameTime()+200); unchanged(h,ding,p);
            h.assertTrue(g.isAlive() && !g.revealed() && !g.inRitual(),"expired"); h.succeed();
        });
    }
    @GameTest(template="empty") public static void dismantledTable(GameTestHelper h) {
        var ding=altar(h); var p=player(h); var g=ghost(h); g.reveal(400); var m=menu(h,p,P);
        h.assertTrue(m.clickMenuButton(p,3),"start");
        h.setBlock(P.east(),Blocks.AIR); m.advance(p.level().getGameTime()+200);
        h.assertTrue(g.isAlive() && !g.inRitual() && p.totalExperience==0 && ding.available(h.getLevel())==4,"broken altar");
        h.succeed();
    }
    private static void origin(WanderingGhost ghost,MobSpawnType source) {
        var tag=ghost.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putString("neoforge:spawn_type",source.name());
        ghost.load(tag);
    }
    @GameTest(template="empty") public static void ghostCommission(GameTestHelper h) {
        var p=player(h); var q=player(h); var job=Commission.REPOSE;
        var master=h.spawn(Taoist.ELDER.get(),P.north(3));
        var shop=new TaoistMenu(2,p.getInventory(),master);
        h.assertTrue(shop.clickMenuButton(p,TaoistMenu.ACCEPT+2) && shop.clickMenuButton(p,TaoistMenu.PIN_JOB+2)
                && shop.data.get(TaoistMenu.TRACK)==3 && job.accept(q),"accept and pin");
        for (int i=0;i<3;i++) {
            var ding=altar(h); var g=ghost(h); origin(g,MobSpawnType.NATURAL); g.reveal(400);
            var m=menu(h,p,P);
            h.assertTrue(m.clickMenuButton(p,3),"start "+i);
            m.advance(p.level().getGameTime()+200);
            h.assertTrue(!g.isAlive() && job.progress(p)==i+1 && job.progress(q)==0 && ding.available(h.getLevel())==2,"execution "+i);
            if (i<2) h.assertFalse(shop.clickMenuButton(p,TaoistMenu.CLAIM+2),"early payment");
        }
        for (int i=0;i<36;i++) p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        h.assertFalse(shop.clickMenuButton(p,TaoistMenu.CLAIM+2) || job.state(p)==Commission.DONE,"full inventory");
        p.getInventory().setItem(1,ItemStack.EMPTY);
        h.assertTrue(shop.clickMenuButton(p,TaoistMenu.CLAIM+2) && !shop.clickMenuButton(p,TaoistMenu.CLAIM+2)
                && shop.data.get(TaoistMenu.TRACK)==0 && p.getInventory().countItem(Pattern.THUNDER.scroll.get())==1
                && CoinPouch.balance(p)==0 && p.totalExperience==25 && !Pattern.THUNDER.known(p),"commission payout");
        h.succeed();
    }
    @GameTest(template="empty") public static void qualifyingGhosts(GameTestHelper h) {
        var p=player(h); var q=player(h); var job=Commission.REPOSE; var g=ghost(h);
        origin(g,MobSpawnType.NATURAL);
        Commission.laidToRest(p,g);
        job.accept(p); job.accept(q);
        for (var source:new MobSpawnType[]{MobSpawnType.SPAWN_EGG,
                MobSpawnType.SPAWNER,MobSpawnType.COMMAND}) {
            origin(g,source); Commission.laidToRest(p,g);
        }
        h.assertTrue(job.progress(p)==0,"ineligible source");
        origin(g,MobSpawnType.NATURAL);
        Commission.laidToRest(p,g); Commission.laidToRest(p,g); Commission.laidToRest(q,g);
        h.assertTrue(job.progress(p)==1 && job.progress(q)==0,"one credit per ghost");
        var copy=player(h);
        copy.getPersistentData().merge(p.getPersistentData().copy());
        h.assertTrue(job.state(copy)==Commission.ACTIVE && job.progress(copy)==1 && Commission.PROCESSION.progress(copy)==0,"restored job");
        h.succeed();
    }
    @GameTest(template="empty") public static void ghostLoot(GameTestHelper h) {
        var w=h.getLevel(); var g=ghost(h);
        var table=w.getServer().reloadableRegistries().getLootTable(g.getType().getDefaultLootTable());
        var params=new net.minecraft.world.level.storage.loot.LootParams.Builder(w)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY,g)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,g.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE,w.damageSources().generic())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        var counts=new java.util.HashSet<Integer>();
        // Adjacent seeds can have identical initial rolls. Also cover a reproducible spread of seeds.
        var random=new java.util.Random(271230L);
        for (int i=1;i<=256;i++) {
            var drops=table.getRandomItems(params,i<=128 ? i : random.nextLong());
            h.assertTrue(drops.size()==1 && drops.getFirst().is(Fuzhou.COIN.get()),"coin drops");
            counts.add(drops.getFirst().getCount());
            if (i==128) System.out.println("FOLKLORE_GHOST_LOOT consecutive="+counts);
        }
        System.out.println("FOLKLORE_GHOST_LOOT all="+counts);
        h.assertTrue(counts.equals(java.util.Set.of(1,2)),"one or two coins: "+counts);
        h.succeed();
    }
}
