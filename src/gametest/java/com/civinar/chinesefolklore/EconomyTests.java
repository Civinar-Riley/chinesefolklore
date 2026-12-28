package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.Economy.*;
import static com.civinar.chinesefolklore.EscortTests.*;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.Fuzhou.COIN;
import static com.civinar.chinesefolklore.Mint.*;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import top.theillusivec4.curios.api.CuriosApi;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class EconomyTests {
    private static Mint furnace(GameTestHelper h, int copper, int coal) {
        h.setBlock(P, MINT.get());
        var mint=(Mint)h.getLevel().getBlockEntity(h.absolutePos(P));
        if (copper>0) mint.setItem(COPPER,new ItemStack(Items.COPPER_INGOT,copper));
        if (coal>0) mint.setItem(FUEL,new ItemStack(Items.COAL,coal));
        mint.setItem(DIE,new ItemStack(MOLD.get()));
        return mint;
    }
    private static void run(Mint mint,int ticks) { for (int t=0;t<ticks;t++) mint.tick(); }
    private static ItemStack coins(int n) { return new ItemStack(COIN.get(),n); }
    private static ItemStack wear(GameTestHelper h,Player p) {
        var inv=CuriosApi.getCuriosInventory(p).orElseThrow();
        var belt=inv.getStacksHandler("belt").orElseThrow().getStacks();
        h.assertTrue(belt.isItemValid(0,new ItemStack(POUCH.get())),"belt rejected pouch");
        inv.setEquippedCurio("belt",0,new ItemStack(POUCH.get()));
        var pouch=CoinPouch.equipped(p);
        h.assertTrue(pouch.is(POUCH.get()),"worn pouch");
        return pouch;
    }
    @GameTest(template="empty") public static void economyRecipes(GameTestHelper h) {
        String i="minecraft:iron_ingot", c="minecraft:copper_ingot", s="minecraft:stone_bricks", f="minecraft:furnace";
        var mold=craft(h,3,i,i,i,i,"copper_coin",i,i,i,i);
        h.assertTrue(mold.is(MOLD.get()) && mold.getMaxDamage()==256,"mold");
        h.assertTrue(craft(h,3,s,c,s,c,f,c,s,c,s).is(MINT.get().asItem()),"mint");
        String l="minecraft:leather", t="minecraft:string";
        h.assertTrue(craft(h,3,l,"",l,t,"copper_coin",t).is(POUCH.get()),"pouch");
        var buns=craft(h,3,"minecraft:wheat","minecraft:wheat","minecraft:sugar");
        var food=buns.get(DataComponents.FOOD);
        h.assertTrue(buns.is(MANTOU.get()) && buns.getCount()==2 && food.nutrition()==5 && food.saturation()==6,"mantou");
        var anvil=new AnvilMenu(0,player(h).getInventory());
        mold.setDamageValue(90);
        anvil.getSlot(0).set(mold); anvil.getSlot(1).set(new ItemStack(Items.IRON_INGOT));
        h.assertTrue(anvil.getSlot(2).getItem().is(MOLD.get()) && anvil.getSlot(2).getItem().getDamageValue()==26,"repair");
        h.succeed();
    }
    @GameTest(template="empty") public static void sixtyFourCoins(GameTestHelper h) {
        var mint=furnace(h,16,2); run(mint,99);
        h.assertTrue(mint.getItem(OUTPUT).isEmpty() && mint.getItem(DIE).getDamageValue()==0,"early settlement");
        run(mint,701);
        h.assertTrue(mint.getItem(OUTPUT).getCount()==32 && mint.getItem(FUEL).getCount()==1,"one coal");
        run(mint,800);
        h.assertTrue(mint.getItem(OUTPUT).getCount()==64 && mint.getItem(COPPER).isEmpty() && mint.getItem(FUEL).isEmpty()
                && mint.getItem(DIE).getDamageValue()==16 && mint.progress.get(2)==0,"two coal");
        run(mint,500);
        h.assertFalse(mint.getBlockState().getValue(BlockStateProperties.LIT),"idle light"); h.succeed();
    }
    @GameTest(template="empty") public static void pauseResume(GameTestHelper h) {
        var mint=furnace(h,2,1); mint.setItem(OUTPUT,coins(61));run(mint,200);
        h.assertTrue(mint.getItem(FUEL).getCount()==1 && mint.progress.get(0)==0,"3 free slots");
        mint.removeItem(OUTPUT,1);run(mint,42);var die=mint.removeItem(DIE,1);run(mint,100);
        mint.setItem(DIE,die);var copper=mint.removeItem(COPPER,2);run(mint,100);
        mint.setItem(COPPER,copper);mint.setItem(OUTPUT,coins(61));run(mint,100);
        h.assertTrue(mint.progress.get(0)==42 && mint.saveWithoutMetadata(h.getLevel().registryAccess()).getInt("Heat")==1516,"paused fuel");
        mint.removeItem(OUTPUT,1);run(mint,58);
        h.assertTrue(mint.getItem(OUTPUT).getCount()==64 && die.getDamageValue()==1,"resumed once"); h.succeed();
    }
    @GameTest(template="empty") public static void savedBatch(GameTestHelper h) {
        var mint=furnace(h,2,1);run(mint,25);
        var lookup=h.getLevel().registryAccess();var tag=mint.saveWithoutMetadata(lookup);
        // Simulate a save made with an earlier server configuration.
        tag.putInt("Duration",60); tag.putInt("Coins",7);
        var loaded=MINT.get().newBlockEntity(mint.getBlockPos(),mint.getBlockState());
        loaded.loadWithComponents(tag,lookup);h.getLevel().setBlockEntity(loaded);
        run(loaded,34); h.assertTrue(loaded.getItem(OUTPUT).isEmpty(),"offline processing");
        run(loaded,1); h.assertTrue(loaded.getItem(OUTPUT).getCount()==7,"saved batch settings");
        run(loaded,100);h.assertTrue(loaded.getItem(OUTPUT).getCount()==11 && loaded.getItem(DIE).getDamageValue()==2,"new settings");
        h.succeed();
    }
    @GameTest(template="empty") public static void fuelAndLastUse(GameTestHelper h) {
        var mint=furnace(h,2,0);mint.getItem(DIE).setDamageValue(255);
        mint.setItem(FUEL,new ItemStack(Items.STICK));run(mint,170);
        h.assertTrue(mint.progress.get(0)==50 && mint.getItem(COPPER).getCount()==2,"stick");
        mint.setItem(FUEL,new ItemStack(Items.LAVA_BUCKET));run(mint,160);
        h.assertTrue(mint.getItem(OUTPUT).getCount()==4 && mint.getItem(DIE).isEmpty() && mint.getItem(FUEL).is(Items.BUCKET),"final use or bucket");
        h.succeed();
    }
    @GameTest(template="empty") public static void hopperFaces(GameTestHelper h) {
        var mint=furnace(h,0,0); var w=h.getLevel();var pos=mint.getBlockPos();
        var top=w.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.UP);
        var side=w.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.NORTH);
        var down=w.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.DOWN);
        var coal=new ItemStack(Items.COAL); var copper=new ItemStack(Items.COPPER_INGOT);
        h.assertTrue(!side.insertItem(0,copper,true).isEmpty() && !top.insertItem(0,coal,true).isEmpty(),"wrong inputs");
        for (var face:Direction.values()) {
            var cap=w.getCapability(Capabilities.ItemHandler.BLOCK,pos,face);
            h.assertTrue(cap.getSlots()==1 && !cap.insertItem(0,new ItemStack(MOLD.get()),false).isEmpty(),"exposed mold");
        }
        h.assertTrue(w.getCapability(Capabilities.ItemHandler.BLOCK,pos,null)==null,"unsided access");
        h.assertTrue(top.insertItem(0,copper,false).isEmpty() && side.insertItem(0,coal,false).isEmpty(),"inputs");
        h.assertTrue(top.extractItem(0,1,false).isEmpty() && side.extractItem(0,1,false).isEmpty(),"extract inputs");
        run(mint,100); h.assertTrue(down.extractItem(0,64,true).getCount()==4,"simulation");
        h.setBlock(P.below(),Blocks.HOPPER);var hopper=(HopperBlockEntity)w.getBlockEntity(pos.below());
        h.assertTrue(HopperBlockEntity.suckInItems(w,hopper) && hopper.countItem(COIN.get())==1 && down.extractItem(0,64,false).getCount()==3,"bottom hopper");
        h.succeed();
    }
    @GameTest(template="empty") public static void lastBatchOnce(GameTestHelper h) {
        var mint=furnace(h,1,1);var a=player(h);var b=player(h);
        var first=new MintMenu(1,a.getInventory(),mint,mint.progress);
        var second=new MintMenu(2,b.getInventory(),mint,mint.progress);
        run(mint,100);
        h.assertTrue(first.quickMoveStack(a,OUTPUT).getCount()==4 && second.quickMoveStack(b,OUTPUT).isEmpty(),"duplicate withdrawal");
        h.assertTrue(a.getInventory().countItem(COIN.get())+b.getInventory().countItem(COIN.get())==4,"wrong total");h.succeed();
    }
    @GameTest(template="empty") public static void brokenMint(GameTestHelper h) {
        var mint=furnace(h,2,2);run(mint,150);
        var at=mint.getBlockPos();var w=h.getLevel();w.destroyBlock(at,false);
        var drops=w.getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(1));
        h.assertTrue(drops.size()==4 && drops.stream().mapToInt(d->d.getItem().getCount()).sum()==7,"break drops");
        h.assertTrue(drops.stream().anyMatch(d->d.getItem().is(COIN.get()) && d.getItem().getCount()==4),"partial batch");h.succeed();
    }
    @GameTest(template="empty") public static void pouchSlots(GameTestHelper h) {
        var p=player(h);var inv=p.getInventory();var bag=new ItemStack(POUCH.get()); inv.setItem(0,bag);
        var menu=new PouchMenu(1,inv,bag,0); p.containerMenu=menu;
        inv.setItem(9,new ItemStack(Items.DIAMOND));
        h.assertTrue(menu.quickMoveStack(p,9).isEmpty() && !menu.getSlot(0).mayPlace(bag),"non-coin");
        inv.setItem(9,coins(54));menu.quickMoveStack(p,9);
        menu.clicked(0,0,ClickType.SWAP,p);menu.clicked(36,0,ClickType.THROW,p);
        h.assertTrue(inv.getItem(0)==bag && CoinPouch.balance(p)==0 && !CoinPouch.pay(p,1),"source lock or unworn spending");
        var restored=ItemStack.parse(p.registryAccess(),bag.save(p.registryAccess())).orElseThrow();
        h.assertTrue(CoinPouch.read(p,restored).countItem(COIN.get())==54,"component round trip");
        inv.setItem(0,restored);h.assertFalse(menu.stillValid(p),"stale menu");h.succeed();
    }
    @GameTest(template="empty") public static void mixedPayment(GameTestHelper h) {
        var p=player(h);var bag=wear(h,p);
        CoinPouch.read(p,bag).setItem(0,coins(20));p.getInventory().setItem(0,coins(8));
        h.assertFalse(CoinPouch.pay(p,29),"overspend");
        h.assertTrue(CoinPouch.balance(p)==28 && p.getInventory().countItem(COIN.get())==8,"partial payment");
        p.getInventory().setItem(0,coins(10));
        h.assertTrue(CoinPouch.pay(p,29) && CoinPouch.balance(p)==1 && p.getInventory().countItem(COIN.get())==1,"pouch priority");h.succeed();
    }
    @GameTest(template="empty") public static void pickupOverflow(GameTestHelper h) {
        var p=player(h);var bag=wear(h,p);var menu=new PouchMenu(3,p.getInventory(),bag,-1);p.containerMenu=menu;
        for (int i=0;i<9;i++) menu.contents.setItem(i,coins(i==8?59:64));
        var drop=new ItemEntity(h.getLevel(),p.getX(),p.getY(),p.getZ(),coins(29));
        drop.setDefaultPickUpDelay();drop.playerTouch(p);h.assertTrue(drop.getItem().getCount()==29,"delay");
        drop.setNoPickUpDelay();drop.setTarget(java.util.UUID.randomUUID());drop.playerTouch(p);
        h.assertTrue(drop.getItem().getCount()==29,"target");drop.setTarget(null);drop.playerTouch(p);
        h.assertTrue(drop.isRemoved() && menu.contents.countItem(COIN.get())==576 && p.getInventory().countItem(COIN.get())==24,"overflow");
        menu.quickMoveStack(p,0);
        h.assertTrue(CoinPouch.read(p,bag).countItem(COIN.get())==512 && CoinPouch.balance(p)==600,"stale slots"); h.succeed();
    }
    @GameTest(template="empty") public static void fullInventoryPickup(GameTestHelper h) {
        var p=player(h);wear(h,p);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
        var drop=new ItemEntity(h.getLevel(),p.getX(),p.getY(),p.getZ(),coins(11));drop.setNoPickUpDelay();drop.playerTouch(p);
        h.assertTrue(drop.isRemoved() && CoinPouch.balance(p)==11,"full inventory");h.succeed();
    }
    @GameTest(template="empty") public static void altarPrayer(GameTestHelper h) {
        var p=player(h);var bag=wear(h,p);var burner=setup(h);var w=h.getLevel();long now=w.getGameTime();
        CoinPouch.read(p,bag).setItem(0,coins(1));p.getInventory().setItem(0,coins(2));
        var menu=new RitualMenu(1,p.getInventory(),h.absolutePos(P));
        h.assertTrue(menu.clickMenuButton(p,6) && menu.clickMenuButton(p,3),"begin prayer");
        menu.advance(now+99);
        h.assertTrue(CoinPouch.balance(p)==3 && burner.available(w)==4 && !p.hasEffect(Prayer.PROTECTION),"early prayer");
        menu.advance(now+100);menu.advance(now+101);
        h.assertTrue(CoinPouch.balance(p)==1 && p.getInventory().countItem(COIN.get())==1 && burner.available(w)==3
                && burner.ashes()==1 && p.getEffect(Prayer.PROTECTION).getDuration()==12000,"prayer settlement");
        h.assertTrue(tray(h).items.stream().noneMatch(ItemStack::isEmpty),"unrelated offerings consumed");
        h.succeed();
    }
    @GameTest(template="empty") public static void interruptedPrayer(GameTestHelper h) {
        var p=player(h);var burner=setup(h);var w=h.getLevel();var menu=new RitualMenu(1,p.getInventory(),h.absolutePos(P));
        p.getInventory().setItem(0,coins(2)); menu.clickMenuButton(p,6);menu.clickMenuButton(p,3);
        p.getInventory().removeItem(0,1);menu.advance(w.getGameTime()+100);
        h.assertTrue(CoinPouch.balance(p)==1 && burner.available(w)==4 && !p.hasEffect(Prayer.PROTECTION),"late shortfall");
        p.getInventory().setItem(0,coins(2));menu.clickMenuButton(p,3); menu.removed(p);menu.advance(w.getGameTime()+100);
        h.assertTrue(CoinPouch.balance(p)==2 && burner.available(w)==4,"close charged");
        menu.clickMenuButton(p,3);burner.spend(w,4);menu.advance(w.getGameTime()+100);
        h.assertTrue(CoinPouch.balance(p)==2 && !p.hasEffect(Prayer.PROTECTION),"reused incense"); h.succeed();
    }
    @GameTest(template="empty") public static void singleStick(GameTestHelper h) {
        var p=player(h);var w=h.getLevel();setup(h);var at=P.north(2);var pos=h.absolutePos(at);
        h.setBlock(at.below(),Blocks.STONE);h.setBlock(at,ChineseFolklore.INCENSE.get());
        var stick=(IncenseEntity)w.getBlockEntity(pos);stick.ignite(w);
        var menu=new RitualMenu(1,p.getInventory(),h.absolutePos(P));
        p.getInventory().setItem(0,coins(2));menu.clickMenuButton(p,6);
        h.assertTrue(menu.clickMenuButton(p,3),"single stick rejected");menu.advance(w.getGameTime()+100);
        h.assertTrue(w.isEmptyBlock(pos) && p.hasEffect(Prayer.PROTECTION) && CoinPouch.balance(p)==0,"single stick payment");h.succeed();
    }
    @GameTest(template="empty") public static void prayerDamage(GameTestHelper h) {
        var p=player(h);var zombie=h.spawn(net.minecraft.world.entity.EntityType.HUSK,P.east());
        var spider=h.spawn(net.minecraft.world.entity.EntityType.SPIDER,P.west());
        Prayer.grant(p);Prayer.grant(p);p.hurt(p.damageSources().mobAttack(zombie),10);
        h.assertTrue(Math.abs(p.getHealth()-10.5f)<.01f,"protection not 5 percent");
        p.invulnerableTime=0;p.setHealth(20);p.hurt(p.damageSources().mobAttack(spider),10);
        h.assertTrue(Math.abs(p.getHealth()-10)<.01f,"non-spirit protection");h.succeed();
    }
    @GameTest(template="empty") public static void partialPickup(GameTestHelper h) {
        var p=player(h);var bag=wear(h,p);var slots=CoinPouch.read(p,bag);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
        for(int i=0;i<9;i++)slots.setItem(i,coins(i==8?59:64));
        var drop=new ItemEntity(h.getLevel(),p.getX(),p.getY(),p.getZ(),coins(29));
        drop.setNoPickUpDelay();drop.playerTouch(p);drop.playerTouch(p);
        h.assertTrue(!drop.isRemoved() && drop.getItem().getCount()==24 && CoinPouch.balance(p)==576,"coins lost at capacity");
        p.getInventory().setItem(0,ItemStack.EMPTY);drop.playerTouch(p);
        h.assertTrue(drop.isRemoved() && CoinPouch.balance(p)==600,"overflow not recovered");h.succeed();
    }
    @GameTest(template="empty") public static void mintWorkshop(GameTestHelper h) {
        Mint[] furnaces=new Mint[64];var world=h.getLevel();
        for (int i=0;i<64;i++) {
            var at=P.offset((i%8)-4,0,(i/8)-4);h.setBlock(at,MINT.get());
            furnaces[i]=(Mint)world.getBlockEntity(h.absolutePos(at));
        }
        // Exercise the idle fast path, then stall on missing molds and resume all 64 together.
        for (int j=0;j<100;j++) for (var f:furnaces) f.tick();
        for (var f:furnaces) {
            f.setItem(COPPER,new ItemStack(Items.COPPER_INGOT,8));f.setItem(FUEL,new ItemStack(Items.COAL));
        }
        for (int j=0;j<100;j++) for (var f:furnaces) f.tick();
        for (var f:furnaces) {
            h.assertTrue(f.progress.get(0)==0 && f.getItem(FUEL).getCount()==1,"idle burn");
            f.setItem(DIE,new ItemStack(MOLD.get()));
        }
        for (int j=0;j<800;j++) for (var f:furnaces) {
            f.tick();
            if (j%147==0) f.loadWithComponents(f.saveWithoutMetadata(world.registryAccess()),world.registryAccess());
        }
        int total=0;
        for (var f:furnaces) {
            total+=f.getItem(OUTPUT).getCount();
            h.assertTrue(f.getItem(DIE).getDamageValue()==8 && f.getItem(FUEL).isEmpty() && f.getItem(COPPER).isEmpty(),"workshop accounting");
        }
        h.assertTrue(total==2048,"64 furnaces should yield 2048 coins");h.succeed();
    }
}
