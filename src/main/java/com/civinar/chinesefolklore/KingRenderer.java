package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Project the locked attack, clipped to supported surfaces. Independent of particle settings. */
final class KingRenderer extends GeoEntityRenderer<CorpseKing> {
    private static final ResourceLocation QUAKE=texture("quake"), BREATH=texture("breath"),
            LEAP=texture("leap"), CALL=texture("call"), INTERRUPT=texture("interrupt");
    private static ResourceLocation texture(String name) { return id("textures/entity/king_"+name+".png"); }
    KingRenderer(EntityRendererProvider.Context ctx) { super(ctx,new General()); shadowRadius=.62f; }
    private static final class General extends GeoModel<CorpseKing> {
        @Override public ResourceLocation getModelResource(CorpseKing k) { return id(k.phase()==3?"geo/king_fury.geo.json":"geo/corpse_king.geo.json"); }
        @Override public ResourceLocation getTextureResource(CorpseKing k) { return id("textures/block/corpse_king.png"); }
        @Override public ResourceLocation getAnimationResource(CorpseKing k) { return id("animations/corpse_king.animation.json"); }
    }
    @Override protected int getBlockLightLevel(CorpseKing king,BlockPos pos) {
        return Math.max(8,super.getBlockLightLevel(king,pos));
    }
    private static void vertex(PoseStack.Pose pose,VertexConsumer v,float x,float y,float z,float u,float t) {
        v.addVertex(pose.pose(),x,y,z).setColor(255,255,255,255).setUv(u,t).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose,0,1,0);
    }
    @Override public void render(CorpseKing king,float yaw,float partial,PoseStack stack,MultiBufferSource buffers,int light) {
        super.render(king,yaw,partial,stack,buffers,light);
        var move=king.move();
        if (king.isDeadOrDying() || king.airborne() || !(move.interruptible() || move.leap())) return;
        float radius=switch (move) { case BREATH -> 8; case QUAKE -> 6; case CALL -> 3; default -> 2.5f; };
        var tex=switch (move) { case BREATH -> BREATH; case QUAKE -> QUAKE; case CALL -> CALL; default -> LEAP; };
        var at=king.getPosition(partial);
        var center=move.leap()?king.mark():at;
        float angle=move==CorpseKing.Move.BREATH?king.heading()*Mth.DEG_TO_RAD:0;
        var v=buffers.getBuffer(RenderType.entityTranslucent(tex));
        float sin=Mth.sin(angle)/(2*radius),cos=Mth.cos(angle)/(2*radius);
        var w=king.level(); var pos=new BlockPos.MutableBlockPos();
        for (int x=Mth.floor(center.x-radius);x<center.x+radius;x++) for (int z=Mth.floor(center.z-radius);z<center.z+radius;z++) {
            double dx=x+.5-center.x, dz=z+.5-center.z;
            if (dx*dx+dz*dz>(radius+.72)*(radius+.72) || dz*cos-dx*sin<-.065f && move==CorpseKing.Move.BREATH) continue;
            pos.set(x,Mth.floor(center.y),z);
            if (!w.hasChunkAt(pos)) continue;
            for (int offset=0;offset>=-2;offset--) {
                pos.setY(Mth.floor(center.y)+offset);
                var shape=w.getBlockState(pos).getCollisionShape(w,pos);
                if (shape.isEmpty()) continue;
                float h=(float)(pos.getY()+shape.max(Direction.Axis.Y)-at.y+.023);
                if (h>1.04) break;
                for (int i=0;i<4;i++) {
                    float a=(float)(x+(i>=2?1:0)-center.x), b=(float)(z+(i==1 || i==2?1:0)-center.z);
                    vertex(stack.last(),v,(float)(center.x-at.x)+a,h,(float)(center.z-at.z)+b,
                            Mth.clamp(.5f+a*cos+b*sin,0,1),Mth.clamp(.5f+a*sin-b*cos,0,1));
                }
                break;
            }
        }
        if (!move.interruptible()) return;
        stack.pushPose(); stack.translate(0,3.45,0); stack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        var badge=buffers.getBuffer(RenderType.entityCutoutNoCull(INTERRUPT));
        var pose=stack.last();
        vertex(pose,badge,-.33f,.33f,0,0,0); vertex(pose,badge,-.33f,-.33f,0,0,1);
        vertex(pose,badge,.33f,-.33f,0,1,1); vertex(pose,badge,.33f,.33f,0,1,0);
        stack.popPose();
    }
}
