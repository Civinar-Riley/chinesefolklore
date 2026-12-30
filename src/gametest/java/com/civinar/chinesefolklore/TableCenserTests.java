package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.GardenDecor.*;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import static com.civinar.chinesefolklore.TableCenser.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class TableCenserTests {
    private static Player setup(GameTestHelper h) {
        var p = player(h);
        h.setBlock(P.below(),Blocks.STONE);
        h.assertTrue(place(h,p,CENSER.get(),P.below(),Direction.UP) && p.getMainHandItem().isEmpty()
                && !h.getBlockState(P).getValue(TABLE),"ground censer");
        return p;
    }
    private static ItemStack stick(int count) {
        var stack = new ItemStack(INCENSE.get(),count);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal("檀香"));
        return stack;
    }
    private static CompoundTag save(GameTestHelper h) {
        var w = h.getLevel();
        return w.getBlockEntity(h.absolutePos(P)).saveWithFullMetadata(w.registryAccess());
    }
    private static void restore(GameTestHelper h, CompoundTag nbt) {
        var w=h.getLevel(); var pos=h.absolutePos(P);
        var copy=BlockEntity.loadStatic(pos,h.getBlockState(P),nbt,w.registryAccess());
        h.assertTrue(copy instanceof TableCenser.Contents,"censer load");
        w.removeBlockEntity(pos);
        w.setBlockEntity(copy);
    }
    private static int stage(GameTestHelper h) { return h.getBlockState(P).getValue(STAGE); }
    private static ItemInteractionResult use(GameTestHelper h, Player p, InteractionHand hand) {
        return h.getBlockState(P).useItemOn(p.getItemInHand(hand),h.getLevel(),p,hand,hit(h.absolutePos(P),Direction.UP));
    }
    private static void use(GameTestHelper h, Player p, ItemStack stack) {
        p.setItemInHand(MAIN_HAND,stack); h.useBlock(P,p);
    }
    @GameTest(template="empty") public static void squareTableSections(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var pos=h.absolutePos(P);
        h.setBlock(P.below(),Blocks.STONE);
        for (var block : List.of(DisplayTable.PEACH.get(),DisplayTable.DARK.get(),DisplayTable.STONE.get())) {
            h.setBlock(P,block);
            var table=(DisplayTable.Contents)w.getBlockEntity(pos);
            for (var fitting : List.of(FISH.get(),CENSER.get())) {
                p.setShiftKeyDown(false); use(h,p,new ItemStack(fitting));
                h.assertTrue(p.getMainHandItem().isEmpty() && table.items.stream().anyMatch(i->i.is(fitting.asItem()))
                        && w.isEmptyBlock(pos.above()),"ordinary use should display");
                p.setShiftKeyDown(true);
                h.assertTrue(!place(h,p,fitting,P,Direction.UP) && p.getMainHandItem().is(fitting.asItem()),"occupied section");
                p.setShiftKeyDown(false); use(h,p,ItemStack.EMPTY);
                h.assertTrue(p.getInventory().countItem(fitting.asItem())==1,"display return"); p.getInventory().clearContent();
                p.setShiftKeyDown(true);
                h.assertTrue(place(h,p,fitting,P,Direction.UP) && w.getBlockState(pos.above()).getValue(TABLE)
                        && p.getMainHandItem().isEmpty(),"working fitting");
                p.setShiftKeyDown(false); use(h,p,new ItemStack(Items.APPLE));
                h.assertTrue(p.getMainHandItem().is(Items.APPLE) && table.items.stream().allMatch(ItemStack::isEmpty),"double display");
                w.destroyBlock(pos.above(),true);
                h.assertTrue(count(h,fitting)==1 && !coversTable(w,pos),"uncovering"); drops(h).forEach(Entity::discard);
                h.useBlock(P,p); h.assertTrue(p.getMainHandItem().isEmpty(),"display still blocked");
                h.useBlock(P,p); p.getInventory().clearContent();
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void longTableHoldsTwoFittings(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var pos=h.absolutePos(P);
        for (boolean dark : new boolean[]{false,true}) for (var face : Direction.Plane.HORIZONTAL) {
            var s=LongTableTests.place(h,dark,face); var other=OfferingTable.section(P,s,2);
            p.setShiftKeyDown(true);
            h.assertTrue(place(h,p,FISH.get(),P,Direction.UP),"first half");
            p.setShiftKeyDown(false); p.setItemInHand(MAIN_HAND,new ItemStack(Items.APPLE));
            h.assertTrue(LongTableTests.use(h,p,s,1,0,MAIN_HAND)==ItemInteractionResult.FAIL && p.getMainHandItem().is(Items.APPLE),"covered section");
            LongTableTests.use(h,p,s,2,1,MAIN_HAND);
            h.assertTrue(p.getMainHandItem().isEmpty() && LongTableTests.tray(h,s,2).items.get(1).is(Items.APPLE),"other half blocked");
            p.setShiftKeyDown(true);
            h.assertTrue(!place(h,p,CENSER.get(),other,Direction.UP),"censer overwrote apple");
            p.setShiftKeyDown(false); p.setItemInHand(MAIN_HAND,ItemStack.EMPTY); LongTableTests.use(h,p,s,2,1,MAIN_HAND);
            h.assertTrue(p.getInventory().countItem(Items.APPLE)==1,"apple lost"); p.getInventory().clearContent();
            p.setShiftKeyDown(true); h.assertTrue(place(h,p,CENSER.get(),other,Direction.UP),"second half");
            p.setShiftKeyDown(false); p.setItemInHand(MAIN_HAND,stick(1)); h.useBlock(other.above(),p);
            w.destroyBlock(h.absolutePos(other),true);
            h.assertTrue(w.isEmptyBlock(pos) && w.isEmptyBlock(pos.above()) && h.getBlockState(other.above()).isAir()
                    && count(h,FISH.get())==1 && count(h,CENSER.get())==1 && count(h,INCENSE.get())==1 && count(h,s.getBlock())==1
                    && drops(h).size()==4,"long table recovery " + face);
            drops(h).forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void altarRemainsForRituals(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var altar=Rites.PEACH_ALTAR.get();
        h.setBlock(P,altar); altar.setPlacedBy(w,h.absolutePos(P),h.getBlockState(P),p,new ItemStack(altar));
        p.setShiftKeyDown(true);
        for (var block : List.of(FISH.get(), CENSER.get()))
            h.assertTrue(!place(h,p,block,P,Direction.UP) && p.getMainHandItem().is(block.asItem()) && h.getBlockState(P.above()).isAir(),"covered altar");
        p.setShiftKeyDown(false); use(h,p,new ItemStack(Items.APPLE));
        h.assertTrue(p.getMainHandItem().isEmpty(),"altar display lost");
        h.succeed();
    }
    @GameTest(template="empty") public static void burningCenserCannotPayForPrayer(GameTestHelper h) {
        var p=setup(h); var w=h.getLevel(); var at=h.absolutePos(P.north(2)); var altar=Rites.DARK_ALTAR.get();
        w.setBlock(at,altar.defaultBlockState(),3); altar.setPlacedBy(w,at,w.getBlockState(at),p,new ItemStack(altar));
        use(h,p,stick(1)); use(h,p,new ItemStack(Items.FLINT_AND_STEEL));
        var menu=new RitualMenu(1,p.getInventory(),at);
        h.assertTrue(stage(h)==LIT && menu.clickMenuButton(p,6) && menu.data.get(1)==0,"decorative incense counted for prayer");
        var real=h.absolutePos(P.east()); h.setBlock(P.east().below(),Blocks.STONE); h.setBlock(P.east(),INCENSE.get());
        ((IncenseEntity)w.getBlockEntity(real)).ignite(w);
        h.assertTrue(menu.clickMenuButton(p,6) && menu.data.get(1)==1 && stage(h)==LIT,"prayer control stick not counted");
        h.succeed();
    }
    @GameTest(template="empty") public static void singleNamedStickAcrossSave(GameTestHelper h) {
        var p=setup(h); var other=player(h);
        use(h,p,stick(3)); h.assertTrue(stage(h)==READY && ItemStack.matches(p.getMainHandItem(),stick(2)),"insert one");
        use(h,other,new ItemStack(INCENSE.get()));
        h.assertTrue(other.getMainHandItem().getCount()==1 && stage(h)==READY && h.getBlockState(P.above()).isAir(),"double insert or spill");
        restore(h,save(h)); use(h,other,ItemStack.EMPTY);
        h.assertTrue(stage(h)==EMPTY && other.getInventory().items.stream().anyMatch(s->ItemStack.matches(s,stick(1))),"name lost");
        var third=player(h); h.useBlock(P,third);
        h.assertTrue(third.getInventory().isEmpty() && drops(h).isEmpty(),"two players retrieved the same stick");
        h.succeed();
    }
    @GameTest(template="empty") public static void offhandInsertAndIgnite(GameTestHelper h) {
        var p=setup(h); p.setItemInHand(OFF_HAND,stick(2));
        h.assertTrue(!use(h,p,MAIN_HAND).consumesAction() && use(h,p,OFF_HAND).consumesAction()
                && stage(h)==READY && ItemStack.matches(p.getOffhandItem(),stick(1)),"empty primary hand masked offhand incense");
        p.setItemInHand(OFF_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        h.assertTrue(!use(h,p,MAIN_HAND).consumesAction() && use(h,p,OFF_HAND).consumesAction()
                && stage(h)==LIT && p.getOffhandItem().getDamageValue()==1 && p.getMainHandItem().isEmpty(),"offhand spark");
        h.succeed();
    }
    @GameTest(template="empty") public static void oneIgnitionOneDeadline(GameTestHelper h) {
        var p=setup(h); var w=h.getLevel(); var spark=new ItemStack(Items.FLINT_AND_STEEL);
        use(h,p,spark); h.assertTrue(spark.getDamageValue()==0 && stage(h)==EMPTY && h.getBlockState(P.above()).isAir(),"empty ignition");
        use(h,p,stick(1)); use(h,p,spark); var tag=save(h); long due=tag.getLong("Expires");
        h.assertTrue(stage(h)==LIT && !tag.contains("Stored") && due-w.getGameTime()==12000 && spark.getDamageValue()==1
                && w.getBlockTicks().hasScheduledTick(h.absolutePos(P),CENSER.get()),"ignition");
        h.runAfterDelay(4,()->{
            h.useBlock(P,p); use(h,p,ItemStack.EMPTY);
            h.assertTrue(spark.getDamageValue()==1 && stage(h)==LIT && save(h).getLong("Expires")==due
                    && p.getInventory().isEmpty() && h.getBlockState(P.above()).isAir(),"relight or early ash");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void burningStickLightsButDoesNotTransfer(GameTestHelper h) {
        var p=setup(h); use(h,p,stick(1));
        var lit=new ItemStack(IncenseItem.LIT.get()); use(h,p,lit);
        h.assertTrue(stage(h)==READY,"unlit source");
        lit.inventoryTick(h.getLevel(),p,0,true); var original=lit.copy(); h.useBlock(P,p);
        h.assertTrue(stage(h)==LIT && ItemStack.matches(original,p.getMainHandItem()),"source lost");
        h.succeed();
    }
    @GameTest(template="empty") public static void loadedDeadlineProducesExactlyOneAsh(GameTestHelper h) {
        var p=setup(h); var w=h.getLevel(); var tag=save(h);
        tag.putLong("Expires",w.getGameTime()+7); restore(h,tag);
        h.runAfterDelay(3,()->h.assertTrue(stage(h)==LIT && w.getBlockTicks().hasScheduledTick(h.absolutePos(P),CENSER.get()),"lost countdown"));
        h.runAfterDelay(10,()->{
            h.assertTrue(stage(h)==ASHES && !save(h).contains("Expires"),"timer did not finish");
            use(h,p,stick(1)); h.assertTrue(stage(h)==ASHES && p.getMainHandItem().getCount()==1,"overwrote ash");
            restore(h,save(h)); use(h,p,ItemStack.EMPTY);
            var other=player(h); h.useBlock(P,other);
            h.assertTrue(stage(h)==EMPTY && p.getInventory().countItem(ASH.get())==1 && other.getInventory().isEmpty(),"missing or duplicate ash");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void overdueCenserCatchesUpOnLoad(GameTestHelper h) {
        var p=setup(h); var tag=save(h); tag.putLong("Expires",h.getLevel().getGameTime()-1); restore(h,tag);
        h.runAfterDelay(3,()->{
            h.assertTrue(stage(h)==ASHES && !save(h).contains("Expires"),"expired while unloaded");
            h.useBlock(P,p); h.assertTrue(stage(h)==EMPTY && p.getInventory().countItem(ASH.get())==1,"overdue ash");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void directBreakAndLossOfSupport(GameTestHelper h) {
        var w=h.getLevel(); var pos=h.absolutePos(P);
        for (int stage : new int[]{EMPTY,READY,LIT,ASHES}) for (boolean support : new boolean[]{false,true}) {
            var p=setup(h);
            if (stage==READY || stage==LIT) use(h,p,stick(1));
            if (stage==LIT) use(h,p,new ItemStack(Items.FLINT_AND_STEEL));
            if (stage==ASHES) { var tag=save(h); tag.putLong("Expires",w.getGameTime()); restore(h,tag); }
            w.destroyBlock(support?pos.below():pos,!support); w.destroyBlock(pos,true);
            h.assertTrue(w.isEmptyBlock(pos) && w.getBlockEntity(pos)==null && count(h,CENSER.get())==1
                    && count(h,ASH.get())==(stage==ASHES?1:0) && count(h,INCENSE.get())==(stage==READY?1:0)
                    && drops(h).size()==(stage==READY || stage==ASHES?2:1),"drop stage="+stage+" support="+support);
            if (stage==READY) h.assertTrue(drops(h).stream().anyMatch(e->ItemStack.matches(e.getItem(),stick(1))),"dropped name");
            drops(h).forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void ignoreInvalidStoredItems(GameTestHelper h) {
        var p=setup(h); var tag=save(h); var r=h.getLevel().registryAccess();
        tag.put("Stored",new ItemStack(Items.DIAMOND).save(r)); restore(h,tag); h.useBlock(P,p);
        h.assertTrue(p.getInventory().isEmpty() && !save(h).contains("Stored"),"invalid offering");
        tag.put("Stored",stick(64).save(r)); restore(h,tag); h.useBlock(P,p);
        h.assertTrue(p.getInventory().countItem(INCENSE.get().asItem())==1,"oversized stack");
        tag.putLong("Expires",h.getLevel().getGameTime()+50); restore(h,tag);
        h.assertTrue(!save(h).contains("Stored") && save(h).contains("Expires"),"lit and stored simultaneously");
        h.succeed();
    }
    @GameTest(template="empty") public static void creativeInputsAndDeniedUse(GameTestHelper h) {
        var owner=setup(h); owner.getAbilities().instabuild=true;
        var denied=player(h); denied.getAbilities().mayBuild=false; var spectator=h.makeMockPlayer(GameType.SPECTATOR);
        for (var p : List.of(denied,spectator)) {
            p.setItemInHand(MAIN_HAND,stick(1)); use(h,p,MAIN_HAND);
            h.assertTrue(stage(h)==EMPTY && p.getMainHandItem().getCount()==1,"denied insertion");
        }
        use(h,owner,stick(1)); h.assertTrue(stage(h)==READY && owner.getMainHandItem().getCount()==1,"creative consumption");
        for (var p : List.of(denied,spectator)) {
            p.setItemInHand(MAIN_HAND,ItemStack.EMPTY); use(h,p,MAIN_HAND);
            h.assertTrue(stage(h)==READY && p.getInventory().isEmpty(),"denied retrieval");
            p.setItemInHand(MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
            h.assertTrue(use(h,p,MAIN_HAND).consumesAction() && stage(h)==READY && p.getMainHandItem().getDamageValue()==0,"denied spark fell through to item");
        }
        use(h,owner,new ItemStack(Items.FLINT_AND_STEEL));
        h.assertTrue(stage(h)==LIT && owner.getMainHandItem().getDamageValue()==0,"creative spark"); h.succeed();
    }
}
