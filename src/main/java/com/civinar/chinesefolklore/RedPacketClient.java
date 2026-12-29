package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.RedPacket.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class RedPacketClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) {e.register(MENU.get(),EnvelopeScreen::new);}

    static final class EnvelopeScreen extends AbstractContainerScreen<Menu> {
        EditBox coins,greeting;Button primary,back;
        private String draftAmount="8",draftGreeting=label("default_greeting").getString();
        private int seenRevision;private boolean waiting;
        EnvelopeScreen(Menu menu,Inventory inv,Component title) {super(menu,inv,title);imageWidth=350;imageHeight=286;}
        private int amount() {try{return Integer.parseInt(coins.getValue());}catch(NumberFormatException e){return 0;}}
        private void send(int action,int amount,String greeting) {
            waiting=true;primary.active=false;back.active=false;
            PacketDistributor.sendToServer(new Action(menu.containerId,menu.session,action,amount,greeting));
        }
        @Override protected void init() {
            super.init();seenRevision=menu.revision;
            if(menu.mode==0) {
                coins=addRenderableWidget(new EditBox(font,leftPos+204,topPos+79,124,20,label("coins_input")));
                coins.setMaxLength(2);coins.setFilter(s->s.matches("[0-9]*"));coins.setValue(draftAmount);
                greeting=addRenderableWidget(new EditBox(font,leftPos+22,topPos+137,306,20,label("greeting_input")));
                greeting.setMaxLength(80);greeting.setFilter(s->s.codePointCount(0,s.length())<=20);greeting.setValue(draftGreeting);
                coins.setResponder(s->refresh());greeting.setResponder(s->refresh());setInitialFocus(coins);
                back=addRenderableWidget(Button.builder(label("cancel"),b->onClose()).bounds(leftPos+22,topPos+256,146,20).build());
                primary=addRenderableWidget(Button.builder(label("preview"),b->{
                    draftAmount=coins.getValue();draftGreeting=greeting.getValue();send(PREVIEW,amount(),draftGreeting);
                }).bounds(leftPos+182,topPos+256,146,20).build());
            } else {
                back=addRenderableWidget(Button.builder(label(menu.mode==1?"edit":"close"),b->{
                    if(menu.mode==1)send(BACK,0,"");else onClose();
                }).bounds(leftPos+22,topPos+256,146,20).build());
                primary=addRenderableWidget(Button.builder(label(menu.mode==1?"seal":"claim",menu.amount),b->
                        send(menu.mode==1?SEAL:CLAIM,menu.amount,menu.greeting)).bounds(leftPos+182,topPos+256,146,20).build());
            }
            refresh();
        }
        private void refresh() {
            if(primary==null)return;
            if(menu.mode==0)primary.active=!waiting && amount()>=1 && amount()<=64 && validGreeting(greeting.getValue());
            else primary.active=!waiting && !java.util.Set.of("own","claimed","invalid","changed").contains(menu.error) && (menu.mode==1 || menu.info!=null);
        }
        @Override protected void containerTick() {
            super.containerTick();if(seenRevision!=menu.revision) {waiting=false;rebuildWidgets();}
        }
        private void envelope(GuiGraphics g,int x,int y) {
            g.fill(x-1,y-1,x+80,y+105,0xffcc9b4e);g.fill(x,y,x+79,y+104,0xffa72330);
            g.fill(x+5,y+5,x+74,y+99,0xffbc303b);
            for(int n=0;n<30;n++) {g.fill(x+6+n,y+8+n/2,x+7+n,y+9+n/2,0xffe8bc6b);g.fill(x+72-n,y+8+n/2,x+73-n,y+9+n/2,0xffe8bc6b);}
            for(int n=-19;n<=19;n++) {int w=19-Math.abs(n);g.fill(x+39-w,y+57+n,x+40+w,y+58+n,0xffe7b85f);}
            g.drawCenteredString(font,label("fu"),x+39,y+53,0xff8a2028);
            g.fill(x+7,y+92,x+72,y+94,0xffd49a4e);
        }
        @Override protected void renderBg(GuiGraphics g,float tick,int mx,int my) {
            int x=leftPos,y=topPos;g.fill(x-2,y-2,x+imageWidth+2,y+imageHeight+2,0xff6c2428);g.fill(x,y,x+imageWidth,y+imageHeight,0xfff0e3c9);
            g.fill(x+7,y+7,x+imageWidth-7,y+62,0xff96232e);g.fill(x+11,y+11,x+imageWidth-11,y+13,0xffd7ac62);
            g.fill(x+11,y+57,x+imageWidth-11,y+59,0xffd7ac62);g.fill(x+14,y+246,x+imageWidth-14,y+247,0xffc7aa79);
            if(menu.mode!=0)envelope(g,x+22,y+79);
        }
        @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
            g.drawCenteredString(font,label(menu.mode==0?"title":menu.mode==1?"review_title":"receive_title"),imageWidth/2,25,0xfff9de9e);
            g.drawCenteredString(font,label(menu.mode==0?"write_subtitle":menu.mode==1?"review_subtitle":"receive_subtitle"),imageWidth/2,43,0xfff2d1b6);
            int ink=0xff583e30,muted=0xff7c6350;
            if(menu.mode==0) {
                g.drawString(font,label("coins_input"),22,85,ink,false);g.drawString(font,label("greeting_input"),22,118,ink,false);
                g.drawString(font,label("balance",menu.balance,menu.stored),22,174,muted,false);
                g.drawWordWrap(font,label("write_hint"),22,195,306,muted);
            } else {
                Component sender=menu.mode==1?menu.viewer.getName():menu.info==null?label("unknown"):menu.info.sender();
                g.drawWordWrap(font,label("sender",sender),119,82,209,ink);
                g.drawString(font,label("amount",menu.amount),119,110,0xff9c2830,false);
                g.drawWordWrap(font,menu.greeting.isBlank()?label("no_greeting"):Component.literal(menu.greeting),119,136,209,ink);
                if(menu.mode==1) {
                    g.drawString(font,label("payment",Math.min(menu.stored,menu.amount),Math.max(0,menu.amount-menu.stored)),22,193,muted,false);
                    g.drawString(font,label("remaining",menu.balance-menu.amount),22,211,muted,false);
                } else g.drawWordWrap(font,label("receive_hint"),22,193,306,muted);
            }
            if(!menu.error.isEmpty())g.drawWordWrap(font,label(menu.error),22,230,306,0xffa12b31);
            else if(waiting)g.drawString(font,label("waiting"),22,230,muted,false);
        }
        @Override public void render(GuiGraphics g,int mx,int my,float tick) {super.render(g,mx,my,tick);renderTooltip(g,mx,my);}
    }
}
