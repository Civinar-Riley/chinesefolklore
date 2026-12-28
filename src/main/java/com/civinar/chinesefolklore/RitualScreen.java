package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.msg;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=ChineseFolklore.ID,value=Dist.CLIENT)
public final class RitualScreen extends AbstractContainerScreen<RitualMenu> {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) {
        e.register(Rites.MENU.get(),RitualScreen::new);
        e.register(Shrine.MENU.get(),ShrineScreen::new);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(()->{
            for (Item item:new Item[]{Rites.BELL.get(),RitualWeapons.PEACH.get(),RitualWeapons.COINS.get(),RitualWeapons.MIRROR.get()})
                ItemProperties.register(item,ChineseFolklore.id("blessed"),(stack,world,user,seed)->
                        RitualWeapons.tempered(stack)?2:RitualWeapons.blessed(stack)?1:0);
        });
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Rites.OFFERINGS.get(),ctx->new Display());
        e.registerBlockEntityRenderer(OfferingPlate.CONTENTS.get(),ctx->new PlateDisplay());
    }
    private static final class PlateDisplay implements BlockEntityRenderer<OfferingPlate.Contents> {
        @Override public void render(OfferingPlate.Contents dish,float t,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
            if (dish.portions()==0 || dish.food().is(Economy.RICE_BOWL.get())) return;
            pose.pushPose();
            pose.translate(.5,.23,.5);
            pose.mulPose(Axis.YP.rotationDegrees(20));
            pose.mulPose(Axis.XP.rotationDegrees(-55));
            pose.scale(.55f,.55f,.55f);
            Minecraft.getInstance().getItemRenderer().renderStatic(dish.food(),ItemDisplayContext.FIXED,light,overlay,pose,buffers,dish.getLevel(),0);
            pose.popPose();
        }
    }
    private static final class Display implements BlockEntityRenderer<Offerings> {
        @Override public void render(Offerings tray,float t,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
            var facing=tray.getBlockState().getValue(OfferingTable.FACE);
            for (int i=0;i<3;i++) {
                var stack=tray.items.get(i);
                if (stack.isEmpty()) continue;
                pose.pushPose();
                pose.translate(.5,.875,.5);
                pose.mulPose(Axis.YP.rotationDegrees(180-facing.toYRot()));
                pose.translate((i-1)/3.0,stack.getItem() instanceof RitualWeapons.Blade?.26:stack.is(Rites.BELL.get())?.205:.15,0);
                pose.mulPose(Axis.YP.rotationDegrees(180+45*tray.rotation[i]));
                pose.scale(.34f,.34f,.34f);
                Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,tray.getLevel(),i);
                pose.popPose();
            }
        }
    }
    private boolean layout;
    RitualScreen(RitualMenu m,Inventory inv,Component title) {
        super(m,inv,title); imageWidth=252; imageHeight=196;
    }
    private static final int WOOD=0xff51241c, PAPER=0xfff2dfb0, GOLD=0xffecc366, DARK=0xff3a241b, RED=0xff962d20, JADE=0xff21554b;
    @Override protected void renderBg(GuiGraphics g,float dt,int mx,int my) {
        g.fill(leftPos,topPos,leftPos+252,topPos+196,WOOD);
        g.renderOutline(leftPos+3,topPos+3,246,190,GOLD);
        g.fill(leftPos+7,topPos+24,leftPos+245,topPos+189,PAPER);
    }
    private void text(GuiGraphics g,Component text,int x,int y,int color) { g.drawString(font,text,x,y,color,false); }
    private void button(GuiGraphics g,int x,int y,int w,Component text,int color) {
        g.fill(x,y,x+w,y+17,color);
        text(g,text,x+(w-font.width(text))/2,y+4,PAPER);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
        var d=menu.data; var rite=menu.rite();
        text(g,title,14,9,GOLD);
        text(g,msg(layout?"back":"layout"),183,9,GOLD);
        if (layout) {
            text(g,msg("bounds"),15,36,DARK);
            for (int i=0;i<3;i++) for (int j=0;j<3;j++) {
                g.renderOutline(81+i*30,53+j*30,30,30,0xffb99961);
                Item item=j==1?Rites.PEACH_ALTAR.get().asItem():j==2 && i==1?ChineseFolklore.ROUND.get().asItem():j==0 && i!=1?Rites.CANDLE.get().asItem():Items.AIR;
                if (rite==RitualMenu.Rite.REPOSE && j==0 && i==1) item=OfferingPlate.PLATE.get().asItem();
                g.renderItem(new ItemStack(item),88+i*30,60+j*30);
            }
            g.drawWordWrap(font,msg(rite==RitualMenu.Rite.REPOSE?"repose_layout":"layout_hint"),15,154,222,DARK);
            return;
        }
        for (int i=0;i<5;i++) button(g,11+i*46,30,45,msg("rite"+i),d.get(0)==i?RED:WOOD);
        if (rite==RitualMenu.Rite.PRAYER) {
            int coins=d.get(6);
            g.renderItem(new ItemStack(ChineseFolklore.INCENSE.get().asItem()),19,55);
            text(g,Economy.label("lit_stick"),43,59,DARK);
            text(g,Component.literal(d.get(1)+" / 1"),166,59,d.get(1)>0?JADE:RED);
            g.renderItem(new ItemStack(Fuzhou.COIN.get()),19,76);
            text(g,Fuzhou.COIN.get().getDescription(),43,80,DARK);
            text(g,Component.literal(coins+" / "+Prayer.COST),166,80,coins>=Prayer.COST?JADE:RED);
            g.fill(18,98,234,99,0xffbb9256);
            g.drawWordWrap(font,Economy.label("prayer_hint"),19,108,214,DARK);
            text(g,Economy.label("self"),19,146,JADE);
        } else requirements(g);
        int left=d.get(7);
        g.fill(15,161,237,163,0xffbb9256);
        if (left>0) g.fill(15,161,15+222*(menu.duration()-left)/menu.duration(),163,JADE);
        text(g,msg("seconds",left==0?menu.duration()/20:(left+19)/20),18,171,DARK);
        button(g,125,167,112,msg(left>0?"cancel":"begin"),left>0?WOOD:menu.ready()?RED:0xff9a8061);
    }
    private void requirements(GuiGraphics g) {
        var d=menu.data; var rite=menu.rite();
        int row=0;
        for (int i=0;i<5;i++) {
            if (menu.consecrating() && menu.cost(i)==0) continue;
            int y=52+18*row++;
            var material=i==0?msg("incense"):i==1?Rites.CANDLE.get().getName():menu.ingredient(i).getDescription();
            var icon=i==0?ChineseFolklore.ROUND.get().asItem():i==1?Rites.CANDLE.get().asItem():menu.ingredient(i);
            int need=menu.cost(i), have=d.get(i+1);
            int color=have>=need?JADE:RED;
            g.renderItem(new ItemStack(icon),19,y);
            text(g,material,43,y+4,DARK);
            text(g,Component.literal(have+" / "+need),160,y+4,color);
            var status=have>=need?msg("ok"):msg("lack_count",need-have);
            text(g,status,234-font.width(status),y+4,color);
        }
        if (menu.consecrating()) {
            var item=menu.ingredient(5);
            g.renderItem(new ItemStack(item),19,140);
            var name=menu.tool()==RitualMenu.Tool.TEMPER?msg("strengthen"):item.getDescription();
            text(g,name,43,145,d.get(6)==0?RED:JADE);
            if (d.get(7)==0) text(g,msg("change_tool"),181,145,RED);
            if (d.get(6)==0) g.drawWordWrap(font,msg("tool_missing"),19,115,212,RED);
            return;
        }
        var entity=minecraft.level.getEntity((d.get(8)&65535)|(d.get(9)<<16));
        Component name=d.get(6)==0?msg(rite==RitualMenu.Rite.REPOSE?"ghost_missing":"target_missing"):d.get(0)==0?Rites.BELL.get().getDescription():entity!=null?entity.getName():msg("ok");
        text(g,msg("target",name),18,146,d.get(6)==0?RED:JADE);
        if (d.get(6)>1 && d.get(0)!=0) text(g,msg("change"),183,146,RED);
    }
    @Override public boolean mouseClicked(double mx,double my,int b) {
        int x=(int)mx-leftPos,y=(int)my-topPos;
        if (b!=0) return false;
        if (x>=174 && x<246 && y>=4 && y<24) { layout=!layout; return true; }
        if (layout) return false;
        int key=-1;
        if (y>=30 && y<47 && x>=11 && x<241) {
            int tab=(x-11)/46;
            key=tab>=3?tab+3:tab;
        }
        if (y>=142 && y<158 && x>=178 && x<245) key=5;
        if (y>=167 && y<184 && x>=125 && x<237) key=menu.data.get(7)>0?4:3;
        if (key<0) return false;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId,key); return true;
    }
}
