package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.GhostFestival.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

final class GhostMenu extends AbstractContainerMenu {
    static final Supplier<MenuType<GhostMenu>> MENU=Fuzhou.MENUS.register("ghost_festival",()->new MenuType<>(GhostMenu::new,FeatureFlags.DEFAULT_FLAGS));
    final ContainerData data=new SimpleContainerData(17);
    final BlockPos site;private final Player viewer;
    static void register() {}
    static void open(ServerPlayer p,BlockPos site) {p.openMenu(new SimpleMenuProvider((id,inv,who)->new GhostMenu(id,inv,site),text("title")));}
    GhostMenu(int id,Inventory inv) {this(id,inv,null);}
    GhostMenu(int id,Inventory inv,BlockPos site) {super(MENU.get(),id);this.site=site;viewer=inv.player;addDataSlots(data);if(site!=null)refresh();}
    @Override public boolean stillValid(Player p) {return viewer==p && (site==null || p.level() instanceof ServerLevel w && SpringFestival.eligible(w,p,site,32) && SpringFestival.table(w,site));}
    @Override public ItemStack quickMoveStack(Player p,int slot) {return ItemStack.EMPTY;}
    void refresh() {
        if(!(viewer.level() instanceof ServerLevel w) || site==null)return;var book=get(w);var f=book.active.get(site);int phase=f==null?0:f.started?2:1;data.set(8,phase);
        if(phase==0) {
            var l=inspect(w,site,viewer);int[] counts={l.papers(),l.rice(),l.white(),l.candles(),l.plates(),l.pond().isEmpty()?0:1,l.lanterns(),l.night()?1:0};
            for(int i=0;i<counts.length;i++)data.set(i,counts[i]);
            data.set(13,l.ready() && book.ticket(viewer,site,w.getGameTime()) && ChineseFolklore.GHOST_ENABLED.get() && !SpringFestival.get(w).active.containsKey(site) && w.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL?1:0);
        } else {
            data.set(9,(int)Math.max(0,(f.due-w.getGameTime()+19)/20));data.set(10,f.members.size());data.set(11,f.members.contains(viewer.getUUID())?1:0);data.set(12,f.host.equals(viewer.getUUID())?1:0);
            data.set(13,(phase==1?!f.members.contains(viewer.getUUID()):f.accepts(viewer) && site.closerToCenterThan(viewer.position(),8))?1:0);data.set(14,f.rested);data.set(15,f.live());data.set(16,f.remaining());
        }
    }
    @Override public void broadcastChanges() {if(site!=null && viewer.level().getGameTime()%20==0)refresh();super.broadcastChanges();}
    @Override public boolean clickMenuButton(Player p,int action) {
        if(site==null || !stillValid(p) || !(p.level() instanceof ServerLevel w))return false;var book=get(w);var f=book.active.get(site);boolean result=false;
        if(action==0)result=f==null?book.begin(w,site,p):book.join(w,f,p);
        else if(action==1 && f!=null && !f.started && f.host.equals(p.getUUID())) {book.finish(w,f,"cancelled",false);result=true;}
        else if(action==2 && f!=null && f.started && f.accepts(p) && p instanceof ServerPlayer server && site.closerToCenterThan(p.position(),8)) {
            server.openMenu(new SimpleMenuProvider((id,inv,who)->{var menu=new RitualMenu(id,inv,site);menu.clickMenuButton(who,7);return menu;},text("repose")));return true;
        }
        refresh();broadcastChanges();return result;
    }
}
