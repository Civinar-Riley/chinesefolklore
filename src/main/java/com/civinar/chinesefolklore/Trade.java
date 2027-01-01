package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Stock belongs to the visitor, shared by all temples in the world. */
enum Trade {
    EXCHANGE("emerald", () -> Fuzhou.COIN.get(),4,1,4),
    STICKS("incense", () -> INCENSE.get().asItem(),4,2,16),
    PAPER("paper", () -> Fuzhou.PAPER.get(),4,4,16),
    GRAIN("rice", () -> RICE.get(),6,6,16),
    MINERAL("cinnabar", () -> CINNABAR.get(),2,8,12),
    INK("ink", () -> Fuzhou.INK.get(),2,10,12),
    SEALS("seal", () -> Fuzhou.SEAL.get(),2,16,8),
    BLASTS("blast", () -> Fuzhou.BLAST.get(),2,16,8),
    REVEAL(Pattern.REVEAL), WARD(Pattern.WARD), SWIFT(Pattern.SWIFT),
    CLEANSE(Pattern.CLEANSE), GUARD(Pattern.GUARD), THUNDER(Pattern.THUNDER);

    static final Trade[] ALL = values();
    private final Pattern pattern;
    private final String key;
    final Supplier<? extends Item> output;
    final int count, base;
    private final int daily;
    private ModConfigSpec.IntValue limit;
    Trade(String key, Supplier<? extends Item> output, int count, int base, int daily) {
        this.pattern=null;
        this.key=key; this.output=output; this.count=count; this.base=base; this.daily=daily;
    }
    Trade(Pattern pattern) {
        this.pattern=pattern;
        key=pattern.key+"Scroll";
        output=pattern.scroll;
        count=1;
        base=pattern==Pattern.THUNDER ? 96 : 32;
        daily=pattern==Pattern.THUNDER ? 1 : 4;
    }
    boolean soldByElder() { return pattern!=null; }
    boolean unlocked(Player p) {
        return this!=THUNDER || Commission.PROCESSION.state(p)==Commission.DONE;
    }
    static void configure(ModConfigSpec.Builder builder) {
        for (var row : ALL) row.limit=builder.defineInRange("dailyStock."+row.key,row.daily,0,256);
    }
    static int unit(int base, double rate) { return Math.max(1,(int)Math.round(base*rate)); }
    int price() { return this == EXCHANGE ? 1 : unit(base,TRADE_RATE.get()); }
    static int total(int price, int count, boolean official) {
        int subtotal = price * count;
        return official ? subtotal - subtotal / 10 : subtotal;
    }
    static int affordable(int price, int stock, int funds, boolean official) {
        if (price <= 0) return 0;
        int lo = 0, hi = stock;
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (total(price, mid, official) <= funds) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }
    static CompoundTag ledger(Player p, long time) {
        var data=Handbook.knowledge(p);
        long day = time / 24000;
        var book=data.getCompound("trade");
        if (!book.contains("day") || day > book.getLong("day")) {
            book=new CompoundTag();
            book.putLong("day",day);
            data.put("trade",book);
        }
        return book;
    }
    int remaining(CompoundTag stock) { return Math.max(0,limit.get()-stock.getInt(key)); }
    static boolean take(Player p, Item item, int n) {
        var inv=p.getInventory();
        if (n<=0 || inv.countItem(item)<n) return false;
        for (int i=0; n>0 && i<inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) n-=inv.removeItem(i,n).getCount();
        }
        return n==0;
    }
    static boolean room(Player p, Item item, int total) {
        return freeSlots(p)>=slotsNeeded(p,item,total);
    }
    static int freeSlots(Player p) {
        return (int)p.getInventory().items.stream().filter(ItemStack::isEmpty).count();
    }
    // take() consumes the main inventory in slot order, before armor or the off hand.
    static int freedBy(Player p, Item item, int count) {
        int freed=0;
        for (var stack:p.getInventory().items) {
            if (!stack.is(item)) continue;
            count-=stack.getCount();
            if (count>=0) freed++;
            if (count<=0) break;
        }
        return freed;
    }
    static int slotsNeeded(Player p, Item item, int total) {
        var sample=new ItemStack(item);
        for (var s : p.getInventory().items) {
            if (ItemStack.isSameItemSameComponents(s,sample)) total-=s.getMaxStackSize()-s.getCount();
            if (total<=0) return 0;
        }
        return Math.ceilDiv(total,sample.getMaxStackSize());
    }
    boolean buy(Player p, int n, int quoted) {
        if (p.level().isClientSide || !p.isAlive() || p.isSpectator() || n<1 || n>256 || quoted!=price()) return false;
        var stock=ledger(p,p.level().getGameTime());
        if (!unlocked(p) || n>remaining(stock) || !room(p,output.get(),count*n)) return false;
        if (this == EXCHANGE ? !take(p,Items.EMERALD,n) : !CoinPouch.pay(p,total(quoted,n,Garments.OFFICIAL.full(p)))) return false;
        stock.putInt(key,stock.getInt(key)+n);
        give(p,output.get(),count*n);
        if (this!=EXCHANGE && !soldByElder() && p instanceof ServerPlayer server) {
            var advancement=server.getServer().getAdvancements().get(id("taoist_friend"));
            if (advancement!=null) server.getAdvancements().award(advancement,"trade");
        }
        return true;
    }
    static void give(Player p, Item item, int n) {
        var stack=new ItemStack(item);
        while (n>0) {
            int part=Math.min(n,stack.getMaxStackSize());
            p.getInventory().placeItemBackInInventory(stack.copyWithCount(part));
            n-=part;
        }
    }
}
