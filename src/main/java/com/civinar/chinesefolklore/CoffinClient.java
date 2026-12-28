package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class CoffinClient implements BlockEntityRenderer<Coffin> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(TYPE.get(),ctx->new CoffinClient());
    }
    @Override public AABB getRenderBoundingBox(Coffin c) {
        return new AABB(c.getBlockPos()).expandTowards(Vec3.atLowerCornerOf(axis(c.getBlockState()).getNormal()));
    }
    @Override public int getViewDistance() { return 32; }
    @Override public void render(Coffin c,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var s=c.getBlockState();
        if (!s.getValue(OPEN) || c.empty()) return;
        var mob=c.model(); if (mob==null) return;
        pose.pushPose();
        pose.translate(.5,.5,.5);
        pose.mulPose(Axis.YP.rotationDegrees(180-s.getValue(FACE).toYRot()));
        if (!s.getValue(UP)) pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(0,-.39,-.12);
        pose.scale(.79f,.79f,.79f);
        var dispatcher=Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.getRenderer(mob).render(mob,0,tick,pose,buffers,light);
        pose.popPose();
    }
    @SubscribeEvent public static void inspect(RenderGuiEvent.Post e) {
        var mc=Minecraft.getInstance();
        if (mc.level==null || mc.options.hideGui || mc.screen!=null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType()!=HitResult.Type.BLOCK) return;
        var s=mc.level.getBlockState(hit.getBlockPos());
        if (!(s.getBlock() instanceof CoffinBlock) || !(mc.level.getBlockEntity(foot(s,hit.getBlockPos())) instanceof Coffin c)) return;
        long left=c.until-mc.level.getGameTime();
        var label=c.empty()?msg("coffin_empty"):c.until==Long.MAX_VALUE?msg("coffin_forever"):
                left<=0?msg("coffin_free"):msg("coffin_left",String.format(Locale.ROOT,"%.2f",Math.ceil(left/240.0)/100));
        var g=e.getGuiGraphics(); int x=g.guiWidth()/2, y=g.guiHeight()/2+15, half=mc.font.width(label)/2+5;
        g.fill(x-half,y-3,x+half,y+11,0xb0211614);
        g.drawCenteredString(mc.font,label,x,y,left<=Coffin.WARNING && !c.empty()?0xffff9974:0xffffe6a1);
    }
}
