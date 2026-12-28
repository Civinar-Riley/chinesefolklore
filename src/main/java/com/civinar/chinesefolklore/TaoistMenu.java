package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Commission.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

final class TaoistMenu extends AbstractContainerMenu {
    static final int ELDER=0, CASH=1, GEMS=2, STOCK=3, PRICE=STOCK+Trade.ALL.length;
    static final int JOB=PRICE+Trade.ALL.length, PROGRESS=JOB+2, TRACK=PROGRESS+2, KNOWN=TRACK+1;
    static final int TEMPLE=KNOWN+4, COUNT=TEMPLE+1, PAY=COUNT+1, QUOTE=PAY+1, MESSAGE=QUOTE+1;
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
        var stock=Trade.ledger(visitor,now);
        for (var row : Trade.ALL) {
            if (row.soldByElder()!=host.elder()) continue;
            data.set(STOCK+row.ordinal(),row.remaining(stock));
            data.set(PRICE+row.ordinal(),row.price());
        }
        if (!host.elder()) {
            data.set(GEMS,visitor.getInventory().countItem(Items.EMERALD));
            return;
        }
        for (var job : Commission.values()) {
            data.set(JOB+job.ordinal(),job.state(visitor));
            data.set(PROGRESS+job.ordinal(),job.progress(visitor));
        }
        data.set(TRACK,Handbook.knowledge(visitor).getInt(PIN));
        for (int i=0;i<LESSONS.length;i++) data.set(KNOWN+i,LESSONS[i].known(visitor) ? 1 : 0);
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
    static final Pattern[] LESSONS={Pattern.SWIFT,Pattern.REVEAL,Pattern.CLEANSE,Pattern.GUARD};
    private boolean elderAction(int key) {
        if (key==DELIVER+data.get(QUOTE)) return offer.complete(visitor,host);
        if (key<ACCEPT || key>=LEARN+LESSONS.length) return false;
        int i=key%2;
        var job=Commission.values()[i];
        return switch (key-i) {
            case ACCEPT -> job.accept(visitor);
            case PIN_JOB -> job.track(visitor);
            case CLAIM -> job.claim(visitor);
            case LEARN, LEARN+2 -> {
                var lesson=LESSONS[key-LEARN];
                if (job.state(visitor)!=DONE || lesson.known(visitor)) yield false;
                Handbook.knowledge(visitor).putBoolean(lesson.key,true);
                yield true;
            }
            default -> false;
        };
    }
    @Override public boolean clickMenuButton(Player p,int key) {
        if (host==null || !stillValid(p) || p.level().isClientSide) return false;
        boolean success;
        if (key>=BUY && key<BUY+Trade.ALL.length*256) {
            int row=(key-BUY)/256, n=(key-BUY)%256+1;
            var trade=Trade.ALL[row];
            if (trade.soldByElder()!=host.elder()) return false;
            success=trade.buy(p,n,data.get(PRICE+row));
        } else success=host.elder() && elderAction(key);
        data.set(MESSAGE,success ? 1 : 2);
        inspect();
        if (success) p.inventoryMenu.broadcastChanges();
        broadcastChanges();
        return success;
    }
}
