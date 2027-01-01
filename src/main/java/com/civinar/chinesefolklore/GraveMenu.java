package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Every action is revalidated against the saved natural site and the clicked block. */
final class GraveMenu extends AbstractContainerMenu {
    static final Supplier<MenuType<GraveMenu>> TYPE=Fuzhou.MENUS.register("grave_inquiry",()->new MenuType<>(GraveMenu::new,FeatureFlags.DEFAULT_FLAGS));
    static final int EVENT=0,VARIANT=1,CLUES=2,ROUTE=3,DONE=4,NIGHT=5,PEACEFUL=6,ROLE=7,CONFIRM=8,CAN_PAY=9,CHAMBER=10,CAN_HINT=11;
    final ContainerData data=new SimpleContainerData(12);
    final Player visitor;final GraveSites.Site site;final BlockPos source;final ServerLevel world;
    private long warnedUntil;
    static void register() {}
    static void open(ServerPlayer p,GraveSites.Site s,BlockPos source) {p.openMenu(new SimpleMenuProvider((id,inv,who)->new GraveMenu(id,inv,s,source),GraveSites.text("title")));}
    GraveMenu(int id,Inventory inv) {this(id,inv,null,null);}
    GraveMenu(int id,Inventory inv,GraveSites.Site site,BlockPos source) {
        super(TYPE.get(),id);visitor=inv.player;this.site=site;this.source=source;world=site==null?null:(ServerLevel)visitor.level();addDataSlots(data);refresh();
    }
    void refresh() {
        if(world==null)return;
        data.set(EVENT,site.event);data.set(VARIANT,site.variant);data.set(CLUES,site.clues);data.set(ROUTE,site.route);data.set(DONE,site.done?1:0);
        data.set(NIGHT,GraveSites.night(world)?1:0);data.set(PEACEFUL,world.getDifficulty()==Difficulty.PEACEFUL?1:0);
        data.set(ROLE,world.getBlockState(source).is(Gravestone.STONE.get())?1:site.chamber && source.getY()>site.altar.getY()+3?0:2);data.set(CONFIRM,warnedUntil>world.getGameTime()?1:0);
        data.set(CAN_PAY,GraveSites.canPay(visitor,site)?1:0);data.set(CHAMBER,site.chamber?1:0);
        data.set(CAN_HINT,visitor.getMainHandItem().is(GraveRelics.SLIPS.get()) || visitor.getOffhandItem().is(GraveRelics.SLIPS.get())?1:0);
    }
    @Override public boolean stillValid(Player p) {return p==visitor && (world==null?p.level().isClientSide:GraveSites.permitted(world,p,source,site) && GraveSites.relevant(world.getBlockState(source)));}
    @Override public ItemStack quickMoveStack(Player p,int slot) {return ItemStack.EMPTY;}
    @Override public void broadcastChanges() {if(world!=null)refresh();super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player p,int action) {
        if(world==null || !stillValid(p))return false;
        var book=GraveSites.get(world);
        if(site.done) {p.displayClientMessage(GraveSites.text(site.route==1?"rested":"breached"),false);return false;}
        if(action==0 || action==1) {
            if(data.get(ROLE)!=(action==0?1:2))return false;
            book.investigate(p,site,action==0?1:2);refresh();return true;
        }
        if(action==2) {
            if(!p.getMainHandItem().is(GraveRelics.SLIPS.get()) && !p.getOffhandItem().is(GraveRelics.SLIPS.get()))return false;
            return GraveRelics.hint(world,p,site);
        }
        if(site.route!=0)return false;
        if(action>=10 && action<=12) {
            if(data.get(ROLE)!=2)return false;
            if(site.event!=2 && action-10!=site.variant) {p.displayClientMessage(GraveSites.text("wrong_offering"),false);return false;}
            boolean ok=book.start(world,p,site,false);if(ok)p.closeContainer();return ok;
        }
        if(action==20) {warnedUntil=world.getGameTime()+140;p.displayClientMessage(GraveSites.text("warning_"+site.event),false);refresh();return true;}
        if(action==21 && warnedUntil>world.getGameTime()) {warnedUntil=0;boolean ok=book.start(world,p,site,true);if(ok)p.closeContainer();return ok;}
        return false;
    }
}
