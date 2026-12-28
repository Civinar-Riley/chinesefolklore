package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class GhostRenderer extends MobRenderer<WanderingGhost,GhostRenderer.Robe> {
    private static final ResourceLocation GHOST=id("textures/entity/wandering_ghost.png");
    private static final ResourceLocation REVEALED=id("textures/entity/ghost_revealed.png");
    GhostRenderer(EntityRendererProvider.Context ctx) { super(ctx,new Robe(),0); }
    @Override protected int getBlockLightLevel(WanderingGhost ghost,net.minecraft.core.BlockPos pos) {
        return Math.max(ghost.revealed() ? 13 : 9,super.getBlockLightLevel(ghost,pos));
    }
    @Override public ResourceLocation getTextureLocation(WanderingGhost ghost) { return ghost.revealed()?REVEALED:GHOST; }

    static final class Robe extends HierarchicalModel<WanderingGhost> {
        private final ModelPart root,head,left,right;
        Robe() {
            super(RenderType::entityTranslucent);
            var mesh=new MeshDefinition();
            var body=mesh.getRoot();
            body.addOrReplaceChild("head",CubeListBuilder.create()
                    .texOffs(0,0).addBox(-4,-8,-4,8,8,8)
                    .texOffs(32,0).addBox(-4,-6,4,8,9,2)
                    .texOffs(52,0).addBox(-1.5f,-10,1,3,2,3)
                    .texOffs(32,12).addBox(-4,-9,2,8,1,1),PartPose.ZERO);
            body.addOrReplaceChild("robe",CubeListBuilder.create()
                    .texOffs(0,16).addBox(-4,0,-2,8,11,4)
                    .texOffs(0,32).addBox(-5,11,-3,10,9,6)
                    .texOffs(0,49).addBox(-4.5f,9,-2.5f,9,2,5)
                    .texOffs(32,37).addBox(-4,20,-2,3,2,4)
                    .texOffs(32,37).addBox(1,20,-2,3,2,4),PartPose.ZERO);
            for (int side:new int[]{-1,1}) {
                body.addOrReplaceChild(side<0?"right":"left",CubeListBuilder.create()
                        .texOffs(32,16).addBox(-2.5f,0,-2.5f,5,11,5)
                        .texOffs(52,16).addBox(-1.5f,11,-1.5f,3,2,3),PartPose.offset(side*6.5f,.25f,0));
            }
            root=LayerDefinition.create(mesh,64,64).bakeRoot();
            head=root.getChild("head"); right=root.getChild("right"); left=root.getChild("left");
        }
        @Override public ModelPart root() { return root; }
        @Override public void setupAnim(WanderingGhost ghost,float walk,float speed,float age,float yaw,float pitch) {
            float drift=Mth.sin(age*.09f);
            root.y=ghost.inRitual() ? -1 : -1+drift*.8f;
            head.yRot=yaw*Mth.DEG_TO_RAD;
            head.xRot=ghost.inRitual() ? .52f : pitch*Mth.DEG_TO_RAD+.08f;
            left.xRot=right.xRot=ghost.inRitual() ? -.83f : -.26f-drift*.07f-speed*.45f;
            left.zRot=ghost.inRitual() ? .57f : -.10f;
            right.zRot=-left.zRot;
            right.xRot-=Mth.sin(attackTime*Mth.PI)*1.5f;
        }
    }
}
