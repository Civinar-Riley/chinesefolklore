package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.SpringCouplet.*;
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
public final class SpringClient implements BlockEntityRenderer<Writing> {
    private record Glyph(Component text,float x,float y) {}
    private record Layout(String text,boolean horizontal,List<Glyph> glyphs,float scale) {}
    private final Map<Writing,Layout> cache=new WeakHashMap<>();
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerBlockEntityRenderer(TYPE.get(),ctx->new SpringClient()); }
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) { e.register(MENU.get(),PaperScreen::new); }
    private static Component script(String part,String full) {
        boolean preset=Arrays.stream(PRESETS).flatMap(Arrays::stream).anyMatch(full::equals);
        return preset?Component.literal(part).withStyle(s->s.withFont(id("couplet_script"))):Component.literal(part);
    }
    private static Layout layout(Font font,String text,boolean horizontal) {
        var glyphs=new ArrayList<Glyph>();float scale;
        if(horizontal) {
            var line=script(text,text);int width=font.width(line);scale=Math.min(.038f,1.75f/Math.max(1,width));
            glyphs.add(new Glyph(line,-width/2f,-font.lineHeight/2f));
        } else {
            int[] chars=text.codePoints().toArray();float height=(chars.length-1)*12+font.lineHeight;
            scale=Math.min(.038f,1.75f/Math.max(1,height));
            for(int i=0;i<chars.length;i++) {var c=script(new String(Character.toChars(chars[i])),text);glyphs.add(new Glyph(c,-font.width(c)/2f,i*12-height/2));}
        }
        return new Layout(text,horizontal,glyphs,scale);
    }
    @Override public int getViewDistance() {return 32;}
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(Writing text) {
        var p=text.getBlockPos();return new net.minecraft.world.phys.AABB(p).expandTowards(net.minecraft.world.phys.Vec3.atLowerCornerOf(step(text.getBlockState()).getNormal()));
    }
    @Override public void render(Writing text,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var block=(SpringCouplet)text.getBlockState().getBlock();boolean horizontal=block.horizontal();var font=Minecraft.getInstance().font;
        var layout=cache.get(text);
        if(layout==null || !layout.text.equals(text.text) || layout.horizontal!=horizontal) {layout=layout(font,text.text,horizontal);cache.put(text,layout);}
        pose.pushPose();pose.translate(.5,horizontal?.5:1,.5);pose.mulPose(Axis.YP.rotationDegrees(-text.getBlockState().getValue(FACE).toYRot()));
        pose.translate(horizontal?(text.getBlockState().getValue(REVERSED)?-.5:.5):0,0,-.465);pose.scale(layout.scale,-layout.scale,layout.scale);
        for(var glyph:layout.glyphs)font.drawInBatch(glyph.text,glyph.x,glyph.y,text.gold?0xfff3cb78:0xff241719,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,light);
        pose.popPose();
    }
    static final class PaperScreen extends AbstractContainerScreen<Editor> {
        EditBox input;boolean gold;Button save,color;private Layout preview;
        PaperScreen(Editor menu,Inventory inv,Component title) {super(menu,inv,title);imageWidth=330;imageHeight=256;gold=menu.initialGold;}
        @Override protected void init() {
            super.init();String before=input==null?menu.initialText:input.getValue();
            input=addRenderableWidget(new EditBox(font,leftPos+18,topPos+51,294,20,label("input")));
            input.setMaxLength(44);input.setFilter(s->s.codePointCount(0,s.length())<=(menu.kind==2?6:11));input.setValue(before);
            input.setResponder(s->{preview=null;refresh();});setInitialFocus(input);
            for(int i=0;i<3;i++) {int choice=i;addRenderableWidget(Button.builder(label("preset",i+1),b->input.setValue(PRESETS[choice][menu.kind])).bounds(leftPos+18+i*100,topPos+88,94,20).build());}
            color=addRenderableWidget(Button.builder(label(gold?"gold":"black"),b->{gold=!gold;refresh();}).bounds(leftPos+18,topPos+120,142,20).build());
            addRenderableWidget(Button.builder(label("cancel"),b->onClose()).bounds(leftPos+18,topPos+223,142,20).build());
            save=addRenderableWidget(Button.builder(label("save"),b->{PacketDistributor.sendToServer(new Edit(menu.containerId,input.getValue(),gold));onClose();}).bounds(leftPos+170,topPos+223,142,20).build());
            refresh();
        }
        private void refresh() {if(save!=null)save.active=valid(input.getValue(),menu.kind==2?6:11);if(color!=null)color.setMessage(label(gold?"gold":"black"));}
        @Override protected void renderBg(GuiGraphics g,float tick,int mx,int my) {
            int x=leftPos,y=topPos;g.fill(x-2,y-2,x+imageWidth+2,y+imageHeight+2,0xff6e2427);g.fill(x,y,x+imageWidth,y+imageHeight,0xffeee1c5);
            g.fill(x+8,y+8,x+imageWidth-8,y+10,0xffad7a37);g.fill(x+8,y+imageHeight-11,x+imageWidth-8,y+imageHeight-9,0xffad7a37);
            boolean horizontal=menu.kind==2;int cx=x+253,cy=y+163,halfWidth=horizontal?57:22,halfHeight=horizontal?15:49;
            g.fill(cx-halfWidth-1,cy-halfHeight-1,cx+halfWidth+1,cy+halfHeight+1,0xffbb8b41);g.fill(cx-halfWidth,cy-halfHeight,cx+halfWidth,cy+halfHeight,0xffac232b);
            String value=input==null?menu.initialText:input.getValue();
            if(preview==null || !preview.text.equals(value) || preview.horizontal!=horizontal)preview=layout(font,value,horizontal);
            g.pose().pushPose();g.pose().translate(cx,cy,0);float scale=preview.scale*(horizontal?60:55);g.pose().scale(scale,scale,1);
            for(var glyph:preview.glyphs)g.drawString(font,glyph.text,(int)glyph.x,(int)glyph.y,gold?0xfff3cb78:0xff241719,false);
            g.pose().popPose();
        }
        @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
            g.drawCenteredString(font,title,imageWidth/2,17,0xff4c2824);
            g.drawString(font,label(menu.kind==2?"header_limit":"strip_limit"),18,35,0xff665247,false);
            g.drawString(font,label("count",input.getValue().codePointCount(0,input.getValue().length()),menu.kind==2?6:11),18,76,0xff6c5340,false);
            g.drawWordWrap(font,label("edit_tip"),18,150,154,0xff665247);
            g.drawWordWrap(font,label("wax_tip"),18,185,154,0xff8a3e36);
        }
        @Override public void render(GuiGraphics g,int mx,int my,float tick) {super.render(g,mx,my,tick);renderTooltip(g,mx,my);}
    }
}
