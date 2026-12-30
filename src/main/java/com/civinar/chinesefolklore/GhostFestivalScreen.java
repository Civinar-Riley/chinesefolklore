package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.GhostFestival.text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class GhostFestivalScreen extends AbstractContainerScreen<GhostMenu> {
    private Button accept,cancel;
    GhostFestivalScreen(GhostMenu m,Inventory inv,Component title) {super(m,inv,title);imageWidth=320;imageHeight=284;}
    @Override protected void init() {
        super.init();accept=addRenderableWidget(Button.builder(text("confirm"),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,menu.data.get(8)==2?2:0)).bounds(leftPos+166,topPos+250,138,20).build());
        cancel=addRenderableWidget(Button.builder(text("close"),b->{if(menu.data.get(8)==1 && menu.data.get(12)==1)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,1);onClose();}).bounds(leftPos+16,topPos+250,138,20).build());
    }
    @Override protected void containerTick() {
        super.containerTick();int phase=menu.data.get(8);accept.active=menu.data.get(13)>0;accept.setMessage(text(phase==0?"confirm":phase==1?"join":"repose"));
        cancel.setMessage(text(phase==1 && menu.data.get(12)==1?"cancel":"close"));
    }
    @Override protected void renderBg(GuiGraphics g,float dt,int mx,int my) {
        g.fill(leftPos,topPos,leftPos+320,topPos+284,0xff253d49);g.renderOutline(leftPos+3,topPos+3,314,278,0xffcbb584);g.fill(leftPos+9,topPos+29,leftPos+311,topPos+241,0xffeee9d9);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
        g.drawString(font,title,16,11,0xffeee2b9,false);var d=menu.data;int phase=d.get(8);
        if(phase==0) {
            g.drawString(font,text("required"),18,36,0xff385968,false);String[] names={"papers","rice","white","candles","plate","pond","lamps","night"};int[] needs={8,2,2,2,1,1,3,1};
            for(int i=0;i<8;i++) {g.drawString(font,text(names[i]),20,53+i*15,0xff353c3b,false);g.drawString(font,d.get(i)+" / "+needs[i],263,53+i*15,d.get(i)>=needs[i]?0xff236453:0xffa73d2e,false);}
            g.drawWordWrap(font,text("suggested"),19,179,281,0xff385968);g.drawWordWrap(font,text("payment"),19,215,281,0xff353c3b);
        } else {
            g.drawString(font,text(phase==1?"preparing":"running",d.get(10),d.get(9)),19,42,0xff385968,false);
            g.drawWordWrap(font,text(d.get(11)==1?"registered":"voluntary"),19,67,281,0xff353c3b);
            if(phase==2)g.drawWordWrap(font,text("progress",d.get(14),d.get(15),d.get(16),d.get(9)),19,100,281,0xff385968);
            g.drawWordWrap(font,text("objective"),19,135,281,0xff353c3b);g.drawWordWrap(font,text("suggested"),19,174,281,0xff385968);g.drawWordWrap(font,text("reward"),19,214,281,0xff353c3b);
        }
    }
}
