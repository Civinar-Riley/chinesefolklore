package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.msg;
import static com.civinar.chinesefolklore.KingRitual.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class KingScreen extends AbstractContainerScreen<KingRitual> {
    private static final int WOOD=0xff402322, PAPER=0xfff7e8c4, GOLD=0xffe2b363, INK=0xff352729,
            RED=0xff912f21, JADE=0xff1e554d;
    private Button confirm;
    KingScreen(KingRitual menu,Inventory inv,Component title) {
        super(menu,inv,title); imageWidth=258; imageHeight=202;
    }
    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(msg("king_cancel"),b->onClose()).bounds(leftPos+16,topPos+168,108,20).build());
        confirm=addRenderableWidget(Button.builder(msg("king_confirm"),b->{
            b.active=false; minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);
        }).bounds(leftPos+134,topPos+168,108,20).build());
        confirm.active=false;
    }
    @Override protected void containerTick() { super.containerTick(); confirm.active=menu.data.get(READY)>0; }
    @Override protected void renderBg(GuiGraphics g,float dt,int x,int y) {
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,WOOD);
        g.renderOutline(leftPos+3,topPos+3,imageWidth-6,imageHeight-6,GOLD);
        g.fill(leftPos+8,topPos+28,leftPos+250,topPos+194,PAPER);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
        var d=menu.data; boolean paid=d.get(PAID)==1;
        g.drawString(font,title,16,11,GOLD,false);
        var action=msg(paid?"king_again":"king_first");
        g.drawString(font,action,242-font.width(action),11,PAPER,false);
        if (paid) {
            for (int i=0;i<PRICE.length;i++) {
                var item=new ItemStack(ingredient(i)); int y=33+18*i;
                g.renderItem(item,18,y); g.drawString(font,item.getHoverName(),40,y+4,INK,false);
                g.drawString(font,d.get(i)+" / "+PRICE[i],188,y+4,d.get(i)<PRICE[i]?RED:JADE,false);
            }
            g.drawWordWrap(font,msg("king_price"),18,128,223,INK);
        } else {
            g.renderItem(new ItemStack(CorpseKing.HEAD.get()),18,37);
            g.drawString(font,msg("king_caution"),40,41,RED,false);
            g.fill(18,57,240,58,0xffbd924e);
            g.drawWordWrap(font,msg("king_help"),19,67,222,INK);
            g.drawWordWrap(font,msg("king_loss"),19,108,222,INK);
        }
        var status=d.get(WAIT)>0?msg("king_wait",d.get(WAIT)):paid && d.get(NIGHT)==0?msg("king_night"):
                d.get(READY)==0?msg("king_disabled"):paid?msg("seconds",10):msg("king_free");
        g.drawString(font,status,18,149,d.get(READY)>0?JADE:RED,false);
    }
}
