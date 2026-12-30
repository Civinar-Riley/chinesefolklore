package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class WeaponRackClient implements BlockEntityRenderer<WeaponRack.Contents> {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {e.registerBlockEntityRenderer(WeaponRack.CONTENTS.get(),ctx->new WeaponRackClient());}
    @Override public int getViewDistance() {return 48;}
    @Override public AABB getRenderBoundingBox(WeaponRack.Contents rack) {
        return new AABB(rack.getBlockPos()).inflate(.3,0,.3).expandTowards(0,((WeaponRack)rack.getBlockState().getBlock()).kind==WeaponRack.Kind.UPRIGHT?1:0,0);
    }
    @Override public void render(WeaponRack.Contents rack,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var kind=((WeaponRack)rack.getBlockState().getBlock()).kind;var renderer=Minecraft.getInstance().getItemRenderer();
        for(int i=0;i<rack.items.size();i++) {
            var stack=rack.items.get(i);if(stack.isEmpty()) continue;
            var model=renderer.getModel(stack,rack.getLevel(),null,0);
            boolean upright=kind==WeaponRack.Kind.UPRIGHT, solid=model.isGui3d();
            pose.pushPose();pose.translate(.5,0,.5);
            pose.mulPose(Axis.YP.rotationDegrees(180-rack.getBlockState().getValue(WeaponRack.FACE).toYRot()));
            pose.translate(upright?(i-1.5)*.225:0,upright?1.02:kind==WeaponRack.Kind.WALL?.5:.35+i*.34,kind==WeaponRack.Kind.WALL?.21:-.13);
            pose.mulPose(Axis.ZP.rotationDegrees(upright?(solid?0:45):solid?-90:-45));
            float scale=upright?.91f:.63f;pose.scale(scale,scale,scale);
            renderer.renderStatic(stack,ItemDisplayContext.NONE,light,overlay,pose,buffers,rack.getLevel(),i);pose.popPose();
        }
    }
}
