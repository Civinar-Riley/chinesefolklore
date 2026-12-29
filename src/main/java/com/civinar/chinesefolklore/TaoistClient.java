package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class TaoistClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent e) { e.register(Taoist.MENU.get(), TaoistScreen::new); }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Cushion.SEAT.get(),NoopRenderer::new);
        e.registerEntityRenderer(Taoist.YOUNG.get(),ctx -> new Robes(ctx,false));
        e.registerEntityRenderer(Taoist.ELDER.get(),ctx -> new Robes(ctx,true));
    }
    @SubscribeEvent public static void overlay(RenderGuiEvent.Post event) {
        var mc=Minecraft.getInstance();
        if (mc.player==null || mc.options.hideGui || mc.screen!=null || mc.player.isSpectator()) return;
        int pin=mc.player.getPersistentData().getInt(ID+".pin"), key=pin & 15;
        if (key==0 || key>Commission.ALL.length) return;
        var job=Commission.ALL[key-1];
        int n=key==1 ? Math.min(job.goal,mc.player.getInventory().countItem(CINNABAR.get())) : pin>>4;
        if (job==Commission.MEDICINE) n=Commission.supplies(mc.player);
        var label=Taoist.label("progress",Taoist.label(job.key),n,job.goal);
        var g=event.getGuiGraphics();
        int end=g.guiWidth()-8, x=end-mc.font.width(label)-12, y=g.guiHeight()/3;
        g.fill(x,y,end,y+18,0xc419302f);
        g.fill(x,y+17,x+(end-x)*n/job.goal,y+19,0xffefc679);
        g.drawString(mc.font,label,x+6,y+5,0xffffedc0);
    }
    static class Robes extends MobRenderer<Taoist, PriestModel> {
        final ResourceLocation cloth;
        Robes(EntityRendererProvider.Context ctx,boolean elder) {
            super(ctx,new PriestModel(elder),.43f);
            cloth=id("textures/entity/"+(elder ? "elder" : "young")+"_taoist.png");
        }
        @Override public ResourceLocation getTextureLocation(Taoist e) { return cloth; }
    }
    static class PriestModel extends HumanoidModel<Taoist> {
        PriestModel(boolean elder) { super(mesh(elder)); }
        private static ModelPart mesh(boolean elder) {
            var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
            var root=mesh.getRoot();
            var crown=CubeListBuilder.create().texOffs(32,0).addBox(-2,-11,-1,4,3,4)
                    .texOffs(32,8).addBox(-4,-10,0,8,1,1);
            if (elder) crown.texOffs(0,32).addBox(-4,-9,-4,8,2,8,new CubeDeformation(.16f))
                    .texOffs(32,32).addBox(-2,-1,-4.55f,4,5,1).texOffs(44,32).addBox(-1,4,-4.5f,2,2,1);
            root.addOrReplaceChild("hat",crown,PartPose.ZERO);
            root.getChild("body").addOrReplaceChild("sash",CubeListBuilder.create().texOffs(0,44)
                    .addBox(-4,8,-2,8,2,4,new CubeDeformation(.36f)).texOffs(26,44).addBox(-1,9,-2.65f,2,8,1),PartPose.ZERO);
            for (int s : new int[]{-1,1}) {
                var arm=root.getChild(s<0 ? "right_arm" : "left_arm");
                arm.addOrReplaceChild("sleeve",CubeListBuilder.create().texOffs(32,10)
                        .addBox(s-2,2,-2,4,7,4,new CubeDeformation(.52f)),PartPose.ZERO);
                root.getChild(s<0 ? "right_leg" : "left_leg").addOrReplaceChild("hem",CubeListBuilder.create()
                        .texOffs(0,51).addBox(-2,-.5f,-2,4,8,4,new CubeDeformation(.34f)),PartPose.ZERO);
            }
            root.getChild("right_arm").addOrReplaceChild("sword",CubeListBuilder.create()
                    .texOffs(48,39).addBox(-1.5f,8,-4,1,1,8).texOffs(34,54).addBox(-1.75f,5,-4,1.5f,7,1)
                    .texOffs(32,39).addBox(-1.55f,7.5f,-17,1,2,13),PartPose.ZERO);
            return LayerDefinition.create(mesh,80,64).bakeRoot();
        }
        @Override public void setupAnim(Taoist p,float step,float amount,float age,float yaw,float pitch) {
            super.setupAnim(p,step,amount,age,yaw,pitch);
            rightArm.getChild("sword").visible=p.isAggressive();
            if (p.isAggressive()) rightArm.xRot-=.5f;
            leftLeg.xRot*=.65f;
            rightLeg.xRot*=.65f;
        }
    }
}
