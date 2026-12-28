package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Commission.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

final class TaoistMenu extends AbstractContainerMenu {
    static final int ELDER=0, CASH=1, GEMS=2, STOCK=3, PRICE=STOCK+Trade.ALL.length;
    static final int JOB=PRICE+Trade.ALL.length, PROGRESS=JOB+2, TRACK=PROGRESS+2, KNOWN=TRACK+1;
    static final int TEMPLE=KNOWN+2, COUNT=TEMPLE+1, PAY=COUNT+1, QUOTE=PAY+1, MESSAGE=QUOTE+1;
    static final int BUY=1000, ACCEPT=10, PIN_JOB=12, CLAIM=14, LEARN=16, DELIVER=100;
    static final int TYPES=MESSAGE+1, MAX_TYPES=16;
    final ContainerData data=new SimpleContainerData(TYPES+MAX_TYPES);
    private final Taoist host;
    private final Player visitor;
    private ReturnRite offer=ReturnRite.NONE;
    private long refreshAt;
    TaoistMenu(int id, Inventory inv) { this(id,inv,null); }
    TaoistMenu(int id, Inventory inv, Taoist host) {
        super(Taoist.MENU.get(),id);
        visitor=inv.player;
        this.host=host;
        addDataSlots(data);
        if (host!=null) inspect();
    }
    @Override public ItemStack quickMoveStack(Player p,int i) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player p) {
        return p==visitor && p.isAlive() && !p.isSpectator() && (host==null ? p.level().isClientSide :
                host.isAlive() && host.level()==p.level() && host.distanceToSqr(p)<=36 && host.getTarget()==null);
    }
    private void inspect() {
        long now=visitor.level().getGameTime();
        refreshAt=now+10;
        data.set(CASH,CoinPouch.balance(visitor));
        data.set(ELDER,host.elder() ? 1 : 0);
        if (!host.elder()) {
            var stock=Trade.ledger(visitor,now);
            data.set(GEMS,visitor.getInventory().countItem(Items.EMERALD));
            for (var row : Trade.ALL) {
                data.set(STOCK+row.ordinal(),row.remaining(stock));
                data.set(PRICE+row.ordinal(),row.price());
            }
            return;
        }
        for (var job : Commission.values()) {
            data.set(JOB+job.ordinal(),job.state(visitor));
            data.set(PROGRESS+job.ordinal(),job.progress(visitor));
        }
        data.set(TRACK,Handbook.knowledge(visitor).getInt(PIN));
        data.set(KNOWN,Swiftness.known(visitor) ? 1 : 0);
        data.set(KNOWN+1,Revelation.known(visitor) ? 1 : 0);
        data.set(TEMPLE,host.atTemple() ? 1 : 0);
        var next=ReturnRite.inspect(visitor,host);
        if (!offer.equals(next)) {
            offer=next;
            data.set(QUOTE,(data.get(QUOTE)+1)%900);
            data.set(COUNT,offer.members().size());
            data.set(PAY,offer.coins());
            var world=(net.minecraft.server.level.ServerLevel)visitor.level();
            for (int i=0;i<offer.members().size();i++) {
                var mob=world.getEntity(offer.members().get(i));
                data.set(TYPES+i,net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getId(mob.getType()));
            }
        }
    }
    @Override public void broadcastChanges() {
        if (host!=null) {
            if (host.getTarget()==null && !host.getNavigation().isDone()) host.getNavigation().stop();
            if (visitor.level().getGameTime()>=refreshAt) inspect();
        }
        super.broadcastChanges();
    }
    static int order(int row,int n) { return BUY+row*256+n-1; }
    private boolean elderAction(int key) {
        if (key==DELIVER+data.get(QUOTE)) return offer.complete(visitor,host);
        if (key<ACCEPT || key>LEARN+1) return false;
        int i=key%2;
        var job=Commission.values()[i];
        return switch (key-i) {
            case ACCEPT -> job.accept(visitor);
            case PIN_JOB -> job.track(visitor);
            case CLAIM -> job.claim(visitor);
            case LEARN -> {
                if (job.state(visitor)!=DONE || (i==0 ? Swiftness.known(visitor) : Revelation.known(visitor))) yield false;
                Handbook.knowledge(visitor).putBoolean(i==0 ? "swift" : "revelation",true);
                yield true;
            }
            default -> false;
        };
    }
    @Override public boolean clickMenuButton(Player p,int key) {
        if (host==null || !stillValid(p) || p.level().isClientSide) return false;
        boolean success;
        if (host.elder()) success=elderAction(key);
        else {
            if (key<BUY || key>=BUY+Trade.ALL.length*256) return false;
            int row=(key-BUY)/256, n=(key-BUY)%256+1;
            success=Trade.ALL[row].buy(p,n,data.get(PRICE+row));
        }
        data.set(MESSAGE,success ? 1 : 2);
        inspect();
        if (success) p.inventoryMenu.broadcastChanges();
        broadcastChanges();
        return success;
    }
}
