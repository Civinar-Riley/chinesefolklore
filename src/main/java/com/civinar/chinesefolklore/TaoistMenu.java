package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.Commission.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

final class TaoistMenu extends AbstractContainerMenu {
    static final int ELDER=0, CASH=1, GEMS=2, STOCK=3, PRICE=STOCK+Trade.ALL.length;
    static final int JOB=PRICE+Trade.ALL.length, PROGRESS=JOB+ALL.length, TRACK=PROGRESS+ALL.length, KNOWN=TRACK+1;
    static final int TEMPLE=KNOWN+4, COUNT=TEMPLE+1, PAY=COUNT+1, QUOTE=PAY+1, MESSAGE=QUOTE+1;
    static final int BUY=1000, ACCEPT=10, PIN_JOB=ACCEPT+ALL.length, CLAIM=PIN_JOB+ALL.length, LEARN=CLAIM+ALL.length, DELIVER=100;
    static final int DISCOUNT=MESSAGE+1, TYPES=DISCOUNT+1, MAX_TYPES=16;
    static final int MEMENTOS=TYPES+MAX_TYPES,GRAVE_LAMP=700,GRAVE_SLIPS=701,GRAVE_CLUE=702;
    final ContainerData data=new SimpleContainerData(MEMENTOS+1);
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
        data.set(DISCOUNT,Garments.OFFICIAL.full(visitor) ? 1 : 0);
        data.set(ELDER,host.elder() ? 1 : 0);
        data.set(MEMENTOS,GraveRelics.collectionCount(visitor));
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
        for (var job : ALL) {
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
    // Echo the displayed total with the row and quantity. The 256-unit cap fits in eight bits.
    static int order(int row,int n,int total) { return BUY+(total*Trade.ALL.length+row)*256+n-1; }
    static final Commission[] TEACHERS={CINNABAR_RUN,PROCESSION};
    static final Pattern[] LESSONS={Pattern.SWIFT,Pattern.REVEAL,Pattern.CLEANSE,Pattern.GUARD};
    private boolean elderAction(int key) {
        if(key==GRAVE_LAMP || key==GRAVE_SLIPS)return GraveRelics.exchange(visitor,key==GRAVE_LAMP);
        if(key==GRAVE_CLUE)return visitor instanceof net.minecraft.server.level.ServerPlayer sp && GraveClues.request(sp);
        if (key==DELIVER+data.get(QUOTE)) return offer.complete(visitor,host);
        if (key<ACCEPT || key>=LEARN+LESSONS.length) return false;
        if (key<PIN_JOB) return ALL[key-ACCEPT].accept(visitor);
        if (key<CLAIM) return ALL[key-PIN_JOB].track(visitor);
        if (key<LEARN) return ALL[key-CLAIM].claim(visitor);
        int index=key-LEARN;
        var lesson=LESSONS[index];
        if (TEACHERS[index%TEACHERS.length].state(visitor)!=DONE || lesson.known(visitor)) return false;
        Handbook.knowledge(visitor).putBoolean(lesson.key,true);
        return true;
    }
    @Override public boolean clickMenuButton(Player p,int key) {
        if (host==null || !stillValid(p) || p.level().isClientSide) return false;
        boolean success;
        if (key>=BUY) {
            int order=(key-BUY)/256, n=(key-BUY)%256+1;
            int row=order%Trade.ALL.length, shown=order/Trade.ALL.length;
            var trade=Trade.ALL[row];
            if (trade.soldByElder()!=host.elder()) return false;
            int price=data.get(PRICE+row);
            boolean discount=trade!=Trade.EXCHANGE && Garments.OFFICIAL.full(p);
            success=shown==Trade.total(price,n,discount) && trade.buy(p,n,price);
        } else success=host.elder() && elderAction(key);
        data.set(MESSAGE,success ? 1 : 2);
        inspect();
        if (success) p.inventoryMenu.broadcastChanges();
        broadcastChanges();
        return success;
    }
}
