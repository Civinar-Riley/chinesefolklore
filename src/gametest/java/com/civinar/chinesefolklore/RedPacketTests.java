package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.RedPacket.*;
import static com.civinar.chinesefolklore.Fuzhou.COIN;
import static com.civinar.chinesefolklore.FolkloreTests.craft;
import static com.civinar.chinesefolklore.EconomyTests.wear;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(ID)
@PrefixGameTestTemplate(false)
public class RedPacketTests {
    private static Player player(GameTestHelper h) {return h.makeMockPlayer(GameType.SURVIVAL);}
    private static ItemStack coins(int count) {return new ItemStack(COIN.get(),count);}
    private static Menu menu(Player p,int index) {
        var menu=new Menu(7,p.getInventory(),index,p.getInventory().getItem(index),UUID.randomUUID(),"");p.containerMenu=menu;return menu;
    }
    private static Menu blank(Player p,int count,int money) {
        p.getInventory().setItem(0,new ItemStack(EMPTY.get(),count));if(money>0)p.getInventory().setItem(1,coins(money));return menu(p,0);
    }
    private static ItemStack gift(GameTestHelper h,int amount,String text) {
        var p=player(h);var menu=blank(p,1,amount);
        h.assertTrue(menu.preview(p,amount,text).isEmpty() && menu.seal(p).isEmpty(),"gift preparation");return p.getInventory().getItem(0).copy();
    }
    private static List<ItemStack> snapshot(Player p) {
        var out=new ArrayList<ItemStack>();for(int i=0;i<p.getInventory().getContainerSize();i++)out.add(p.getInventory().getItem(i).copy());return out;
    }
    private static void unchanged(GameTestHelper h,Player p,List<ItemStack> before) {
        for(int i=0;i<before.size();i++)h.assertTrue(ItemStack.matches(before.get(i),p.getInventory().getItem(i)),"inventory changed at "+i);
    }
    private static void full(Player p) {for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));}
    private static void fillPouch(Player p,ItemStack pouch,int count) {
        var contents=CoinPouch.read(p,pouch);for(int i=0;i<9;i++) {int n=Math.min(64,count);contents.setItem(i,coins(n));count-=n;}
    }

    @GameTest(template="empty") public static void survivalRecipe(GameTestHelper h) {
        var result=craft(h,2,"minecraft:paper","minecraft:red_dye","minecraft:paper");
        h.assertTrue(result.is(EMPTY.get()) && result.getCount()==4 && result.getMaxStackSize()==64 && new ItemStack(FILLED.get()).getMaxStackSize()==1,"red envelope recipe or stacks");h.succeed();
    }
    @GameTest(template="empty") public static void previewAndCancelSpendNothing(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,30);var before=snapshot(p);
        h.assertTrue(m.preview(p,29,"阖家平安").isEmpty() && m.mode==1,"preview");unchanged(h,p,before);
        h.assertTrue(m.act(p,BACK,0,"").isEmpty() && !m.seal(p).isEmpty(),"back left a valid quote");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void minimumAndMaximumAmounts(GameTestHelper h) {
        for(int n:new int[]{1,64}) {var packet=gift(h,n,"");var info=read(packet);h.assertTrue(info!=null && info.amount()==n && info.greeting().isEmpty(),"boundary amount");}h.succeed();
    }
    @GameTest(template="empty") public static void outOfRangeAmountsAreFree(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,64);var before=snapshot(p);
        for(int n:new int[]{-1,0,65,Integer.MAX_VALUE})h.assertTrue(m.preview(p,n,"福").equals("input"),"accepted invalid amount");
        unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void greetingUsesUnicodeCharacters(GameTestHelper h) {
        String twenty="福".repeat(20),supplementary=new String(Character.toChars(0x20000)).repeat(20);
        h.assertTrue(validGreeting(twenty) && validGreeting(supplementary) && !validGreeting(twenty+"福"),"character limits");
        h.assertTrue(read(gift(h,1,supplementary)).greeting().equals(supplementary),"supplementary text lost");h.succeed();
    }
    @GameTest(template="empty") public static void controlsAndFormattingAreRejected(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,8);var before=snapshot(p);
        for(String text:List.of("a\nb","§c福","福\u202e",String.valueOf((char)0xd800),"福".repeat(21)))
            h.assertTrue(m.preview(p,8,text).equals("input"),"invalid greeting accepted");
        unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void insufficientBalanceIsAtomic(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,28);var bag=wear(h,p);fillPouch(p,bag,0);var before=snapshot(p);
        h.assertTrue(m.preview(p,29,"福").equals("funds") && !m.seal(p).isEmpty() && stored(p)==0,"partial debit");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void pouchFirstTwentyPlusTen(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,10);var bag=wear(h,p);fillPouch(p,bag,20);
        h.assertTrue(m.preview(p,29,"新岁平安").isEmpty() && CoinPouch.balance(p)==30,"preview debit");
        h.assertTrue(m.seal(p).isEmpty() && stored(p)==0 && CoinPouch.balance(p)==1 && p.getInventory().getItem(0).getCount()==1,"mixed settlement");
        var packet=p.getInventory().getItem(2);var info=read(packet);
        h.assertTrue(info!=null && info.amount()==29 && info.senderId().equals(p.getUUID()) && info.senderName().equals(p.getGameProfile().getName()) && info.greeting().equals("新岁平安"),"sender or greeting");h.succeed();
    }
    @GameTest(template="empty") public static void unwornPouchCannotFundGift(GameTestHelper h) {
        var p=player(h);var m=blank(p,1,0);var bag=new ItemStack(Economy.POUCH.get());p.getInventory().setItem(9,bag);fillPouch(p,bag,64);
        h.assertTrue(m.preview(p,1,"福").equals("funds") && CoinPouch.read(p,bag).countItem(COIN.get())==64,"spent unworn pouch");h.succeed();
    }
    @GameTest(template="empty") public static void balanceChangeRequiresAnotherPreview(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,30);h.assertTrue(m.preview(p,29,"福").isEmpty(),"preview");
        p.getInventory().getItem(1).grow(1);var before=snapshot(p);
        h.assertTrue(m.seal(p).equals("balance_changed"),"accepted stale balance");unchanged(h,p,before);
        h.assertTrue(m.preview(p,29,"福").isEmpty() && m.seal(p).isEmpty() && CoinPouch.balance(p)==2,"fresh quote");h.succeed();
    }
    @GameTest(template="empty") public static void directConfirmationCannotSkipPreview(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,30);var before=snapshot(p);
        h.assertTrue(!m.act(p,SEAL,29,"福").isEmpty() && !m.seal(p).isEmpty(),"skipped preview");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void changedConfirmationCannotSpend(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,30);m.preview(p,29,"福");var before=snapshot(p);
        h.assertTrue(!m.act(p,SEAL,28,"福").isEmpty() && !m.act(p,SEAL,29,"改字").isEmpty(),"changed quote");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void stackedBlankNeedsRoomForResult(GameTestHelper h) {
        var p=player(h);full(p);var m=blank(p,2,64);var bag=wear(h,p);fillPouch(p,bag,20);var before=snapshot(p);
        h.assertTrue(m.preview(p,8,"福").equals("full") && stored(p)==20,"sealed without output room or partially debited pouch");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void spendingLastCoinsCanFreeAResultSlot(GameTestHelper h) {
        var p=player(h);full(p);var m=blank(p,2,8);
        h.assertTrue(m.preview(p,8,"福").isEmpty() && m.seal(p).isEmpty() && read(p.getInventory().getItem(1))!=null && p.getInventory().getItem(0).getCount()==1,"coin slot not reused");h.succeed();
    }
    @GameTest(template="empty") public static void oneBlankCanFreeItsOwnSlot(GameTestHelper h) {
        var p=player(h);full(p);var m=blank(p,1,64);
        h.assertTrue(m.preview(p,8,"福").isEmpty() && m.seal(p).isEmpty() && read(p.getInventory().getItem(0)).amount()==8 && CoinPouch.balance(p)==56,"blank slot not reused");h.succeed();
    }
    @GameTest(template="empty") public static void offhandBlankSealsExactlyOne(GameTestHelper h) {
        var p=player(h);p.getInventory().setItem(40,new ItemStack(EMPTY.get(),4));p.getInventory().setItem(1,coins(9));var m=menu(p,40);
        h.assertTrue(m.preview(p,8,"福").isEmpty() && m.seal(p).isEmpty() && p.getOffhandItem().getCount()==3 && read(p.getInventory().getItem(0)).amount()==8 && CoinPouch.balance(p)==1,"offhand seal");h.succeed();
    }
    @GameTest(template="empty") public static void creativeSealingStillSpendsRealMoney(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.CREATIVE);var m=blank(p,2,8);
        h.assertTrue(m.preview(p,8,"福").isEmpty() && m.seal(p).isEmpty() && CoinPouch.balance(p)==0 && p.getInventory().getItem(0).getCount()==1,"creative duplicated money");h.succeed();
    }
    @GameTest(template="empty") public static void senderCannotClaimTheirOwnGift(GameTestHelper h) {
        var p=player(h);var m=blank(p,1,8);m.preview(p,8,"福");m.seal(p);var receive=menu(p,0);var before=snapshot(p);
        h.assertTrue(receive.claim(p).equals("own"),"self claim");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void claimRequiresExplicitAction(GameTestHelper h) {
        var p=player(h);p.getInventory().setItem(0,gift(h,29,"福"));var m=menu(p,0);var before=snapshot(p);
        h.assertTrue(m.mode==2 && CoinPouch.balance(p)==0,"opening paid automatically");unchanged(h,p,before);
        h.assertTrue(m.claim(p).isEmpty() && CoinPouch.balance(p)==29 && p.getInventory().getItem(0).is(COIN.get()),"claim or freed source slot");h.succeed();
    }
    @GameTest(template="empty") public static void fullOffhandClaimPaysNothing(GameTestHelper h) {
        var p=player(h);full(p);p.getInventory().setItem(40,gift(h,29,"福"));var m=menu(p,40);var before=snapshot(p);
        h.assertTrue(m.claim(p).equals("full") && CoinPouch.balance(p)==0,"partial claim");unchanged(h,p,before);
        p.getInventory().setItem(9,ItemStack.EMPTY);h.assertTrue(m.claim(p).isEmpty() && CoinPouch.balance(p)==29 && p.getOffhandItem().isEmpty(),"retry after freeing room");h.succeed();
    }
    @GameTest(template="empty") public static void fivePouchSpacesNeedTwentyFourInventorySpaces(GameTestHelper h) {
        var p=player(h);full(p);p.getInventory().setItem(40,gift(h,29,"福"));var bag=wear(h,p);fillPouch(p,bag,571);
        p.getInventory().setItem(10,coins(41));var m=menu(p,40);var before=snapshot(p);
        h.assertTrue(m.claim(p).equals("full") && stored(p)==571,"23 spaces partially paid");unchanged(h,p,before);
        p.getInventory().getItem(10).shrink(1);h.assertTrue(m.claim(p).isEmpty() && stored(p)==576 && p.getInventory().getItem(10).getCount()==64 && p.getOffhandItem().isEmpty(),"5 + 24 payout");h.succeed();
    }
    @GameTest(template="empty") public static void pouchCanReceiveWithFullMainInventory(GameTestHelper h) {
        var p=player(h);full(p);var bag=wear(h,p);fillPouch(p,bag,560);p.getInventory().setItem(40,gift(h,8,"福"));var m=menu(p,40);
        h.assertTrue(m.claim(p).isEmpty() && stored(p)==568 && p.getInventory().countItem(COIN.get())==0,"pouch priority");h.succeed();
    }
    @GameTest(template="empty") public static void unopenedPouchInInventoryIsNotAReceivingSlot(GameTestHelper h) {
        var p=player(h);full(p);var bag=new ItemStack(Economy.POUCH.get());p.getInventory().setItem(9,bag);
        p.getInventory().setItem(40,gift(h,8,"福"));var m=menu(p,40);var before=snapshot(p);
        h.assertTrue(m.claim(p).equals("full") && CoinPouch.read(p,bag).countItem(COIN.get())==0,"credited unworn pouch");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void duplicateClickAndTwoReadersPayOnce(GameTestHelper h) {
        var packet=gift(h,29,"福");var a=player(h);var b=player(h);a.getInventory().setItem(0,packet.copy());b.getInventory().setItem(0,packet.copy());
        var first=menu(a,0);var second=menu(b,0);
        h.assertTrue(first.claim(a).isEmpty() && !first.claim(a).isEmpty() && second.claim(b).equals("claimed"),"duplicate payout");
        h.assertTrue(CoinPouch.balance(a)==29 && CoinPouch.balance(b)==0 && read(b.getInventory().getItem(0))!=null,"payout total");h.succeed();
    }
    @GameTest(template="empty") public static void componentRoundTripKeepsImmutableGift(GameTestHelper h) {
        var packet=gift(h,64,"阖家平安");var copy=ItemStack.parse(h.getLevel().registryAccess(),packet.save(h.getLevel().registryAccess())).orElseThrow();
        h.assertTrue(read(packet).equals(read(copy)),"saved gift changed");var p=player(h);p.getInventory().setItem(0,copy);
        h.assertTrue(menu(p,0).claim(p).isEmpty() && CoinPouch.balance(p)==64,"restored gift");h.succeed();
    }
    @GameTest(template="empty") public static void claimedLedgerSurvivesSaveAndLoad(GameTestHelper h) {
        var p=player(h);var packet=gift(h,8,"福");p.getInventory().setItem(0,packet);var id=read(packet).id();
        h.assertTrue(menu(p,0).claim(p).isEmpty(),"claim");var ledger=Redemptions.get(p);
        var copy=Redemptions.load(ledger.save(new CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(copy.claimed.contains(id) && !copy.mark(id) && ledger.isDirty(),"ledger round trip or dirty flag");h.succeed();
    }
    @GameTest(template="empty") public static void staleSourceAndClosedWindowCannotSeal(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,30);m.preview(p,29,"福");p.getInventory().setItem(0,p.getInventory().getItem(0).copy());var before=snapshot(p);
        h.assertTrue(!m.seal(p).isEmpty(),"replaced source accepted");unchanged(h,p,before);
        var next=menu(p,0);next.preview(p,29,"福");p.containerMenu=p.inventoryMenu;h.assertTrue(!next.seal(p).isEmpty(),"closed window accepted");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void alteredPacketCannotUseOldPreview(GameTestHelper h) {
        var p=player(h);p.getInventory().setItem(0,gift(h,8,"福"));var m=menu(p,0);
        CustomData.update(DataComponents.CUSTOM_DATA,p.getInventory().getItem(0),root->root.getCompound(DATA).putInt("Amount",64));var before=snapshot(p);
        h.assertTrue(!m.claim(p).isEmpty() && CoinPouch.balance(p)==0,"altered source accepted");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void otherViewerCannotUseWindow(GameTestHelper h) {
        var p=player(h);var other=player(h);var m=blank(p,2,30);m.preview(p,29,"福");var before=snapshot(p);
        h.assertTrue(!m.seal(other).isEmpty() && !m.claim(other).isEmpty(),"foreign viewer accepted");unchanged(h,p,before);h.succeed();
    }
    @GameTest(template="empty") public static void malformedPacketsCannotPay(GameTestHelper h) {
        var p=player(h);for(int amount:new int[]{0,65}) {
            var packet=gift(h,8,"福");CustomData.update(DataComponents.CUSTOM_DATA,packet,root->root.getCompound(DATA).putInt("Amount",amount));
            p.getInventory().setItem(0,packet);h.assertTrue(read(packet)==null && menu(p,0).claim(p).equals("invalid"),"bad amount paid");
        }
        p.getInventory().setItem(0,new ItemStack(FILLED.get()));h.assertTrue(menu(p,0).claim(p).equals("invalid") && CoinPouch.balance(p)==0,"empty tag paid");h.succeed();
    }
    @GameTest(template="empty") public static void nianRewardsHaveUniqueSingleUseIds(GameTestHelper h) {
        var p=player(h);var ids=new HashSet<UUID>();int total=0;
        for(int n=2;n<=8;n++) {var item=nianReward(n);var info=read(item);
            h.assertTrue(info!=null && info.nian() && info.senderId()==null && info.amount()==n && ids.add(info.id()),"Nian reward data");
            p.getInventory().setItem(0,item);h.assertTrue(menu(p,0).claim(p).isEmpty(),"reward claim");total+=n;
            h.assertTrue(p.getInventory().countItem(COIN.get())==n,"reward quantity");p.getInventory().clearContent();
        }
        h.assertTrue(total==35,"reward range");h.succeed();
    }
    @GameTest(template="empty") public static void repeatedSealAndUniqueGifts(GameTestHelper h) {
        var p=player(h);var m=blank(p,2,30);m.preview(p,8,"福");h.assertTrue(m.seal(p).isEmpty(),"seal");var before=snapshot(p);
        h.assertTrue(!m.seal(p).isEmpty() && CoinPouch.balance(p)==22,"repeat seal");unchanged(h,p,before);
        h.assertTrue(!read(gift(h,8,"福")).id().equals(read(gift(h,8,"福")).id()),"same token reused");h.succeed();
    }
    @GameTest(template="empty") public static void networkRoundTripsKeepSessionAndPreview(GameTestHelper h) {
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());var session=UUID.randomUUID();
        try {
            var action=new Action(7,session,PREVIEW,29,"阖家平安");Action.CODEC.encode(buf,action);h.assertTrue(action.equals(Action.CODEC.decode(buf)),"action codec");buf.clear();
            var update=new Update(7,session,1,29,"阖家平安",30,20,"");Update.CODEC.encode(buf,update);h.assertTrue(update.equals(Update.CODEC.decode(buf)),"preview codec");
        } finally {buf.release();}h.succeed();
    }
}
