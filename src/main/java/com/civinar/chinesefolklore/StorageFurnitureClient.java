package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.StorageFurniture.text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class StorageFurnitureClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) {e.register(StorageFurniture.MEDICINE_MENU.get(),MedicineScreen::new);}
    static final class MedicineScreen extends AbstractContainerScreen<MedicineMenu> {
        private static final int GOLD=0xffedcd8c,CREAM=0xffead9b9,FAINT=0xffb09c7b;
        boolean assigning;
        MedicineScreen(MedicineMenu m,Inventory inv,Component title) {super(m,inv,title);imageWidth=368;imageHeight=298;}
        @Override protected void init() {
            super.init();addRenderableWidget(Button.builder(text(assigning?"finish":"assign"),b->{assigning=!assigning;b.setMessage(text(assigning?"finish":"assign"));}).bounds(leftPos+262,topPos+9,96,20).build());
        }
        @Override public void render(GuiGraphics g,int x,int y,float dt) {
            super.render(g,x,y,dt);renderTooltip(g,x,y);
            if(hoveredSlot!=null && hoveredSlot.index<36) {
                int i=hoveredSlot.index;ItemStack actual=menu.contents.getItem(i),filter=menu.filters.getItem(i);
                if(assigning)g.renderTooltip(font,text("sample_hint"),x,y);
                else if(actual.isEmpty() && !filter.isEmpty())g.renderTooltip(font,text("reserved",filter.getHoverName()),x,y);
            }
        }
        @Override public boolean mouseClicked(double x,double y,int button) {
            if(assigning && button==0)for(int i=0;i<36;i++) {
                var s=menu.slots.get(i);int cx=leftPos+s.x-4,cy=topPos+s.y-3;
                if(x>=cx && x<cx+56 && y>=cy && y<cy+24) {minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i);return true;}
            }
            return super.mouseClicked(x,y,button);
        }
        @Override protected void renderBg(GuiGraphics g,float dt,int x,int y) {
            int a=leftPos,b=topPos;g.fill(a,b,a+imageWidth,b+imageHeight,0xff211a17);
            g.fillGradient(a+3,b+3,a+imageWidth-3,b+imageHeight-3,0xff563d2c,0xff30251f);
            g.renderOutline(a+2,b+2,imageWidth-4,imageHeight-4,0xff9a7043);
            for(int i=0;i<36;i++) {
                var s=menu.slots.get(i);int cx=a+s.x-4,cy=b+s.y-3;boolean assigned=!menu.filters.getItem(i).isEmpty();
                g.fill(cx,cy,cx+56,cy+24,assigned?0xff9c7a49:0xff765338);g.fillGradient(cx+1,cy+1,cx+55,cy+23,0xff473023,0xff35251d);
                g.fill(cx+3,cy+2,cx+21,cy+21,0xff241d18);
                g.fill(cx+37,cy+21,cx+47,cy+23,assigned?GOLD:0xffaf8656);
                if(assigned && menu.contents.getItem(i).isEmpty()) {
                    g.renderItem(menu.filters.getItem(i),a+s.x,b+s.y);g.fill(a+s.x,b+s.y,a+s.x+16,b+s.y+16,0x993d2b21);
                }
            }
            for(int i=36;i<72;i++) {var s=menu.slots.get(i);int sx=a+s.x,sy=b+s.y;g.fill(sx-1,sy-1,sx+17,sy+17,0xff94704e);g.fill(sx,sy,sx+16,sy+16,0xff2c241e);}
            g.fill(a+10,b+198,a+358,b+199,0xff9a7043);
        }
        @Override protected void renderLabels(GuiGraphics g,int x,int y) {
            g.drawString(font,title,11,13,GOLD,false);g.drawString(font,text(assigning?"assign_hint":"normal_hint"),11,28,FAINT,false);
            g.drawString(font,playerInventoryTitle,103,204,CREAM,false);
            for(int i=0;i<36;i++) {
                var s=menu.slots.get(i);var item=menu.contents.getItem(i);var sample=item.isEmpty()?menu.filters.getItem(i):item;
                String name=sample.isEmpty()?text("unassigned").getString():sample.getHoverName().getString();
                if(font.width(name)>29)name=font.plainSubstrByWidth(name,23)+"…";
                g.drawString(font,name,s.x+20,s.y+1,sample.isEmpty()?FAINT:CREAM,false);
                g.drawString(font,"×"+item.getCount(),s.x+20,s.y+11,item.isEmpty()?FAINT:GOLD,false);
            }
        }
    }
}
