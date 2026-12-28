package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.Economy.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.*;

@EventBusSubscriber(modid = ID, value = Dist.CLIENT)
public final class EconomyClient {
    private static final KeyMapping OPEN = new KeyMapping("key."+ID+".pouch", GLFW.GLFW_KEY_B, "key.categories.inventory");
    @SubscribeEvent public static void bindings(RegisterKeyMappingsEvent event) { event.register(OPEN); }
    @SubscribeEvent public static void key(ClientTickEvent.Post event) {
        while (OPEN.consumeClick()) {
            var mc = Minecraft.getInstance();
            if (mc.screen == null && mc.player != null) PacketDistributor.sendToServer(new CoinPouch.Open());
        }
    }
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {
        event.register(MINT_MENU.get(), MintScreen::new);
        event.register(POUCH_MENU.get(), PouchScreen::new);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(()->{
            CuriosRendererRegistry.register(POUCH.get(),BeltRenderer::new);
            for (var item:Ornament.ALL) CuriosRendererRegistry.register(item.get(),BeltRenderer::new);
        });
    }
    @SubscribeEvent public static void mirrorTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e) {
        var p=e.getEntity();
        if (p==null || !e.getItemStack().is(Ornament.MIRROR.get())) return;
        int seconds=Ornament.seconds(p);
        var line=seconds==0?Fuzhou.msg("heart_ready"):Fuzhou.msg("heart_wait",seconds/60,seconds%60);
        e.getToolTip().add(line.copy().withStyle(seconds==0?net.minecraft.ChatFormatting.GREEN:net.minecraft.ChatFormatting.GRAY));
    }
    static final class BeltRenderer implements ICurioRenderer {
        @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot,
                PoseStack pose, RenderLayerParent<T,M> parent, MultiBufferSource buffers, int light, float swing,
                float amount, float partial, float age, float yaw, float pitch) {
            if (!(parent.getModel() instanceof HumanoidModel<?> model)) return;
            pose.pushPose();
            model.body.translateAndRotate(pose);
            boolean belt=stack.is(POUCH.get()),heart=stack.is(Ornament.MIRROR.get());
            pose.translate(belt?.215:heart?0:-.215,heart?.36:.74,heart?-.22:-.181);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.mulPose(Axis.YP.rotationDegrees(belt?18:heart?0:-18));
            float scale=belt?.36f:heart?.32f:.29f;
            pose.scale(scale,scale,scale);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
                    OverlayTexture.NO_OVERLAY, pose, buffers, slot.entity().level(), 0);
            pose.popPose();
        }
    }

    private static final int INK=0xff21191b, GOLD=0xffffd489, TAN=0xffe9c799, COPPER=0xffbd7944;
    private abstract static class Screen<M extends EconomyMenu> extends AbstractContainerScreen<M> {
        final int panel, edge;
        Screen(M menu, Inventory inv, Component title, int height, int panel, int edge) {
            super(menu, inv, title);
            this.panel=panel; this.edge=edge;
            imageWidth=188; imageHeight=height;
        }
        @Override public void render(GuiGraphics g, int x, int y, float dt) {
            super.render(g,x,y,dt);
            renderTooltip(g,x,y);
        }
        @Override protected void renderBg(GuiGraphics g, float dt, int x, int y) {
            g.pose().pushPose();
            g.pose().translate(leftPos,topPos,0);
            g.fill(0,0,imageWidth,imageHeight,INK);
            g.fill(2,2,imageWidth-2,imageHeight-2,edge);
            g.fillGradient(5,5,imageWidth-5,imageHeight-5,panel,edge);
            g.renderOutline(3,3,imageWidth-6,imageHeight-6,COPPER);
            for (int a : new int[]{3,imageWidth-10}) for (int b : new int[]{3,imageHeight-10}) {
                g.fill(a,b,a+7,b+7,INK);
                g.renderOutline(a,b,7,7,GOLD);
                g.fill(a+2,b+2,a+5,b+5,COPPER);
            }
            int y0 = imageHeight-97;
            g.fill(12,y0,176,y0+1,COPPER);
            for (var slot : menu.slots) {
                int sx=slot.x, sy=slot.y;
                boolean storage=slot.container==menu.contents;
                g.fill(sx-1,sy-1,sx+17,sy+17,storage ? COPPER : 0xff85644c);
                g.fill(sx,sy,sx+16,sy+16,storage ? 0xff281e1c : 0xff3b302c);
                g.fill(sx,sy,sx+16,sy+1,INK);
            }
            g.pose().popPose();
        }
        void center(GuiGraphics g, Component text, int x, int y, int color) {
            g.drawString(font,text,x-font.width(text)/2,y,color,false);
        }
        @Override protected void renderLabels(GuiGraphics g,int x,int y) {
            center(g,title,94,10,GOLD);
            g.drawString(font,playerInventoryTitle,14,imageHeight-92,TAN,false);
        }
    }
    private static final class MintScreen extends Screen<MintMenu> {
        MintScreen(MintMenu m,Inventory i,Component c) { super(m,i,c,197,0xff424e56,0xff222832); }
        @Override protected void renderLabels(GuiGraphics g,int x,int y) {
            super.renderLabels(g,x,y);
            center(g,label("copper"),26,19,TAN);
            center(g,label("mold"),79,19,TAN);
            center(g,label("fuel"),26,90,TAN);
            center(g,label("batch",menu.progress.get(3)),149,32,GOLD);
            ItemStack die=menu.contents.getItem(Mint.DIE);
            center(g,die.isEmpty()?label("no_mold"):label("wear",die.getMaxDamage()-die.getDamageValue()),97,77,TAN);
            int width=77*menu.progress.get(0)/Math.max(1,menu.progress.get(1));
            g.fill(49,54,130,61,INK);
            g.fill(51,56,128,59,0xff655246);
            g.fill(51,56,51+width,59,0xfff3b656);
            for (int i=0;i<5;i++) g.fill(131+i,53+i,132+i,62-i,COPPER);
            int fire=menu.progress.get(2);
            int[] flame={5,8,6,10,14,12,9,7,10,8,5};
            for (int i=0;i<flame.length;i++) {
                int bottom=67-Math.abs(5-i)/2;
                g.fill(21+i,67-flame[i],22+i,bottom,INK);
                int top=Math.max(67-flame[i],67-(fire*14+99)/100);
                if (top<bottom) g.fillGradient(21+i,top,22+i,bottom,0xffe56026,0xffffdd5d);
            }
        }
    }
    private static final class PouchScreen extends Screen<PouchMenu> {
        PouchScreen(PouchMenu m,Inventory i,Component c) { super(m,i,c,162,0xff77442b,0xff361f1b); }
        @Override protected void renderLabels(GuiGraphics g,int x,int y) {
            super.renderLabels(g,x,y);
            g.renderItem(new ItemStack(Fuzhou.COIN.get()),11,17);
            g.drawString(font,label("balance",menu.contents.countItem(Fuzhou.COIN.get())),30,22,GOLD,false);
            var hint=label("coins_only");
            g.drawString(font,hint,174-font.width(hint),22,TAN,false);
        }
    }
}
