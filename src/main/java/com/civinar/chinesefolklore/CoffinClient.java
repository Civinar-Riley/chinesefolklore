package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.ID;
import static com.civinar.chinesefolklore.ChineseFolklore.id;
import static com.civinar.chinesefolklore.CoffinBlock.*;
import static com.civinar.chinesefolklore.Fuzhou.msg;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.model.data.ModelData;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class CoffinClient implements BlockEntityRenderer<Coffin> {
    private static ModelResourceLocation model(String name) { return ModelResourceLocation.standalone(id("block/"+name)); }
    private static ModelResourceLocation[] lids(String name) {
        return new ModelResourceLocation[]{model(name+"_lid_foot"),model(name+"_lid_head")};
    }
    private static final ModelResourceLocation[][] LIDS={lids("wooden_coffin"),lids("black_coffin"),
            lids("vermilion_coffin"),lids("warded_coffin")};
    private static final ModelResourceLocation[] SEALS={model("coffin_seal1"),model("coffin_seal2")};
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e) {
        for (var pair:LIDS) for (var lid:pair) e.register(lid);
        for (var seal:SEALS) e.register(seal);
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(TYPE.get(),ctx->new CoffinClient());
    }
    @Override public AABB getRenderBoundingBox(Coffin c) {
        return new AABB(c.getBlockPos()).expandTowards(Vec3.atLowerCornerOf(axis(c.getBlockState()).getNormal())).inflate(1);
    }
    @Override public int getViewDistance() { return 64; }
    private static void part(ModelResourceLocation key,BlockState state,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var mc=Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),buffers.getBuffer(RenderType.cutout()),state,
                mc.getModelManager().getModel(key),1,1,1,light,overlay,ModelData.EMPTY,RenderType.cutout());
    }
    private static void lid(Coffin c,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var state=c.getBlockState();
        int kind=state.is(CoffinBlock.WOOD.get())?0:state.is(BLACK.get())?1:state.is(RED.get())?2:3;
        float progress=c.lid(tick);
        float eased=progress*progress*(3-2*progress);
        pose.pushPose();
        // Match the blockstate rotation before applying the shared lengthwise hinge.
        pose.translate(.5,.5,.5);
        pose.mulPose(Axis.YP.rotationDegrees(180-state.getValue(FACE).toYRot()));
        if (state.getValue(UP)) pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.translate(-.5,-.5,-.5);
        pose.translate(15.5/16,10.0/16,0);
        pose.mulPose(Axis.ZP.rotationDegrees(-105*eased));
        pose.translate(-15.5/16,-10.0/16,0);
        part(LIDS[kind][0],state,pose,buffers,light,overlay);
        pose.translate(0,0,-1);
        part(LIDS[kind][1],state,pose,buffers,light,overlay);
        int paper=state.getValue(PAPER);
        if (((CoffinBlock)state.getBlock()).days>=0 && paper>0) part(SEALS[paper-1],state,pose,buffers,light,overlay);
        pose.popPose();
    }
    @Override public void render(Coffin c,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var s=c.getBlockState();
        lid(c,tick,pose,buffers,light,overlay);
        if (!s.getValue(OPEN) || c.empty()) return;
        var mob=c.model(); if (mob==null) return;
        pose.pushPose();
        pose.translate(.5,.5,.5);
        pose.mulPose(Axis.YP.rotationDegrees(180-s.getValue(FACE).toYRot()));
        if (!s.getValue(UP)) pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(0,-.39,-.12);
        pose.scale(.79f,.79f,.79f);
        var dispatcher=Minecraft.getInstance().getEntityRenderDispatcher();
        // The snapshot has no ticking entity clock. A live partial tick would rewind
        // its animation every game tick and make the resting body shiver.
        dispatcher.getRenderer(mob).render(mob,0,0,pose,buffers,light);
        pose.popPose();
    }
    @SubscribeEvent public static void inspect(RenderGuiEvent.Post e) {
        var mc=Minecraft.getInstance();
        if (mc.level==null || mc.options.hideGui || mc.screen!=null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType()!=HitResult.Type.BLOCK) return;
        var s=mc.level.getBlockState(hit.getBlockPos());
        if (!(s.getBlock() instanceof CoffinBlock block) || block.days<0
                || !(mc.level.getBlockEntity(foot(s,hit.getBlockPos())) instanceof Coffin c)) return;
        long left=c.until-mc.level.getGameTime();
        var label=c.empty()?msg("coffin_empty"):c.until==Long.MAX_VALUE?msg("coffin_forever"):
                left<=0?msg("coffin_free"):msg("coffin_left",String.format(Locale.ROOT,"%.2f",Math.ceil(left/240.0)/100));
        var g=e.getGuiGraphics(); int x=g.guiWidth()/2, y=g.guiHeight()/2+15, half=mc.font.width(label)/2+5;
        g.fill(x-half,y-3,x+half,y+11,0xb0211614);
        g.drawCenteredString(mc.font,label,x,y,left<=Coffin.WARNING && !c.empty()?0xffff9974:0xffffe6a1);
    }
}
