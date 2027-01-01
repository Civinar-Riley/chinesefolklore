package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.GraveMenu.*;
import static com.civinar.chinesefolklore.GraveSites.text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

final class GraveScreen extends AbstractContainerScreen<GraveMenu> {
    private Button read,scene,peace0,peace1,peace2,breach,hint;
    GraveScreen(GraveMenu m,Inventory inv,Component title) {super(m,inv,title);imageWidth=302;imageHeight=256;}
    private Button button(int x,int y,int w,String key,int action) {
        return addRenderableWidget(Button.builder(text(key),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,action)).bounds(leftPos+x,topPos+y,w,20).build());
    }
    @Override protected void init() {
        super.init();read=button(14,112,133,"read",0);scene=button(155,112,133,"inspect",1);
        peace0=button(14,159,86,"offer0",10);peace1=button(108,159,86,"offer1",11);peace2=button(202,159,86,"offer2",12);
        breach=button(14,207,178,"breach",20);hint=button(200,207,88,"ask",2);
    }
    @Override protected void containerTick() {
        super.containerTick();var d=menu.data;boolean done=d.get(DONE)>0,busy=d.get(ROUTE)>0;
        read.active=!done && d.get(ROLE)==1;scene.active=!done && d.get(ROLE)==2;
        boolean can=!done && !busy && d.get(NIGHT)>0 && d.get(CLUES)==3 && d.get(ROLE)==2 && d.get(CAN_PAY)>0;
        peace0.active=can;peace1.active=can;peace2.active=can;
        peace0.setMessage(text(d.get(EVENT)==2?"repair":"offer0"));peace1.visible=peace2.visible=d.get(EVENT)!=2;
        breach.active=!done && !busy && d.get(NIGHT)>0 && d.get(PEACEFUL)==0 && d.get(ROLE)==2;
        boolean confirm=d.get(CONFIRM)>0;breach.setMessage(text(confirm?"confirm_breach":"breach"));
        hint.active=!done && d.get(CAN_HINT)>0;
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button==0 && breach.isMouseOver(x,y) && breach.active) {minecraft.gameMode.handleInventoryButtonClick(menu.containerId,menu.data.get(CONFIRM)>0?21:20);return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override protected void renderBg(GuiGraphics g,float dt,int x,int y) {
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff203f3a);g.renderOutline(leftPos+3,topPos+3,imageWidth-6,imageHeight-6,0xffc1a977);
        g.fill(leftPos+9,topPos+29,leftPos+imageWidth-9,topPos+imageHeight-9,0xffeee2c4);
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {
        var d=menu.data;int type=d.get(EVENT),variant=d.get(VARIANT);boolean done=d.get(DONE)>0;
        g.drawString(font,title,14,12,0xfff0d9a2,false);g.drawString(font,text("encounter_"+type),14,39,0xff304f49,false);
        if(d.get(CHAMBER)>0)g.drawString(font,text("crypt"),210,39,0xff855631,false);
        g.drawWordWrap(font,text(done?(d.get(ROUTE)==1?"rested":"breached"):(d.get(CLUES)&1)>0?"epitaph_"+type+"_"+variant:"unread"),14,57,272,0xff443b30);
        g.drawWordWrap(font,text((d.get(CLUES)&2)>0?"scene_"+type+"_"+variant:"unseen"),14,83,272,0xff5e5748);
        g.drawWordWrap(font,text(d.get(NIGHT)==0?"day":"cost"),14,140,272,0xff795235);
        if(d.get(NIGHT)>0) {
            Component cost=type==2?text("seal_cost"):text("offering_cost");g.drawWordWrap(font,cost,14,185,272,0xff674d32);
        }
        g.drawString(font,text(done?"once_done":"once"),14,237,0xff695c43,false);
    }
    @Override public void render(GuiGraphics g,int x,int y,float dt) {super.render(g,x,y,dt);renderTooltip(g,x,y);}
    @EventBusSubscriber(modid=ChineseFolklore.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) {e.register(GraveMenu.TYPE.get(),GraveScreen::new);}
    }
}
