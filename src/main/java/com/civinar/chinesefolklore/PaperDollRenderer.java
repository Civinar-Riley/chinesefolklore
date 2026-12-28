package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class PaperDollRenderer extends MobRenderer<PaperDoll,PaperDollRenderer.Figure> {
    private static final ResourceLocation PAPER=id("textures/block/paper_doll.png");
    private static final ResourceLocation AWAKE=id("textures/entity/paper_doll_awake.png");
    PaperDollRenderer(EntityRendererProvider.Context ctx) { super(ctx,new Figure(),.26f); }
    @Override public ResourceLocation getTextureLocation(PaperDoll doll) { return doll.fighting() ? AWAKE : PAPER; }

    static final class Figure extends HierarchicalModel<PaperDoll> {
        private final ModelPart root,head,left,right;
        Figure() {
            var mesh=new MeshDefinition();
            var body=mesh.getRoot();
            body.addOrReplaceChild("head",CubeListBuilder.create()
                    .texOffs(0,0).addBox(-5,-10,-3,10,10,6)
                    .texOffs(32,0).addBox(-6,-11,-1,3,3,3)
                    .texOffs(32,0).addBox(3,-11,-1,3,3,3)
                    .texOffs(44,0).addBox(-6,-10,-2,3,3,1)
                    .texOffs(44,0).addBox(3,-10,-2,3,3,1),PartPose.offset(0,5,0));
            body.addOrReplaceChild("coat",CubeListBuilder.create()
                    .texOffs(0,16).addBox(-4,5,-2,8,10,4)
                    .texOffs(0,32).addBox(-5,15,-2.5f,10,7,5)
                    .texOffs(32,32).addBox(-4,22,-2,3,2,4)
                    .texOffs(32,32).addBox(1,22,-2,3,2,4),PartPose.ZERO);
            for (int side:new int[]{-1,1}) {
                body.addOrReplaceChild(side<0 ? "right" : "left",CubeListBuilder.create()
                        .texOffs(24,16).addBox(-1.5f,0,-2,3,10,4)
                        .texOffs(40,16).addBox(-1,10,-1,2,2,2),PartPose.offset(5.5f*side,5,0));
            }
            root=LayerDefinition.create(mesh,64,64).bakeRoot();
            head=root.getChild("head"); left=root.getChild("left"); right=root.getChild("right");
        }
        @Override public ModelPart root() { return root; }
        @Override public void setupAnim(PaperDoll doll,float walk,float speed,float age,float yaw,float pitch) {
            float step=doll.still() ? 0 : Mth.sin(walk*.85f)*speed;
            head.yRot=doll.still() ? 0 : yaw*Mth.DEG_TO_RAD;
            head.xRot=doll.fighting() ? pitch*Mth.DEG_TO_RAD+.09f : 0;
            head.zRot=doll.fighting() ? .14f : 0;
            root.zRot=.085f*step;
            root.y=-Math.abs(step)*.55f;
            float reach=doll.fighting() ? -1.05f-Mth.sin(attackTime*Mth.PI)*.85f : 0;
            left.xRot=reach+step*.32f;
            right.xRot=reach-step*.32f;
        }
    }
}
