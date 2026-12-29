package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.ChineseFolklore.id;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/** Each leg pivots at its shoulder or hip. Atlas dimensions and islands live in tools/wildlife.py. */
final class WildlifeRenderer<T extends Mob> extends MobRenderer<T, WildlifeRenderer.Body<T>> {
    private final ResourceLocation skin;
    WildlifeRenderer(EntityRendererProvider.Context ctx, Body<T> model, String name, float shadow) {
        super(ctx, model, shadow);
        skin = id("textures/entity/" + name + ".png");
    }
    @Override public ResourceLocation getTextureLocation(T mob) { return skin; }
    @Override protected void scale(T mob, PoseStack pose, float tick) {
        if (mob.isBaby()) pose.scale(.54f, .54f, .54f);
    }
    private static CubeListBuilder cube(int u, int v, float x, float y, float z, int w, int h, int d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }
    abstract static class Body<T extends Mob> extends HierarchicalModel<T> {
        final ModelPart root, head, tail;
        final ModelPart[] legs = new ModelPart[4];
        Body(MeshDefinition mesh) {
            root = LayerDefinition.create(mesh, 128, 64).bakeRoot();
            head = root.getChild("head");
            tail = root.getChild("tail");
            for (int i=0; i<4; i++) legs[i] = root.getChild("leg" + i);
        }
        @Override public ModelPart root() { return root; }
        void stride(float step, float amount) {
            float swing = Mth.cos(step * .6662f) * amount;
            legs[0].xRot = legs[3].xRot = swing;
            legs[1].xRot = legs[2].xRot = -swing;
        }
    }
    static final class Sika extends Body<Deer> {
        Sika() { super(deer()); }
        private static MeshDefinition deer() {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild("body", cube(0, 0, -4.5f, 3, -8, 9, 10, 16), PartPose.ZERO);
            root.addOrReplaceChild("neck", cube(52, 0, -2.5f, -8, -2.5f, 5, 10, 5), PartPose.offsetAndRotation(0, 5, -6, .42f, 0, 0));
            root.addOrReplaceChild("tail", cube(100, 0, -1.5f, -1, 0, 3, 3, 5), PartPose.offset(0, 5, 7));
            var head = root.addOrReplaceChild("head", cube(0, 28, -3, -4, -5, 6, 6, 6)
                    .texOffs(26, 28).addBox(-2, -1, -8, 4, 3, 4), PartPose.offset(0, -2, -9));
            var rack = head.addOrReplaceChild("antlers", CubeListBuilder.create(), PartPose.ZERO);
            for (int i=0; i<2; i++) {
                int side = i*2-1;
                head.addOrReplaceChild("ear"+i, cube(44, 28, -1, -4, -.5f, 2, 4, 1),
                        PartPose.offsetAndRotation(side*2.4f, -3, -.4f, -.2f, side*-.3f, side*.91f));
                rack.addOrReplaceChild("beam"+i, cube(52, 28, -.5f, -8, -.5f, 1, 9, 1)
                        .texOffs(58, 28).addBox(-.5f, -5, -3.5f, 1, 1, 3)
                        .texOffs(68, 28).addBox(-.5f, -7, -3.5f, 1, 2, 1)
                        .texOffs(74, 28).addBox(side<0?-2.5f:.5f, -6, -.5f, 2, 1, 1)
                        .texOffs(68, 28).addBox(side*2-.5f, -8, -.5f, 1, 2, 1),
                        PartPose.offsetAndRotation(side*1.65f, -3.8f, -2, -.32f, side*-.15f, side*.32f));
            }
            for (int i=0; i<4; i++) {
                int side = i%2*2-1;
                root.addOrReplaceChild("leg"+i, cube(74, 0, -1.5f, 0, -2, 3, 7, 4)
                        .texOffs(90, 0).addBox(-1, 7, -1, 2, 7, 2), PartPose.offset(side*2.85f, 10, i<2?-5.4f:5.4f));
            }
            return mesh;
        }
        @Override public void setupAnim(Deer mob, float step, float amount, float age, float yaw, float pitch) {
            head.getChild("antlers").visible = mob.hasVelvet();
            head.xRot = pitch * Mth.DEG_TO_RAD * .75f + .12f + Mth.sin(age*.12f)*.025f;
            head.yRot = yaw * Mth.DEG_TO_RAD * .76f;
            head.xScale = head.yScale = head.zScale = mob.isBaby() ? 1.28f : 1;
            stride(step, Math.min(amount, 1) * 1.1f);
            tail.xRot = mob.isPanicking() ? .35f : -.68f;
            tail.yRot = Mth.sin(age*.22f)*.13f;
        }
    }
    static final class Reptile extends Body<Crocodile> {
        Reptile() { super(crocodile()); }
        private static MeshDefinition crocodile() {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild("body", cube(0, 0, -6, 15, -9, 12, 7, 18)
                    .texOffs(0, 27).addBox(-4, 14, -8, 2, 1, 16)
                    .texOffs(0, 27).addBox(2, 14, -8, 2, 1, 16), PartPose.ZERO);
            var head = root.addOrReplaceChild("head", cube(62, 0, -5.5f, -3, -6, 11, 6, 7)
                    .texOffs(62, 15).addBox(-4, -1.5f, -16, 8, 3, 10)
                    .texOffs(101, 0).addBox(-5, -4.5f, -5, 3, 2, 3)
                    .texOffs(101, 0).addBox(2, -4.5f, -5, 3, 2, 3)
                    .texOffs(115, 0).addBox(-3.5f, -2.5f, -15, 2, 1, 2)
                    .texOffs(115, 0).addBox(1.5f, -2.5f, -15, 2, 1, 2), PartPose.offset(0, 18, -8));
            head.addOrReplaceChild("jaw", cube(62, 30, -4, 0, -10, 8, 2, 10), PartPose.offset(0, 1.5f, -6));
            var tail = root.addOrReplaceChild("tail", cube(0, 46, -4, -2.5f, 0, 8, 5, 10)
                    .texOffs(43, 45).addBox(-1, -3.5f, 0, 2, 1, 10), PartPose.offset(0, 18.5f, 8));
            tail.addOrReplaceChild("tip", cube(70, 46, -2, -1.5f, 0, 4, 3, 11), PartPose.offset(0, .5f, 9.5f));
            for (int i=0; i<4; i++) {
                int side = i%2*2-1;
                root.addOrReplaceChild("leg"+i, cube(102, 10, side<0?-5:0, -1, -2, 5, 3, 4)
                        .texOffs(102, 20).addBox(side<0?-5:2, 2, -2, 3, 3, 4)
                        .texOffs(102, 30).addBox(side<0?-5.5f:1.5f, 4, -4, 4, 1, 5),
                        PartPose.offset(side*4, 19, i<2?-5.5f:5.5f));
            }
            return mesh;
        }
        @Override public void setupAnim(Crocodile mob, float step, float amount, float age, float yaw, float pitch) {
            boolean swim = mob.isInWater();
            head.yRot = Mth.clamp(yaw, -28, 28)*Mth.DEG_TO_RAD;
            head.xRot = pitch*Mth.DEG_TO_RAD*.18f;
            head.getChild("jaw").xRot = .035f + Mth.sin(attackTime*Mth.PI)*.55f;
            float phase = swim ? age*.26f : step*.66f;
            float bend = .06f + Math.min(1,amount) * (swim?.4f:.21f);
            tail.yRot = Mth.sin(phase)*bend;
            tail.getChild("tip").yRot = Mth.sin(phase-1.1f)*bend*1.25f;
            tail.xRot = swim ? 0 : -.14f;
            stride(step, amount * (swim ? .17f : .73f));
            for (int i=0; i<4; i++) legs[i].yRot = (i%2==0?1:-1)*(swim?1.08f:.2f);
        }
    }
}
