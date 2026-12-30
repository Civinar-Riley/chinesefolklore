package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.SpringFestival.text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class SpringFestivalScreen extends AbstractContainerScreen<SpringMenu> {
    private Button accept,cancel;
    SpringFestivalScreen(SpringMenu m,Inventory inv,Component title) {super(m,inv,title);imageWidth=304;imageHeight=260;}
    @Override protected void init() {
        super.init();accept=addRenderableWidget(Button.builder(text("confirm"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0)).bounds(leftPos+156,topPos+225,132,20).build());
        cancel=addRenderableWidget(Button.builder(text("close"),b->{if(menu.data.get(8)==1 && menu.data.get(12)==1)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1);onClose();}).bounds(leftPos+16,topPos+225,132,20).build());
    }
    @Override protected void containerTick() {
        super.containerTick();accept.active=menu.data.get(7)>0;accept.setMessage(text(menu.data.get(8)==0?"confirm":"join"));
        cancel.setMessage(text(menu.data.get(8)==1 && menu.data.get(12)==1?"cancel":"close"));
    }
    @Override protected void renderBg(GuiGraphics g,float dt,int mx,int my) {
        g.fill(leftPos,topPos,leftPos+304,topPos+260,0xff482626);g.renderOutline(leftPos+3,topPos+3,298,254,0xffdcaf65);
        g.fill(leftPos+9,topPos+29,leftPos+295,topPos+216,0xfff4e9cf);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
        g.drawString(font,title,16,11,0xffefc775,false);var d=menu.data;int phase=d.get(8);
        if(phase==0) {
            g.drawString(font,text("required"),18,36,0xff87372e,false);
            String[] names={"dumplings","dinner","upper","lower","header","lamps","night"};int[] needs={4,2,1,1,1,4,1};
            for(int i=0;i<names.length;i++) {g.drawString(font,text(names[i]),20,53+i*14,0xff3b3530,false);g.drawString(font,d.get(i)+" / "+needs[i],244,53+i*14,d.get(i)>=needs[i]?0xff236453:0xffa73d2e,false);}
            g.drawWordWrap(font,text("opening_spent"),19,156,265,0xff87372e);g.drawWordWrap(font,text("status"+d.get(13)),19,185,265,0xff3b3530);
        } else {
            g.drawString(font,text(phase==1?"preparing":"fighting",d.get(10),d.get(9)),19,41,0xff87372e,false);
            g.drawWordWrap(font,text(d.get(11)==1?"registered":"voluntary"),19,66,265,0xff3b3530);
            g.drawWordWrap(font,text("victory"),19,100,265,0xff3b3530);
            g.drawWordWrap(font,text("recommend"),19,144,265,0xff87372e);
            g.drawWordWrap(font,text("safe"),19,185,265,0xff3b3530);
        }
    }
}
