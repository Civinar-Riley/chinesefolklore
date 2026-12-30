package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CandleStand.*;
import static com.civinar.chinesefolklore.EscortTests.P;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.GardenDecorTests.*;
import static net.minecraft.world.InteractionHand.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class CandleStandTests {
    private static ItemStack wax(int n) {
        var candle = new ItemStack(Rites.CANDLE.get(), n);
        candle.set(DataComponents.CUSTOM_NAME, Component.literal("故园"));
        return candle;
    }
    private static Player stand(GameTestHelper h) {
        var p = player(h);
        h.setBlock(P.below(), Blocks.STONE);
        h.assertTrue(place(h, p, STAND.get(), P.below(), Direction.UP) && p.getMainHandItem().isEmpty(), "place stand");
        return p;
    }
    private static int stage(GameTestHelper h) { return h.getBlockState(P).getValue(STAGE); }
    private static void click(GameTestHelper h, Player p, BlockPos pos, ItemStack held) {
        p.setItemInHand(MAIN_HAND, held);
        h.useBlock(pos, p);
    }
    private static ItemInteractionResult use(GameTestHelper h, Player p, InteractionHand hand) {
        return h.getBlockState(P).useItemOn(p.getItemInHand(hand), h.getLevel(), p, hand, hit(h.absolutePos(P), Direction.UP));
    }
    private static CompoundTag save(GameTestHelper h) {
        var w = h.getLevel();
        return w.getBlockEntity(h.absolutePos(P)).saveWithFullMetadata(w.registryAccess());
    }
    private static void reload(GameTestHelper h, CompoundTag data) {
        var w = h.getLevel(); var pos = h.absolutePos(P);
        var be = BlockEntity.loadStatic(pos, w.getBlockState(pos), data, w.registryAccess());
        h.assertTrue(be instanceof CandleStand.Socket, "socket load");
        w.removeBlockEntity(pos);
        w.setBlockEntity(be);
    }
    private static void litStand(GameTestHelper h, Player p, BlockPos at) {
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, STAND.get());
        click(h, p, at, wax(1));
        click(h, p, at, new ItemStack(Items.FLINT_AND_STEEL));
        h.assertTrue(h.getBlockState(at).getValue(STAGE) == LIT, "failed to light stand at " + at);
    }
    @GameTest(template="empty") public static void craftBothFittings(GameTestHelper h) {
        String c = "minecraft:copper_ingot", block = "minecraft:copper_block", dye = "minecraft:black_dye";
        h.assertTrue(ItemStack.matches(craft(h, 1, c,block,c), new ItemStack(STAND.get(),2)), "pair of stands");
        h.assertTrue(ItemStack.matches(craft(h, 2, "minecraft:red_candle","red_cord"), new ItemStack(Rites.CANDLE.get(),2)), "pair of red candles");
        for (String wood : List.of("peach_planks", "minecraft:dark_oak_planks", "minecraft:bamboo_planks")) {
            var tablet = craft(h,3, "",dye,"", wood,wood,wood);
            h.assertTrue(ItemStack.matches(tablet, new ItemStack(TABLET.get())) && !tablet.is(GhostFestival.TABLET.get().asItem()), "tablet " + wood);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void supportOrientationAndTools(GameTestHelper h) {
        var p = player(h); var w = h.getLevel(); var pos = h.absolutePos(P);
        h.setBlock(P.north(), Blocks.STONE);
        for (var b : List.of(STAND.get(), TABLET.get())) {
            h.assertTrue(!place(h,p,b,P.north(),Direction.SOUTH) && p.getMainHandItem().is(b.asItem()), "floating piece");
            for (var facing : Direction.Plane.HORIZONTAL) {
                h.setBlock(P.below(), Blocks.STONE);
                p.setYRot(facing.getOpposite().toYRot());
                h.assertTrue(place(h,p,b,P.below(),Direction.UP), "placement");
                var s = h.getBlockState(P);
                h.assertTrue(s.getValue(GardenDecor.FACE)==facing && !s.getValue(GardenDecor.TABLE)
                        && s.rotate(Rotation.CLOCKWISE_90).getValue(GardenDecor.FACE)==facing.getClockWise()
                        && s.mirror(Mirror.LEFT_RIGHT).getValue(GardenDecor.FACE)==Mirror.LEFT_RIGHT.mirror(facing), "direction");
                h.assertTrue(s.is(b==STAND.get()?BlockTags.MINEABLE_WITH_PICKAXE:BlockTags.MINEABLE_WITH_AXE)
                        && s.requiresCorrectToolForDrops()==(b==STAND.get()) && s.getPistonPushReaction()==PushReaction.BLOCK
                        && !s.isRandomlyTicking() && s.hasBlockEntity()==(b==STAND.get()), "tools or idle cost");
                w.destroyBlock(pos.below(),false);
                h.assertTrue(w.isEmptyBlock(pos) && count(h,b)==1 && drops(h).size()==1, "support loss");
                drops(h).forEach(Entity::discard);
            }
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void singleCandleAndDurability(GameTestHelper h) {
        var p = stand(h); var spark = new ItemStack(Items.FLINT_AND_STEEL);
        click(h,p,P,spark);
        h.assertTrue(stage(h)==EMPTY && spark.getDamageValue()==0 && h.getBlockState(P.above()).isAir(), "empty stand lit");
        click(h,p,P,wax(3));
        h.assertTrue(stage(h)==READY && ItemStack.matches(p.getMainHandItem(),wax(2)), "insertion cost");
        h.useBlock(P,p);
        h.assertTrue(ItemStack.matches(p.getMainHandItem(),wax(2)) && h.getBlockState(P.above()).isAir(), "double insert");
        click(h,p,P,spark); h.useBlock(P,p);
        var s=h.getBlockState(P); var w=h.getLevel(); var pos=h.absolutePos(P);
        h.assertTrue(stage(h)==LIT && s.getLightEmission(w,pos)==3 && spark.getDamageValue()==1 && h.getBlockState(P.above()).isAir(),"relight cost or stray fire");
        h.assertTrue(STAND.get().getTicker(w,s,SOCKET.get())==null && !w.getBlockTicks().hasScheduledTick(pos,STAND.get()), "idle timer");
        click(h,p,P,ItemStack.EMPTY);
        h.assertTrue(stage(h)==READY && p.getInventory().isEmpty() && h.getBlockState(P).getLightEmission(w,pos)==0, "snuff");
        h.useBlock(P,p);
        h.assertTrue(stage(h)==EMPTY && p.getInventory().items.stream().anyMatch(a->ItemStack.matches(a,wax(1))), "lost custom name");
        h.succeed();
    }
    @GameTest(template="empty") public static void offhandAndFireCharge(GameTestHelper h) {
        var p=stand(h);
        p.setItemInHand(OFF_HAND,wax(1));
        h.assertTrue(!use(h,p,MAIN_HAND).consumesAction() && use(h,p,OFF_HAND).consumesAction()
                && p.getOffhandItem().isEmpty() && stage(h)==READY, "offhand candle");
        p.setItemInHand(OFF_HAND,new ItemStack(Items.FIRE_CHARGE,2));
        h.assertTrue(!use(h,p,MAIN_HAND).consumesAction() && use(h,p,OFF_HAND).consumesAction()
                && p.getOffhandItem().getCount()==1 && stage(h)==LIT, "offhand fire charge");
        use(h,p,OFF_HAND);
        h.assertTrue(p.getOffhandItem().getCount()==1 && stage(h)==LIT && h.getBlockState(P.above()).isAir(), "second charge");
        h.succeed();
    }
    @GameTest(template="empty") public static void permissionsAndCreative(GameTestHelper h) {
        var p=stand(h); p.getAbilities().instabuild=true;
        var visitor=player(h); visitor.getAbilities().mayBuild=false;
        var viewers=List.of(visitor,h.makeMockPlayer(GameType.SPECTATOR));
        for (var denied : viewers) {
            denied.setItemInHand(MAIN_HAND,wax(2));
            h.assertTrue(use(h,denied,MAIN_HAND).consumesAction() && stage(h)==EMPTY && denied.getMainHandItem().getCount()==2, "denied insert");
        }
        click(h,p,P,wax(1));
        h.assertTrue(ItemStack.matches(p.getMainHandItem(),wax(1)) && stage(h)==READY, "creative insertion");
        for (var denied : viewers) {
            denied.setItemInHand(MAIN_HAND,ItemStack.EMPTY); use(h,denied,MAIN_HAND);
            h.assertTrue(denied.getInventory().isEmpty() && stage(h)==READY, "denied retrieval");
            denied.setItemInHand(MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
            h.assertTrue(use(h,denied,MAIN_HAND).consumesAction() && stage(h)==READY && denied.getMainHandItem().getDamageValue()==0, "denied spark");
        }
        click(h,p,P,new ItemStack(Items.FIRE_CHARGE));
        h.assertTrue(stage(h)==LIT && p.getMainHandItem().getCount()==1, "creative charge");
        for (var denied : viewers) {
            denied.setItemInHand(MAIN_HAND,ItemStack.EMPTY); use(h,denied,MAIN_HAND);
            h.assertTrue(stage(h)==LIT, "denied snuff");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void savedCandleAndSharedRetrieval(GameTestHelper h) {
        var p=stand(h); var other=player(h);
        click(h,p,P,wax(1)); reload(h,save(h));
        click(h,p,P,new ItemStack(Items.FLINT_AND_STEEL)); reload(h,save(h));
        h.assertTrue(stage(h)==LIT, "lost flame");
        click(h,other,P,ItemStack.EMPTY); h.useBlock(P,other); click(h,p,P,ItemStack.EMPTY);
        h.assertTrue(stage(h)==EMPTY && p.getInventory().isEmpty() && !save(h).contains("Candle")
                && other.getInventory().items.stream().anyMatch(a->ItemStack.matches(a,wax(1))) && drops(h).isEmpty(), "retrieved twice or renamed");
        h.succeed();
    }
    @GameTest(template="empty") public static void repairCorruptSocket(GameTestHelper h) {
        var p=stand(h); var registry=h.getLevel().registryAccess();
        click(h,p,P,wax(1)); click(h,p,P,new ItemStack(Items.FLINT_AND_STEEL));
        var bad=save(h); bad.put("Candle",new ItemStack(Items.DIAMOND).save(registry)); reload(h,bad);
        h.runAfterDelay(3,()->{
            h.assertTrue(stage(h)==EMPTY && !save(h).contains("Candle") && Rites.litCandles(h.getBlockState(P))==0, "phantom candle");
            var excess=save(h); excess.put("Candle",wax(64).save(registry)); reload(h,excess);
        });
        h.runAfterDelay(6,()->{
            click(h,p,P,ItemStack.EMPTY);
            h.assertTrue(stage(h)==EMPTY && p.getInventory().countItem(Rites.CANDLE.get().asItem())==1, "unbounded count");
            h.succeed();
        });
    }
    @GameTest(template="empty") public static void breakAndLossOfSupport(GameTestHelper h) {
        var w=h.getLevel(); var pos=h.absolutePos(P);
        for (int s : new int[]{EMPTY,READY,LIT}) for (boolean floor : new boolean[]{false,true}) {
            var p=stand(h);
            if (s!=EMPTY) click(h,p,P,wax(1));
            if (s==LIT) click(h,p,P,new ItemStack(Items.FLINT_AND_STEEL));
            w.destroyBlock(floor?pos.below():pos,!floor); w.destroyBlock(pos,true);
            h.assertTrue(w.isEmptyBlock(pos) && w.getBlockEntity(pos)==null && count(h,STAND.get())==1
                    && count(h,Rites.CANDLE.get())==(s==EMPTY?0:1) && drops(h).size()==(s==EMPTY?1:2), "drops "+s+" "+floor);
            if (s!=EMPTY) h.assertTrue(drops(h).stream().anyMatch(e->ItemStack.matches(e.getItem(),wax(1))), "named candle lost");
            drops(h).forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void tabletopAndAltar(GameTestHelper h) {
        var p=player(h); var w=h.getLevel(); var at=h.absolutePos(P);
        h.setBlock(P.below(),Blocks.STONE);
        for (var table:List.of(DisplayTable.PEACH.get(),DisplayTable.DARK.get(),DisplayTable.STONE.get())) {
            h.setBlock(P,table);
            for (var piece : List.of(STAND.get(),TABLET.get())) {
                p.setShiftKeyDown(false); click(h,p,P,new ItemStack(piece));
                h.assertTrue(p.getMainHandItem().isEmpty() && w.isEmptyBlock(at.above()), "normal display");
                p.setShiftKeyDown(true);
                h.assertTrue(!place(h,p,piece,P,Direction.UP), "display overwritten");
                p.setShiftKeyDown(false); click(h,p,P,ItemStack.EMPTY); p.getInventory().clearContent();
                p.setShiftKeyDown(true);
                h.assertTrue(place(h,p,piece,P,Direction.UP) && h.getBlockState(P.above()).getValue(GardenDecor.TABLE), "table mount");
                p.setShiftKeyDown(false); click(h,p,P,new ItemStack(Items.APPLE));
                h.assertTrue(p.getMainHandItem().is(Items.APPLE), "covered section reused");
                w.destroyBlock(at.above(),true); drops(h).forEach(Entity::discard);
            }
        }
        var altar=Rites.PEACH_ALTAR.get(); h.setBlock(P,altar); altar.setPlacedBy(w,at,h.getBlockState(P),p,new ItemStack(altar));
        p.setShiftKeyDown(true);
        for (var piece : List.of(STAND.get(),TABLET.get())) h.assertTrue(!place(h,p,piece,P,Direction.UP), "covered altar");
        h.succeed();
    }
    @GameTest(template="empty") public static void bothEndsReturnContentsOnce(GameTestHelper h) {
        var p=player(h); var w=h.getLevel();
        for (var facing : Direction.Plane.HORIZONTAL) {
            var s=LongTableTests.place(h,true,facing); var other=OfferingTable.section(P,s,2);
            p.setShiftKeyDown(true);
            h.assertTrue(place(h,p,TABLET.get(),P,Direction.UP) && place(h,p,STAND.get(),other,Direction.UP), "two fittings");
            p.setShiftKeyDown(false); click(h,p,other.above(),wax(1)); click(h,p,other.above(),new ItemStack(Items.FLINT_AND_STEEL));
            w.destroyBlock(h.absolutePos(P),true);
            h.assertTrue(h.getBlockState(other.above()).isAir() && h.getBlockState(P.above()).isAir()
                    && count(h,Rites.DARK_BENCH.get())==1 && count(h,STAND.get())==1 && count(h,TABLET.get())==1
                    && count(h,Rites.CANDLE.get())==1 && drops(h).size()==4, "long table recovery "+facing);
            drops(h).forEach(Entity::discard);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void mixedCandlesAndRitualBounds(GameTestHelper h) {
        var p=EscortTests.player(h); EscortTests.setup(h);
        var menu = new RitualMenu(1,p.getInventory(),h.absolutePos(P));
        h.setBlock(P.west(2).below(),Blocks.STONE);
        h.setBlock(P.west(2),Rites.CANDLE.get().defaultBlockState().setValue(CandleBlock.LIT,true).setValue(CandleBlock.CANDLES,3));
        litStand(h,p,P.offset(3,2,3)); litStand(h,p,P.east(4)); litStand(h,p,P.above(3));
        menu.inspect(); h.assertTrue(menu.data.get(2)==4, "ritual bounds or candle count");
        click(h,p,P.offset(3,2,3),ItemStack.EMPTY); menu.inspect();
        h.assertTrue(menu.data.get(2)==3, "extinguished stand counted"); h.succeed();
    }
    @GameTest(template="empty") public static void snuffInterruptsBanishWithoutPayment(GameTestHelper h) {
        var p=EscortTests.player(h); var burner=EscortTests.setup(h); var w=h.getLevel();
        var z=h.spawn(EntityType.HUSK,P.south(2)); Sealing.bind(z);
        litStand(h,p,P.west(2)); litStand(h,p,P.east(2));
        var menu=new RitualMenu(1,p.getInventory(),h.absolutePos(P)); menu.clickMenuButton(p,2);
        h.assertTrue(menu.data.get(2)==2 && menu.clickMenuButton(p,3), "stand pair not accepted");
        click(h,p,P.west(2),ItemStack.EMPTY); menu.advance(w.getGameTime()+200);
        h.assertTrue(z.isAlive() && burner.available(w)==4 && !EscortTests.tray(h).items.get(2).isEmpty(), "charged after interruption");
        click(h,p,P.west(2),new ItemStack(Items.FLINT_AND_STEEL));
        h.assertTrue(menu.clickMenuButton(p,3), "relit pair rejected"); menu.advance(w.getGameTime()+200);
        h.assertTrue(!z.isAlive() && burner.available(w)==1 && p.getInventory().countItem(Rites.RESIDUE.get())==1, "banish settlement");
        h.succeed();
    }
    @GameTest(template="empty") public static void zhongyuanRechecksFlamesAtLaunch(GameTestHelper h) {
        var x=GhostFestivalTests.fixture(h); var site=GhostFestivalTests.P; var w=x.w(); var p=x.p();
        h.setBlock(site.north(2),Blocks.AIR);
        litStand(h,p,site.west(2)); litStand(h,p,site.north(2));
        var f=GhostFestivalTests.begin(x);
        click(h,p,site.west(2),ItemStack.EMPTY);
        var l=GhostFestival.inspect(w,x.site(),p);
        h.assertTrue(l.candles()==1 && !l.ready() && !x.book().launch(w,f,p), "missing candle accepted");
        l=GhostFestival.inspect(w,x.site(),p);
        h.assertTrue(l.rice()==2 && l.papers()==8 && f.souls.isEmpty(), "premature festival cost");
        h.succeed();
    }
}
