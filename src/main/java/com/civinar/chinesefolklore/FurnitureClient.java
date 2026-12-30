package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class FurnitureClient implements BlockEntityRenderer<DisplayTable.Contents> {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(DisplayTable.CONTENTS.get(),ctx->new FurnitureClient());
        e.registerEntityRenderer(Seating.SEAT.get(),NoopRenderer::new);
    }
    @Override public int getViewDistance() {return 48;}
    @Override public void render(DisplayTable.Contents table,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        for(int i=0;i<4;i++) {
            var stack=table.items.get(i);if(stack.isEmpty())continue;
            pose.pushPose();pose.translate(.5,.875,.5);
            pose.mulPose(Axis.YP.rotationDegrees(180-table.getBlockState().getValue(DisplayTable.FACE).toYRot()));
            pose.translate((i%2==0?-.235:.235),stack.getItem() instanceof RitualWeapons.Blade?.26:stack.is(Rites.BELL.get())?.205:.15,i<2?.235:-.235);
            pose.mulPose(Axis.YP.rotationDegrees(180+45*table.angles[i]));pose.scale(.34f,.34f,.34f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,table.getLevel(),i);pose.popPose();
        }
    }
}
