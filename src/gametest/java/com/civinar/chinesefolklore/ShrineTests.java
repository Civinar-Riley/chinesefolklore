package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Economy.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.Fuzhou.*;
import static com.civinar.chinesefolklore.ShrineMenu.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class ShrineTests {
    private static final BlockPos STAND = P.below().south();
    private static IncenseEntity setup(GameTestHelper h) {
        h.setBlock(P, Shrine.TABLET.get().defaultBlockState().setValue(Shrine.FACE, Direction.SOUTH));
        h.setBlock(STAND, ROUND.get());
        var ding = (IncenseEntity)h.getLevel().getBlockEntity(h.absolutePos(STAND));
        ding.addAsh(); ding.insert(); ding.ignite(h.getLevel());
        return ding;
    }
    private static ShrineMenu prepare(GameTestHelper h, Player p, int choice) {
        p.getInventory().setItem(0, new ItemStack(COIN.get(), 6));
        if (choice != 0) p.getInventory().setItem(1, new ItemStack(food(choice), choice == 2 ? 1 : 2));
        var menu = new ShrineMenu(1, p.getInventory(), h.absolutePos(P));
        h.assertTrue(menu.clickMenuButton(p, choice) && menu.clickMenuButton(p, BEGIN), "begin shrine prayer");
        return menu;
    }
    @GameTest(template="empty") public static void shrineFood(GameTestHelper h) {
        var bowl = craft(h, 3, "glutinous_rice", "glutinous_rice", "minecraft:bowl");
        var rice = bowl.get(DataComponents.FOOD);
        h.assertTrue(bowl.is(RICE_BOWL.get()) && rice.nutrition() == 5 && rice.saturation() == 6, "rice bowl");
        h.assertTrue(bowl.finishUsingItem(h.getLevel(), player(h)).is(Items.BOWL), "return empty bowl after eating");
        for (String meat : new String[]{"porkchop", "chicken", "beef"}) {
            var dumplings = craft(h, 2, "minecraft:wheat", "minecraft:"+meat, "minecraft:carrot", "minecraft:wheat");
            var meal = dumplings.get(DataComponents.FOOD);
            h.assertTrue(dumplings.is(DUMPLING.get()) && dumplings.getCount() == 4 && meal.nutrition() == 6
                    && Math.abs(meal.saturation()-7.2) < .001, "dumplings from " + meat);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void noOffering(GameTestHelper h) {
        var ding = setup(h); var p = player(h); var menu = prepare(h,p,0);
        var w = h.getLevel(); long now = w.getGameTime();
        p.getInventory().setItem(1, new ItemStack(MANTOU.get()));
        menu.advance(now+99);
        h.assertTrue(!p.hasEffect(Prayer.SHRINE) && CoinPouch.balance(p) == 6 && ding.available(w) == 1, "settled early");
        menu.advance(now+100); menu.advance(now+200);
        h.assertTrue(p.getEffect(Prayer.SHRINE).getDuration() == 24000 && !p.hasEffect(Prayer.PROTECTION)
                && CoinPouch.balance(p) == 2 && ding.ashes() == 1 && ding.available(w) == 0
                && p.getInventory().countItem(MANTOU.get()) == 1 && menu.data.get(RESULT) == BLESSED, "optional food");
        h.succeed();
    }
    private static void offer(GameTestHelper h, int choice) {
        var ding = setup(h); var p = player(h); var menu = prepare(h,p,choice);
        h.assertFalse(menu.clickMenuButton(p,0) || menu.clickMenuButton(p,BEGIN), "changed a running rite");
        long now = h.getLevel().getGameTime();
        menu.advance(now+100); menu.advance(now+101);
        h.assertTrue(p.hasEffect(Prayer.SHRINE) && CoinPouch.balance(p) == 2 && ding.available(h.getLevel()) == 0
                && p.getInventory().countItem(food(choice)) == (choice == 2 ? 0 : 1)
                && p.getInventory().countItem(Items.BOWL) == (choice == 2 ? 1 : 0) && menu.data.get(RESULT) >= NO_CLUE,
                "one serving, one draw, correct remainder");
        h.succeed();
    }
    @GameTest(template="empty") public static void offerBun(GameTestHelper h) { offer(h,1); }
    @GameTest(template="empty") public static void offerRice(GameTestHelper h) { offer(h,2); }
    @GameTest(template="empty") public static void offerDumpling(GameTestHelper h) { offer(h,3); }
    @GameTest(template="empty") public static void cancelPrayer(GameTestHelper h) {
        var ding = setup(h); var p = player(h); var menu = prepare(h,p,2);
        h.assertTrue(menu.clickMenuButton(p,CANCEL) && menu.clickMenuButton(p,BEGIN), "restart");
        menu.removed(p); menu.advance(h.getLevel().getGameTime()+100);
        h.assertTrue(CoinPouch.balance(p) == 6 && ding.available(h.getLevel()) == 1 && !p.hasEffect(Prayer.SHRINE)
                && p.getInventory().countItem(RICE_BOWL.get()) == 1 && p.getInventory().countItem(Items.BOWL) == 0, "cancelled rice");
        h.succeed();
    }
    @GameTest(template="empty") public static void lateChanges(GameTestHelper h) {
        var ding = setup(h); var p = player(h); long due = h.getLevel().getGameTime()+100;
        var menu = prepare(h,p,2); p.getInventory().removeItem(1,1); menu.advance(due);
        h.assertTrue(CoinPouch.balance(p) == 6 && p.getInventory().countItem(Items.BOWL) == 0, "missing rice");
        menu = prepare(h,p,1); p.getInventory().removeItem(0,3); menu.advance(due);
        h.assertTrue(CoinPouch.balance(p) == 3 && p.getInventory().countItem(MANTOU.get()) == 2, "missing coins");
        menu = prepare(h,p,1); h.setBlock(P,Blocks.AIR); menu.advance(due);
        h.assertTrue(CoinPouch.balance(p) == 6 && ding.available(h.getLevel()) == 1 && !p.hasEffect(Prayer.SHRINE), "missing tablet");
        h.succeed();
    }
    @GameTest(template="empty") public static void twoVisitors(GameTestHelper h) {
        var ding = setup(h); var a = player(h); var b = player(h);
        var first = prepare(h,a,1); var second = prepare(h,b,2);
        long due = h.getLevel().getGameTime()+100;
        first.advance(due); second.advance(due);
        h.assertTrue(a.hasEffect(Prayer.SHRINE) && !b.hasEffect(Prayer.SHRINE) && ding.available(h.getLevel()) == 0
                && CoinPouch.balance(a) == 2 && CoinPouch.balance(b) == 6 && b.getInventory().countItem(RICE_BOWL.get()) == 1,
                "two visitors spent the same stick"); h.succeed();
    }
    @GameTest(template="empty") public static void newInfectionsOnly(GameTestHelper h) {
        var p = player(h); Prayer.grant(p); Prayer.bless(p); Prayer.bless(p); CorpsePoison.infect(p);
        h.assertTrue(!p.hasEffect(CorpsePoison.POISON) && p.hasEffect(Prayer.PROTECTION) && p.getEffect(Prayer.SHRINE).getDuration()==24000, "immunity");
        p.removeEffect(Prayer.SHRINE); CorpsePoison.infect(p); Prayer.bless(p);
        h.assertTrue(p.getEffect(CorpsePoison.POISON).getAmplifier()==0, "existing infection removed");
        CorpsePoison.infect(p);
        h.assertTrue(p.getEffect(CorpsePoison.POISON).getAmplifier()==1, "existing infection stopped progressing");
        h.succeed();
    }
    @GameTest(template="empty") public static void shrineMixedPayment(GameTestHelper h) {
        var ding = setup(h); var p = player(h);
        var pouch = EconomyTests.wear(h,p);
        CoinPouch.read(p,pouch).setItem(0,new ItemStack(COIN.get(),3));
        var menu = new ShrineMenu(1,p.getInventory(),h.absolutePos(P));
        h.assertFalse(menu.clickMenuButton(p,BEGIN), "three coins accepted");
        p.getInventory().setItem(0,new ItemStack(COIN.get(),2));
        h.assertTrue(menu.clickMenuButton(p,BEGIN), "mixed funds refused");
        menu.advance(h.getLevel().getGameTime()+100);
        h.assertTrue(ding.available(h.getLevel())==0 && p.hasEffect(Prayer.SHRINE) && CoinPouch.read(p,pouch).isEmpty()
                && p.getInventory().countItem(COIN.get())==1, "belt first, then inventory"); h.succeed();
    }
    @GameTest(template="empty") public static void replacedBurner(GameTestHelper h) {
        setup(h); var p = player(h); var menu = prepare(h,p,2);
        h.setBlock(STAND,Blocks.AIR); var replacement = setup(h);
        menu.advance(h.getLevel().getGameTime()+100);
        h.assertTrue(!p.hasEffect(Prayer.SHRINE) && replacement.available(h.getLevel())==1 && CoinPouch.balance(p)==6
                && p.getInventory().countItem(RICE_BOWL.get())==1 && menu.data.get(RESULT)==INTERRUPTED,"replacement incense spent");
        h.succeed();
    }
    @GameTest(template="empty") public static void clues(GameTestHelper h) {
        int wins = 0;
        for (int i=0;i<100;i++) if (winsClue(i)) wins++;
        h.assertTrue(wins==30, "draw odds");
        int i = 0;
        for (var pos : new BlockPos[]{P.north(),P.north().east(),P.east(),P.east().south(),P.south(),P.south().west(),P.west(),P.west().north()}) {
            h.assertTrue(Shrine.bearing(P,pos)==i++, "bearing "+pos);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void wardKnowledge(GameTestHelper h) {
        setup(h); var p = player(h);
        var menu = new ShrineMenu(1,p.getInventory(),h.absolutePos(P));
        var table = new FuzhouMenu(2,p.getInventory());
        table.inputs.setItem(0, new ItemStack(Fuzhou.PAPER.get(),4));
        table.inputs.setItem(1, new ItemStack(INK.get(),4));
        table.inputs.setItem(2, new ItemStack(PLANKS.get(),4));
        table.inputs.setItem(3, new ItemStack(BRUSH.get()));
        table.submit(Trace.WARD);
        h.assertTrue(table.locked() && table.pattern()==3 && !table.mastered(3) && table.limit()==0, "locked guide");
        h.assertTrue(menu.clickMenuButton(p,STUDY) && !menu.clickMenuButton(p,STUDY) && HouseWard.known(p)
                && !HouseWard.known(player(h)) && !table.mastered(3), "study without mastery");
        table.submit(Trace.WARD);
        h.assertTrue(table.mastered(3) && table.clickMenuButton(p,4), "trace / batch");
        table.clicked(4,0,ClickType.PICKUP,p);
        h.assertTrue(table.getCarried().is(HouseWard.PAPER.get()) && table.getCarried().getCount()==4 && table.inputs.getItem(2).isEmpty()
                && table.inputs.getItem(3).getDamageValue()==4, "ward settlement"); h.succeed();
    }
    @GameTest(template="empty") public static void postAndRetrieve(GameTestHelper h) {
        var p = player(h); var w = h.getLevel(); var wall = h.absolutePos(P);
        h.setBlock(P, Blocks.STONE);
        p.setShiftKeyDown(true);
        var stack = new ItemStack(HouseWard.PAPER.get(),2);
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        for (var face : new Direction[]{Direction.SOUTH,Direction.UP}) {
            var hit = new BlockHitResult(wall.getCenter().relative(face,.5),face,wall,false);
            var ctx = new UseOnContext(p, InteractionHand.MAIN_HAND,hit);
            h.assertTrue(HouseWard.PAPER.get().useOn(ctx).consumesAction(), "post "+face);
            var pos = wall.relative(face);
            h.assertTrue(w.getBlockState(pos).getValue(HouseWard.FACE)==face, "alignment");
            if (face == Direction.SOUTH) h.assertFalse(HouseWard.PAPER.get().useOn(ctx).consumesAction(), "occupied face");
        }
        h.assertTrue(stack.isEmpty(), "placement charge");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var at = wall.south();
        var hit = new BlockHitResult(at.getCenter(),Direction.SOUTH,at,false);
        w.getBlockState(at).useWithoutItem(w,p,hit);
        h.assertTrue(w.isEmptyBlock(at) && p.getInventory().countItem(HouseWard.PAPER.get())==1, "retrieve");
        h.setBlock(P,Blocks.AIR);
        h.assertTrue(w.isEmptyBlock(wall.above()), "floating ward"); h.succeed();
    }
    @GameTest(template="empty") public static void wardBoundary(GameTestHelper h) {
        h.setBlock(P.below(),Blocks.STONE);
        h.setBlock(P,HouseWard.POSTED.get().defaultBlockState().setValue(HouseWard.FACE,Direction.UP));
        var w = h.getLevel(); var at = h.absolutePos(P);
        var mob = h.spawn(EntityType.HUSK,P.east());
        mob.setNoAi(true);
        h.runAfterDelay(2, () -> {
            var avoid = mob.goalSelector.getAvailableGoals().stream().map(goal -> goal.getGoal())
                    .filter(goal -> goal instanceof IncenseAura.Avoid).findFirst().orElseThrow();
            mob.setPos(at.getCenter().add(6.01,0,0));
            h.assertFalse(avoid.canUse(), "outside six blocks");
            mob.setPos(at.getCenter().add(6,0,0));
            h.assertTrue(avoid.canUse(), "six block boundary");
            Sealing.bind(mob);
            h.assertFalse(avoid.canContinueToUse(), "seal did not interrupt avoidance");
            mob.removeEffect(Sealing.SEALED);
            h.assertTrue(avoid.canUse(), "free zombie ignored ward");
            h.setBlock(P,Blocks.AIR);
            h.assertFalse(avoid.canContinueToUse() || avoid.canUse(), "removed ward still active");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void wardExceptions(GameTestHelper h) {
        h.setBlock(P.below(),Blocks.STONE);
        h.setBlock(P,HouseWard.POSTED.get().defaultBlockState().setValue(HouseWard.FACE,Direction.UP));
        var w = h.getLevel(); var at = h.absolutePos(P); var source = w.getBlockEntity(at);
        for (var type : java.util.List.of(EntityType.ZOMBIE,EntityType.HUSK,EntityType.ZOMBIE_VILLAGER,EntityType.DROWNED,QING.get())) {
            var z = h.spawn(type,P.east());
            h.assertTrue(IncenseAura.radius(source,z,0)==6, "not repelled "+type);
            Sealing.bind(z);
            h.assertTrue(IncenseAura.radius(source,z,0)==0, "sealed zombie blocked");
            z.discard();
        }
        var z = h.spawn(EntityType.HUSK,P.west());
        Sealing.bind(z); new Escort().add(player(h),z,0);
        h.assertTrue(IncenseAura.radius(source,z,0)==0 && IncenseAura.radius(source,h.spawn(EntityType.SKELETON,P.east()),0)==0,"escort or skeleton");
        h.setBlock(P,Blocks.AIR);
        h.assertTrue(source.isRemoved(),"ward retained"); h.succeed();
    }
}
