package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.WallDecor.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class WallDecorClient implements BlockEntityRenderer<Writing> {
    private record Layout(String text,Component display,int width,float scale) {}
    private final Map<Writing,Layout> cache=new WeakHashMap<>();
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {event.registerBlockEntityRenderer(TYPE.get(),ctx->new WallDecorClient());}
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {event.register(MENU.get(),PlaqueScreen::new);}
    static int ink(boolean gold) {return gold?0xff87501c:0xff241b15;}
    static Component plaqueText(String text) {
        return Component.literal(text).withStyle(style->style.withFont(id("entrance_pixel")));
    }
    @Override public int getViewDistance() {return 32;}
    @Override public void render(Writing writing,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var font=Minecraft.getInstance().font;var layout=cache.get(writing);
        if(layout==null || !layout.text.equals(writing.text)) {
            var display=plaqueText(writing.text);int width=font.width(display);
            layout=new Layout(writing.text,display,width,Math.min(.035f,.70f/Math.max(1,width)));cache.put(writing,layout);
        }
        pose.pushPose();pose.translate(.5,.5,.5);pose.mulPose(Axis.YP.rotationDegrees(-writing.getBlockState().getValue(FACE).toYRot()));
        pose.translate(0,0,-.401);pose.scale(layout.scale,-layout.scale,layout.scale);
        font.drawInBatch(layout.display,-layout.width/2f,-font.lineHeight/2f,ink(writing.gold),false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,light);
        pose.popPose();
    }
    static final class PlaqueScreen extends AbstractContainerScreen<Editor> {
        EditBox input;boolean gold;Button save,color;
        PlaqueScreen(Editor menu,Inventory inv,Component title) {super(menu,inv,title);imageWidth=330;imageHeight=238;gold=menu.initialGold;}
        @Override protected void init() {
            super.init();String before=input==null?menu.initialText:input.getValue();
            input=addRenderableWidget(new EditBox(font,leftPos+18,topPos+49,294,20,label("input")));
            input.setMaxLength(32);input.setFilter(s->s.codePointCount(0,s.length())<=LIMIT);input.setValue(before);
            input.setResponder(s->refresh());setInitialFocus(input);
            for(int i=0;i<PRESETS.length;i++) {int choice=i;addRenderableWidget(Button.builder(Component.literal(PRESETS[i]),b->input.setValue(PRESETS[choice])).bounds(leftPos+18+i*100,topPos+87,94,20).build());}
            color=addRenderableWidget(Button.builder(label(gold?"gold":"black"),b->{gold=!gold;refresh();}).bounds(leftPos+18,topPos+116,142,20).build());
            addRenderableWidget(Button.builder(label("cancel"),b->onClose()).bounds(leftPos+18,topPos+204,142,20).build());
            save=addRenderableWidget(Button.builder(label("save"),b->{PacketDistributor.sendToServer(new Edit(menu.containerId,input.getValue(),gold));onClose();}).bounds(leftPos+170,topPos+204,142,20).build());
            refresh();
        }
        private void refresh() {if(save!=null)save.active=valid(input.getValue());if(color!=null)color.setMessage(label(gold?"gold":"black"));}
        @Override protected void renderBg(GuiGraphics g,float tick,int mx,int my) {
            int x=leftPos,y=topPos;g.fill(x-2,y-2,x+imageWidth+2,y+imageHeight+2,0xff5d3c2c);g.fill(x,y,x+imageWidth,y+imageHeight,0xffeee5d1);
            g.fill(x+8,y+8,x+imageWidth-8,y+10,0xffaa8043);g.fill(x+8,y+imageHeight-11,x+imageWidth-8,y+imageHeight-9,0xffaa8043);
            g.fill(x+178,y+119,x+312,y+166,0xff4d3023);g.fill(x+183,y+124,x+307,y+161,0xffd7b982);
            String value=input==null?menu.initialText:input.getValue();var display=plaqueText(value);int width=font.width(display);float scale=Math.min(1.9f,114f/Math.max(1,width));
            g.pose().pushPose();g.pose().translate(x+245,y+142,0);g.pose().scale(scale,scale,1);g.drawString(font,display,-width/2,-font.lineHeight/2,ink(gold),false);g.pose().popPose();
        }
        @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
            g.drawCenteredString(font,title,imageWidth/2,17,0xff4c3524);
            g.drawString(font,label("limit",LIMIT),18,34,0xff665247,false);
            g.drawString(font,label("count",input.getValue().codePointCount(0,input.getValue().length()),LIMIT),18,74,0xff6c5340,false);
            g.drawWordWrap(font,label("edit_tip"),18,146,142,0xff665247);
            g.drawWordWrap(font,label("wax_tip"),18,176,294,0xff80543c);
        }
        @Override public void render(GuiGraphics g,int mx,int my,float tick) {super.render(g,mx,my,tick);renderTooltip(g,mx,my);}
    }
}
